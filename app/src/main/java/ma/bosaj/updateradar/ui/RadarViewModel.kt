package ma.bosaj.updateradar.ui

import android.app.Application
import android.net.ConnectivityManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ma.bosaj.updateradar.data.AppChange
import ma.bosaj.updateradar.data.Freshness
import ma.bosaj.updateradar.data.InstalledApp
import ma.bosaj.updateradar.data.Radar
import ma.bosaj.updateradar.data.RadarRepository
import ma.bosaj.updateradar.data.RadarSettings
import ma.bosaj.updateradar.data.Store
import ma.bosaj.updateradar.data.UsageAccess
import ma.bosaj.updateradar.helper.HelperAction
import ma.bosaj.updateradar.helper.HelperTask
import ma.bosaj.updateradar.helper.StoreHelperService
import ma.bosaj.updateradar.util.StoreLinks
import ma.bosaj.updateradar.work.Reminders

enum class Screen { HOME, REVIEW, SETTINGS }
enum class Tab { APPS, UPDATES }

data class UiState(
    val loading: Boolean = true,
    val apps: List<InstalledApp> = emptyList(),
    val feed: List<AppChange> = emptyList(),
    val filter: Radar.Filter = Radar.Filter(),
    val sort: Radar.Sort = Radar.Sort.STALEST,
    val tab: Tab = Tab.APPS,
    val screen: Screen = Screen.HOME,
    val selected: InstalledApp? = null,
    val galaxyInstalled: Boolean = false,
    val lastChanges: Int = 0,
    val reviewQueue: List<String> = emptyList(),
    val reviewIndex: Int = 0,
    val reviewDone: Set<String> = emptySet(),
    /** When the review started; apps whose last update is newer were updated during it. */
    val reviewStartedAt: Long = 0L,
    /** "Check them all": each return from the store opens the next app's store page by itself. */
    val autoPilot: Boolean = false,
    /** A store page was opened by the autopilot and we wait for the user to come back. */
    val awaitingReturn: Boolean = false,
    val usageAccess: Boolean = false,
    /** The one-tap-updates helper is turned on in Android's accessibility settings. */
    val helperEnabled: Boolean = false,
    /** The online check is asking the stores; [onlineDone] of [onlineTotal] answered so far. */
    val onlineChecking: Boolean = false,
    val onlineDone: Int = 0,
    val onlineTotal: Int = 0,
)

/** With the online check on, the stores are asked again when the app opens after this long. */
private const val ONLINE_EVERY_MS = 6 * 60 * 60 * 1000L

class RadarViewModel(app: Application) : AndroidViewModel(app) {
    val repo = RadarRepository(app)
    // Read the helper state at once, so "Turn on one-tap updates" does not flash while the first scan runs.
    private val _ui = MutableStateFlow(UiState(helperEnabled = StoreHelperService.isEnabled(app)))
    val ui: StateFlow<UiState> = _ui.asStateFlow()
    val settings: StateFlow<RadarSettings> = repo.settings.flow.stateIn(viewModelScope, SharingStarted.Eagerly, RadarSettings())

    init {
        refresh()
    }

    fun refresh() = viewModelScope.launch {
        _ui.update { it.copy(loading = true) }
        val r = repo.scan()
        _ui.update {
            it.copy(
                loading = false,
                apps = r.apps,
                feed = repo.feed(),
                galaxyInstalled = repo.galaxyStoreInstalled(),
                usageAccess = UsageAccess.granted(getApplication()),
                helperEnabled = StoreHelperService.isEnabled(getApplication()),
                lastChanges = r.newChanges.size,
                selected = it.selected?.let { s -> r.apps.firstOrNull { a -> a.packageName == s.packageName } },
            )
        }
        val s = repo.settings.current()
        Reminders.schedule(getApplication(), s)
        // Online check on: ask the stores again when the last answers are older than a few hours, on Wi-Fi
        // (or any unmetered network). "Check now" asks on any network.
        if (s.onlineCheck && System.currentTimeMillis() - s.lastOnlineAt > ONLINE_EVERY_MS && unmetered()) checkOnline()
    }

    private fun unmetered(): Boolean = runCatching {
        val cm = getApplication<Application>().getSystemService(ConnectivityManager::class.java)
        cm.activeNetwork != null && !cm.isActiveNetworkMetered
    }.getOrDefault(false)

    /** Asks Galaxy Store and Google Play about every app, then scans again to show their answers. */
    fun checkOnline() {
        if (_ui.value.onlineChecking) return
        viewModelScope.launch {
            _ui.update { it.copy(onlineChecking = true, onlineDone = 0, onlineTotal = 0) }
            runCatching {
                repo.checkOnline(_ui.value.apps) { done, total -> _ui.update { it.copy(onlineDone = done, onlineTotal = total) } }
            }.onFailure {
                // Counts as a check, so the refresh below does not start another one at once.
                repo.settings.setLastOnline(System.currentTimeMillis())
            }
            _ui.update { it.copy(onlineChecking = false) }
            refresh()
        }
    }

    fun setOnlineCheck(on: Boolean) = viewModelScope.launch {
        repo.settings.setOnlineCheck(on)
        Reminders.schedule(getApplication(), repo.settings.current())
        if (on) checkOnline()
    }

    fun query(q: String) = _ui.update { it.copy(filter = it.filter.copy(query = q)) }
    fun store(s: Store?) = _ui.update { it.copy(filter = it.filter.copy(store = s)) }
    fun onlyStale(on: Boolean) = _ui.update { it.copy(filter = it.filter.copy(onlyStale = on)) }
    fun special(sp: Radar.Special?) = _ui.update { it.copy(filter = it.filter.copy(special = sp)) }
    fun sort(s: Radar.Sort) = _ui.update { it.copy(sort = s) }
    fun tab(t: Tab) = _ui.update { it.copy(tab = t) }
    fun select(a: InstalledApp?) = _ui.update { it.copy(selected = a) }
    fun go(s: Screen) = _ui.update { it.copy(screen = s) }

    fun ignore(pkg: String) = viewModelScope.launch { repo.settings.toggleIgnored(pkg) }

    fun clearFeed() {
        repo.clearFeed()
        _ui.update { it.copy(feed = emptyList(), lastChanges = 0) }
    }

    /** Start reviewing the stale apps, stalest first; [auto] starts "Check them all" at once. */
    fun startReview(auto: Boolean = false) {
        val s = settings.value
        val now = System.currentTimeMillis()
        val queue = Radar.apply(_ui.value.apps, Radar.Filter(onlyStale = true), Radar.Sort.STALEST, now, s.agingAfterDays, s.staleAfterDays, s.ignored)
            .map { it.packageName }
        _ui.update {
            it.copy(
                screen = Screen.REVIEW, reviewQueue = queue, reviewIndex = 0, reviewDone = emptySet(),
                reviewStartedAt = now, autoPilot = auto && queue.isNotEmpty(), awaitingReturn = false,
            )
        }
    }

    /** Stale apps (not ignored), stalest first. */
    private fun staleApps(): List<InstalledApp> {
        val s = settings.value
        return Radar.apply(_ui.value.apps, Radar.Filter(onlyStale = true), Radar.Sort.STALEST, System.currentTimeMillis(), s.agingAfterDays, s.staleAfterDays, s.ignored)
    }

    private fun task(a: InstalledApp) = HelperTask(a.packageName, a.label, StoreLinks.targetStore(a.store, _ui.value.galaxyInstalled, a.packageName))

    /** Apps the system put to sleep (not ignored): woken first, so the stores can update them. */
    private fun asleepTasks(): List<HelperTask> {
        val ignored = settings.value.ignored
        return _ui.value.apps.filter { it.asleep && it.packageName !in ignored }
            .map { HelperTask(it.packageName, it.label, it.store, HelperAction.WAKE) }
    }

    /**
     * One tap: wake the apps the system put to sleep (stores skip them), then Play Store's own "Update all",
     * then every Galaxy Store app that is not fresh, where the helper presses Update if the store offers one.
     * Returns false when the helper is off.
     */
    fun updateEverything(): Boolean {
        val helper = StoreHelperService.instance ?: return false
        val s = settings.value
        val now = System.currentTimeMillis()
        val galaxy = Radar.apply(_ui.value.apps, Radar.Filter(), Radar.Sort.STALEST, now, s.agingAfterDays, s.staleAfterDays, s.ignored)
            .filter { Radar.freshness(it, now, s.agingAfterDays, s.staleAfterDays) != Freshness.FRESH }
            .map(::task)
            .filter { it.store == Store.GALAXY }
        return helper.start(asleepTasks() + HelperTask(null, "Play Store", Store.PLAY) + galaxy)
    }

    /** "Wake N apps": opens each asleep app's App info page and presses Enable. */
    fun wakeAsleep(): Boolean {
        val helper = StoreHelperService.instance ?: return false
        return helper.start(asleepTasks())
    }

    /** Hands-free "Check them all": every stale app's store page; the helper presses Update where it appears. */
    fun checkAllWithHelper(): Boolean {
        val helper = StoreHelperService.instance ?: return false
        return helper.start(staleApps().map(::task))
    }

    /** Apps whose store has a newer version (online check), opened one store page after another. */
    fun updateFound(): Boolean {
        val helper = StoreHelperService.instance ?: return false
        val s = settings.value
        val found = Radar.apply(_ui.value.apps, Radar.Filter(special = Radar.Special.UPDATES), Radar.Sort.STALEST, System.currentTimeMillis(), s.agingAfterDays, s.staleAfterDays, s.ignored)
        return helper.start(found.map(::task))
    }

    /**
     * "Open apps one by one": opens each of [apps] that has an icon for a few seconds, so its own update
     * check runs (and its "update available" prompt shows), as you would do by hand. Needs the helper.
     */
    fun openAppsOneByOne(apps: List<InstalledApp>): Boolean {
        val helper = StoreHelperService.instance ?: return false
        return helper.start(apps.filter { it.launchable }.map { HelperTask(it.packageName, it.label, it.store, HelperAction.LAUNCH) })
    }

    fun stopHelper() = StoreHelperService.instance?.stop()

    fun acknowledgeHelper() {
        StoreHelperService.acknowledge()
        refresh()
    }

    fun startAutoPilot() = _ui.update { it.copy(autoPilot = it.reviewIndex < it.reviewQueue.size, awaitingReturn = false) }

    fun stopAutoPilot() = _ui.update { it.copy(autoPilot = false, awaitingReturn = false) }

    /** The autopilot opened the current app's store page. */
    fun storeOpened() = _ui.update { it.copy(awaitingReturn = true) }

    /** Back from the store: count the app as checked and let the autopilot open the next one. */
    fun returnedFromStore() = _ui.update {
        if (!it.autoPilot || !it.awaitingReturn) return@update it
        val pkg = it.reviewQueue.getOrNull(it.reviewIndex)
        val next = (it.reviewIndex + 1).coerceAtMost(it.reviewQueue.size)
        it.copy(
            reviewIndex = next,
            reviewDone = if (pkg != null) it.reviewDone + pkg else it.reviewDone,
            awaitingReturn = false,
            autoPilot = next < it.reviewQueue.size,
        )
    }

    fun reviewNext(markDone: Boolean) = _ui.update {
        val pkg = it.reviewQueue.getOrNull(it.reviewIndex)
        val next = (it.reviewIndex + 1).coerceAtMost(it.reviewQueue.size)
        it.copy(
            reviewIndex = next,
            reviewDone = if (markDone && pkg != null) it.reviewDone + pkg else it.reviewDone,
            autoPilot = it.autoPilot && next < it.reviewQueue.size,
        )
    }

    fun setThresholds(aging: Int, stale: Int) = viewModelScope.launch { repo.settings.setThresholds(aging, stale) }

    fun setReminders(on: Boolean) = viewModelScope.launch {
        repo.settings.setReminders(on)
        Reminders.schedule(getApplication(), repo.settings.current())
    }

    fun setEvery(days: Int) = viewModelScope.launch {
        repo.settings.setEvery(days)
        Reminders.schedule(getApplication(), repo.settings.current())
    }

    fun setOnlyCharging(on: Boolean) = viewModelScope.launch {
        repo.settings.setOnlyCharging(on)
        Reminders.schedule(getApplication(), repo.settings.current())
    }

    fun setIncludeSystem(on: Boolean) = viewModelScope.launch {
        repo.settings.setIncludeSystem(on)
        refresh()
    }

    fun finishOnboarding() = viewModelScope.launch { repo.settings.setOnboarded() }
}
