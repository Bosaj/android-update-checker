package ma.bosaj.updateradar.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** One scan of the device: the apps, the updates detected since the previous scan, and whether this is the first scan. */
data class ScanResult(val apps: List<InstalledApp>, val newChanges: List<AppChange>, val firstScan: Boolean)

class RadarRepository(context: Context) {
    private val app = context.applicationContext
    val scanner = AppScanner(app)
    val settings = SettingsRepo(app)
    private val snapshot = Snapshot(app.filesDir)

    suspend fun scan(): ScanResult = withContext(Dispatchers.IO) {
        val s = settings.current()
        val now = System.currentTimeMillis()
        val used = UsageAccess.lastUsed(app, now)
        val scanned = scanner.scan(s.includeSystem).map { a -> a.copy(lastUsed = used[a.packageName] ?: a.lastUsed) }
        val apps = Radar.withChecks(scanned, snapshot.checks())
        val firstScan = !snapshot.hasBaseline()
        val changes = if (firstScan) emptyList() else Radar.changes(snapshot.lastScan(), apps, now)
        snapshot.addToFeed(changes)
        snapshot.saveScan(apps)
        settings.setLastScan(now)
        ScanResult(apps, changes, firstScan)
    }

    fun feed(): List<AppChange> = snapshot.feed()

    /** Records that the stores showed these apps' installed versions as the latest. */
    fun markCurrent(packages: Set<String>, at: Long = System.currentTimeMillis()) {
        snapshot.saveChecks(packages.mapNotNull { p -> scanner.read(p)?.let { p to it.versionCode } }.toMap(), at)
    }

    /** Records that the stores no longer have these apps (seen on a store page during a helper run). */
    fun markMissing(packages: Set<String>, at: Long = System.currentTimeMillis()) {
        snapshot.saveStatuses(packages.mapNotNull { p -> scanner.read(p)?.let { p to StoreCheck(it.versionCode, at, StoreStatus.MISSING, fromPage = true) } }.toMap())
    }

    /**
     * The opt-in online check: asks the stores about [apps] and saves their answers. Returns how many
     * apps have a newer version in their store. Run [scan] afterwards to see the answers on the apps.
     */
    suspend fun checkOnline(apps: List<InstalledApp>, progress: (Int, Int) -> Unit = { _, _ -> }): Int {
        val now = System.currentTimeMillis()
        val answers = OnlineCheck.run(app, apps, galaxyStoreInstalled(), snapshot.checks(), now, progress)
        snapshot.saveStatuses(answers)
        settings.setLastOnline(now)
        return Radar.withChecks(apps, snapshot.checks()).count { it.latestVersion != null }
    }

    fun clearFeed() = snapshot.clearFeed()

    fun galaxyStoreInstalled(): Boolean = scanner.isInstalled(Store.GALAXY.packageName!!)
}
