package ma.bosaj.updateradar.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * The previous scan (package -> version) and the feed of detected updates, stored as JSON in the app's private files.
 * Detecting updates by comparing scans works on every Android version, without broadcast receivers.
 */
class Snapshot(private val dir: File) {
    private val scanFile get() = File(dir, "last_scan.json")
    private val feedFile get() = File(dir, "updates_feed.json")
    private val checksFile get() = File(dir, "store_checks.json")

    /**
     * package -> what its store last said, for one version code. Files written before 1.3 hold only
     * {code, at}: the store showed that version as the latest, which reads back as CURRENT.
     */
    fun checks(): Map<String, StoreCheck> = runCatching {
        if (!checksFile.exists()) return emptyMap()
        val o = JSONObject(checksFile.readText())
        o.keys().asSequence().associateWith { k ->
            val v = o.getJSONObject(k)
            StoreCheck(
                code = v.getLong("code"),
                at = v.getLong("at"),
                status = runCatching { StoreStatus.valueOf(v.optString("status", "CURRENT")) }.getOrDefault(StoreStatus.CURRENT),
                latest = v.optString("latest").takeIf { it.isNotEmpty() },
                // Files before 1.3 hold only the helper's answers.
                fromPage = v.optBoolean("page", !v.has("status")),
            )
        }
    }.getOrDefault(emptyMap())

    /** Records that the store showed these versions as the latest (the helper's checks). */
    fun saveChecks(add: Map<String, Long>, at: Long) =
        saveStatuses(add.mapValues { (_, code) -> StoreCheck(code, at, StoreStatus.CURRENT, fromPage = true) })

    /** Merges new store answers into the saved ones; the newest answer per app wins. */
    fun saveStatuses(add: Map<String, StoreCheck>) {
        if (add.isEmpty()) return
        val merged = checks().toMutableMap()
        merged.putAll(add)
        val o = JSONObject()
        for ((pkg, c) in merged) {
            val v = JSONObject().put("code", c.code).put("at", c.at)
            // Always written, so a file from 1.3 on is never read as a pre-1.3 one (which held only page answers).
            v.put("status", c.status.name)
            c.latest?.let { v.put("latest", it) }
            if (c.fromPage) v.put("page", true)
            o.put(pkg, v)
        }
        write(checksFile, o.toString())
    }

    fun lastScan(): Map<String, Pair<Long, String>> = runCatching {
        if (!scanFile.exists()) return emptyMap()
        val o = JSONObject(scanFile.readText())
        o.keys().asSequence().associateWith { k ->
            val v = o.getJSONObject(k)
            v.getLong("code") to v.getString("name")
        }
    }.getOrDefault(emptyMap())

    fun hasBaseline(): Boolean = scanFile.exists()

    fun saveScan(apps: List<InstalledApp>) {
        val o = JSONObject()
        for (a in apps) o.put(a.packageName, JSONObject().put("code", a.versionCode).put("name", a.versionName))
        write(scanFile, o.toString())
    }

    fun feed(): List<AppChange> = runCatching {
        if (!feedFile.exists()) return emptyList()
        val arr = JSONArray(feedFile.readText())
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            AppChange(o.getString("pkg"), o.getString("label"), o.getString("from"), o.getString("to"), o.getLong("at"))
        }
    }.getOrDefault(emptyList())

    /** Prepend new changes and keep the feed bounded. */
    fun addToFeed(changes: List<AppChange>, keep: Int = 200) {
        if (changes.isEmpty()) return
        val merged = (changes + feed()).distinctBy { it.packageName + "@" + it.toVersion }.sortedByDescending { it.at }.take(keep)
        val arr = JSONArray()
        for (c in merged) arr.put(JSONObject().put("pkg", c.packageName).put("label", c.label).put("from", c.fromVersion).put("to", c.toVersion).put("at", c.at))
        write(feedFile, arr.toString())
    }

    fun clearFeed() {
        feedFile.delete()
    }

    private fun write(f: File, text: String) {
        dir.mkdirs()
        val tmp = File(dir, f.name + ".tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(f)) {
            f.writeText(text)
            tmp.delete()
        }
    }
}
