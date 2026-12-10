package ma.bosaj.updateradar.data

import android.content.Context
import android.os.Build
import android.telephony.TelephonyManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.atomic.AtomicInteger

/**
 * The opt-in online check (Settings › Check online for updates). Without opening any app or store:
 *
 * - **Galaxy Store** says, for each app it installed, whether it has a newer version, or no longer has
 *   the app. Samsung's own apps are asked through Galaxy Store's update service, which answers for this
 *   phone model and Android version; other apps through Galaxy Store's public app page data.
 * - **Google Play's** web page says whether an app is still listed (HTTP 200) or gone (HTTP 404). It does
 *   not say which version is current; Play Store's own "Update all" installs those updates.
 *
 * What is sent: package names and version codes, and for Galaxy Store the phone model, Android version
 * and mobile network code (country and operator), as Galaxy Store itself sends them. Nothing else.
 */
object OnlineCheck {
    const val GALAXY_STUB = "https://vas.samsungapps.com/stub/stubUpdateCheck.as"
    const val GALAXY_DETAIL = "https://galaxystore.samsung.com/api/detail/"
    const val PLAY_DETAIL = "https://play.google.com/store/apps/details?id="

    /** A Play page that was there (or gone) is asked again after this many days, not on every check. */
    const val PLAY_RECHECK_DAYS = 7L

    /** Requests at the same time: fast enough for 300 apps, gentle on the stores. */
    private const val PARALLEL = 4
    private const val TIMEOUT_MS = 10_000
    private const val PLAY_CONFIRM_MS = 1_500L

    /** What Galaxy Store's update service needs to answer for this phone. */
    data class Device(val model: String, val sdk: Int, val mcc: String, val mnc: String, val csc: String)

    /** Which store answers for an app, or null when no online answer exists for it. */
    enum class Source { GALAXY, PLAY }

    fun sourceFor(app: InstalledApp, galaxyInstalled: Boolean): Source? = when {
        app.store == Store.GALAXY -> Source.GALAXY
        app.store == Store.PREINSTALLED && galaxyInstalled && (app.packageName.startsWith("com.samsung.") || app.packageName.startsWith("com.sec.")) -> Source.GALAXY
        // System parts that Play updates (Play Store itself, Main components, Captive Portal Login…)
        // have no public Play page, so a 404 would wrongly read as "removed".
        app.store == Store.PLAY && !app.isSystem -> Source.PLAY
        // Installed by hand: Play Store may have it, which would bring updates.
        app.store == Store.SIDELOADED -> Source.PLAY
        else -> null
    }

    /**
     * Galaxy Store's app page data is the same for every phone, so it can name a version this phone is not
     * offered. When the store's own page, seen by the helper, showed this version as current (or gone),
     * that answer stands until the app changes version.
     */
    fun keepsPageAnswer(app: InstalledApp, old: StoreCheck?, fromDetail: Boolean): Boolean =
        fromDetail && old != null && old.fromPage && old.code == app.versionCode && old.status != StoreStatus.UPDATE

    /** Play answers are kept for [PLAY_RECHECK_DAYS] days for the same version; Galaxy apps are asked every time. */
    fun needsCheck(app: InstalledApp, source: Source, old: StoreCheck?, now: Long): Boolean {
        if (source == Source.GALAXY || old == null || old.code != app.versionCode) return true
        // "Gone" is asked again every time, so one wrong answer does not stick for a week.
        if (old.status == StoreStatus.MISSING) return true
        return now - old.at >= PLAY_RECHECK_DAYS * Radar.DAY
    }

    // ---- Answers, as plain functions so they are unit-tested ----

    /**
     * Galaxy Store's update service: resultCode 2 carries the store's version code, 1 means no newer
     * version; anything else (0 = not one of Samsung's update-service apps, errors) returns null so the
     * app page data is asked instead.
     */
    fun parseStub(xml: String, installedCode: Long): Pair<StoreStatus, String?>? = when (tag(xml, "resultCode")) {
        "2" -> tag(xml, "versionCode")?.toLongOrNull()?.let { remote ->
            if (remote > installedCode) StoreStatus.UPDATE to tag(xml, "versionName") else StoreStatus.CURRENT to null
        }
        "1" -> StoreStatus.CURRENT to null
        else -> null
    }

    /** Galaxy Store's app page data: error 9900 = "not registered at store"; otherwise the store's version name. */
    fun parseDetail(json: String, installedName: String): Pair<StoreStatus, String?>? {
        val o = runCatching { JSONObject(json) }.getOrNull() ?: return null
        if (o.optString("errCode") == "9900") return StoreStatus.MISSING to null
        val main = o.optJSONObject("DetailMain") ?: return null
        val remote = main.optString("contentBinaryVersion").trim()
        if (remote.isEmpty() || remote == "null") return StoreStatus.LISTED to null
        return if (isNewer(installedName, remote)) StoreStatus.UPDATE to remote else StoreStatus.CURRENT to null
    }

    /** Play Store web page: 200 = listed, 404 = gone. Anything else says nothing. */
    fun parsePlay(httpCode: Int): StoreStatus? = when (httpCode) {
        200 -> StoreStatus.LISTED
        404 -> StoreStatus.MISSING
        else -> null
    }

    /** "9.95.0 build 3 74917" -> [9, 95, 0]. Only the leading dotted numbers count. */
    fun versionParts(v: String): List<Long> =
        Regex("""\d+(\.\d+)*""").find(v)?.value?.split('.')?.mapNotNull { it.toLongOrNull() } ?: emptyList()

    /** True when [remote] is a higher dotted version than [installed]. Unknown formats are never "newer". */
    fun isNewer(installed: String, remote: String): Boolean {
        val a = versionParts(installed)
        val b = versionParts(remote)
        if (a.isEmpty() || b.isEmpty()) return false
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return y > x
        }
        return false
    }

    private fun tag(xml: String, name: String): String? =
        Regex("<$name>\\s*(?:<!\\[CDATA\\[)?([^<\\]]*)").find(xml)?.groupValues?.get(1)?.trim()

    // ---- Network ----

    /**
     * Asks the stores about [apps] and returns the answers, keyed by package, each tied to the installed
     * version code. Apps with no store to ask, and answers that failed, are left out.
     */
    suspend fun run(
        context: Context,
        apps: List<InstalledApp>,
        galaxyInstalled: Boolean,
        old: Map<String, StoreCheck>,
        now: Long,
        progress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): Map<String, StoreCheck> = withContext(Dispatchers.IO) {
        val device = device(context)
        val todo = apps.mapNotNull { a ->
            val src = sourceFor(a, galaxyInstalled) ?: return@mapNotNull null
            if (needsCheck(a, src, old[a.packageName], now)) a to src else null
        }
        val done = AtomicInteger(0)
        progress(0, todo.size)
        val gate = Semaphore(PARALLEL)
        coroutineScope {
            todo.map { (app, src) ->
                async {
                    gate.withPermit {
                        val answer = runCatching { ask(app, src, device) }.getOrNull()
                        progress(done.incrementAndGet(), todo.size)
                        answer?.let { a ->
                            when {
                                // A 404 for an app installed by hand only means Play never had it.
                                app.store == Store.SIDELOADED && a.status != StoreStatus.LISTED -> null
                                keepsPageAnswer(app, old[app.packageName], a.fromDetail) -> null
                                else -> app.packageName to StoreCheck(app.versionCode, now, a.status, a.latest)
                            }
                        }
                    }
                }
            }.awaitAll().filterNotNull().toMap()
        }
    }

    private class Answer(val status: StoreStatus, val latest: String?, val fromDetail: Boolean)

    private fun ask(app: InstalledApp, src: Source, device: Device): Answer? = when (src) {
        Source.GALAXY -> {
            val stub = if (device.mcc.isNotEmpty()) get(stubUrl(app.packageName, device))?.second?.let { parseStub(it, app.versionCode) } else null
            stub?.let { Answer(it.first, it.second, fromDetail = false) }
                ?: get(GALAXY_DETAIL + enc(app.packageName))?.second?.let { parseDetail(it, app.versionName) }
                    ?.let { Answer(it.first, it.second, fromDetail = true) }
        }
        Source.PLAY -> playStatus(app.packageName)?.let { Answer(it, null, fromDetail = false) }
    }

    /** Play now and then answers 404 for a listed app, so "gone" needs two 404s in a row. */
    private fun playStatus(pkg: String): StoreStatus? {
        val first = head(PLAY_DETAIL + enc(pkg))?.let(::parsePlay)
        if (first != StoreStatus.MISSING) return first
        Thread.sleep(PLAY_CONFIRM_MS)
        return head(PLAY_DETAIL + enc(pkg))?.let(::parsePlay)
    }

    fun stubUrl(pkg: String, d: Device): String =
        "$GALAXY_STUB?appId=${enc(pkg)}&callerId=com.sec.android.app.samsungapps&versionCode=0" +
            "&deviceId=${enc(d.model)}&mcc=${enc(d.mcc)}&mnc=${enc(d.mnc)}&csc=${enc(d.csc)}&sdkVer=${d.sdk}&pd=0"

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun open(url: String, method: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android ${Build.VERSION.RELEASE}) UpdateRadar")
        }

    /** (HTTP code, body) or null when the request failed. */
    private fun get(url: String): Pair<Int, String>? {
        val c = open(url, "GET")
        return try {
            val code = c.responseCode
            val body = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() } ?: ""
            code to body
        } catch (_: Exception) {
            null
        } finally {
            c.disconnect()
        }
    }

    private fun head(url: String): Int? {
        val c = open(url, "HEAD")
        return try {
            c.responseCode
        } catch (_: Exception) {
            null
        } finally {
            c.disconnect()
        }
    }

    /**
     * Phone model, Android version and the SIM's network code. Galaxy Store's update service needs a
     * sales code but answers the same for the open-market one ("OXM"), so the phone's own is not read.
     */
    fun device(context: Context): Device {
        val op = runCatching { context.getSystemService(TelephonyManager::class.java)?.simOperator }.getOrNull().orEmpty()
        return Device(
            model = Build.MODEL,
            sdk = Build.VERSION.SDK_INT,
            mcc = if (op.length >= 5) op.substring(0, 3) else "",
            mnc = if (op.length >= 5) op.substring(3) else "",
            csc = "OXM",
        )
    }
}
