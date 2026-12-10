package ma.bosaj.updateradar.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build

/**
 * Reads the installed apps. With QUERY_ALL_PACKAGES it sees every app, not only those with a launcher
 * icon, so fonts, voices, keyboards, Good Lock modules and updated system apps (WebView, Play services…)
 * are on the radar too: the stores update them like any other app.
 */
class AppScanner(private val context: Context) {
    private val pm: PackageManager = context.packageManager

    /**
     * Also list apps the system turned off until they are used again (Samsung puts rarely used apps into
     * "deep sleep" this way). Without these flags Android leaves them out, so they were missing from the radar.
     */
    private val flags = (PackageManager.MATCH_DISABLED_COMPONENTS or PackageManager.MATCH_DISABLED_UNTIL_USED_COMPONENTS).toLong()

    fun scan(includeSystem: Boolean): List<InstalledApp> {
        val launchable = launcherPackages()
        return installedPackages()
            .asSequence()
            .filter { it.packageName != context.packageName }
            .mapNotNull { pi -> read(pi, pi.packageName in launchable) }
            .filter { includeSystem || shownByDefault(it) }
            .toList()
    }

    /**
     * Without "Show system apps": apps you installed, plus system apps a store has updated. A system app
     * that was never updated and has no store behind it is part of the phone, not something to update.
     */
    private fun shownByDefault(app: InstalledApp): Boolean = !app.isSystem || app.store != Store.PREINSTALLED

    /** Apps with an icon in the app drawer, asleep ones included (their icon stays there). */
    private fun launcherPackages(pkg: String? = null): Set<String> {
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).apply { if (pkg != null) setPackage(pkg) }
        val list = if (Build.VERSION.SDK_INT >= 33) pm.queryIntentActivities(launcher, PackageManager.ResolveInfoFlags.of(flags))
        else @Suppress("DEPRECATION") pm.queryIntentActivities(launcher, flags.toInt())
        return list.map { it.activityInfo.packageName }.toSet()
    }

    private fun installedPackages(): List<PackageInfo> = runCatching {
        if (Build.VERSION.SDK_INT >= 33) pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(flags))
        else @Suppress("DEPRECATION") pm.getInstalledPackages(flags.toInt())
    }.getOrDefault(emptyList())

    private fun info(pkg: String): PackageInfo? = try {
        if (Build.VERSION.SDK_INT >= 33) pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(flags))
        else @Suppress("DEPRECATION") pm.getPackageInfo(pkg, flags.toInt())
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }

    private fun installerOf(pkg: String): String? = try {
        if (Build.VERSION.SDK_INT >= 30) {
            val src = pm.getInstallSourceInfo(pkg)
            // The package that last updated/installed the app; fall back to the initiating package.
            src.installingPackageName ?: src.initiatingPackageName
        } else {
            @Suppress("DEPRECATION") pm.getInstallerPackageName(pkg)
        }
    } catch (_: Exception) {
        null
    }

    fun read(pkg: String): InstalledApp? = info(pkg)?.let { read(it, pkg in launcherPackages(pkg)) }

    private fun read(pi: PackageInfo, launchable: Boolean): InstalledApp? {
        val ai = pi.applicationInfo ?: return null
        // Resource overlays only re-theme other apps; no store lists them.
        if (Build.VERSION.SDK_INT >= 29 && ai.isResourceOverlay) return null
        val pkg = pi.packageName
        val isSystem = ai.flags and ApplicationInfo.FLAG_SYSTEM != 0
        val installer = installerOf(pkg)
        val code = if (Build.VERSION.SDK_INT >= 28) pi.longVersionCode else @Suppress("DEPRECATION") pi.versionCode.toLong()
        return InstalledApp(
            packageName = pkg,
            label = pm.getApplicationLabel(ai).toString(),
            versionName = pi.versionName ?: code.toString(),
            versionCode = code,
            lastUpdate = pi.lastUpdateTime,
            firstInstall = pi.firstInstallTime,
            store = Store.fromInstaller(installer, isSystem),
            installerPackage = installer,
            isSystem = isSystem,
            launchable = launchable,
            asleep = pm.isAsleep(pkg),
        )
    }

    fun icon(pkg: String): Drawable? = try {
        pm.getApplicationIcon(pkg)
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }

    fun isInstalled(pkg: String): Boolean = info(pkg) != null
}

/**
 * True while the system has turned [pkg] off until it is used again: Samsung's "deep sleeping" apps, and
 * Android's "disabled until used" state. The user can wake it from its App info page (Enable).
 */
fun PackageManager.isAsleep(pkg: String): Boolean = runCatching {
    getApplicationEnabledSetting(pkg) == PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED
}.getOrDefault(false)
