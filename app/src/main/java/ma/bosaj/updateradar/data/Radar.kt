package ma.bosaj.updateradar.data

import java.util.concurrent.TimeUnit

/** Pure logic: staleness, sorting, filtering and scan diffs. No Android types, so it is unit-tested. */
object Radar {
    const val DAY = 86_400_000L

    /**
     * Many ROMs stamp never-updated system apps with a fixed build date (often 2009-01-01, or 0).
     * Anything before 2010-01-01 is such a placeholder, not a real install time.
     */
    const val FACTORY_CUTOFF = 1_262_304_000_000L

    fun isFactoryDate(epochMillis: Long): Boolean = epochMillis < FACTORY_CUTOFF

    /** A store check showing "no newer version" counts for this long (or until the version changes). */
    const val VERIFIED_DAYS = 30L

    fun isVerified(app: InstalledApp, now: Long): Boolean =
        app.verifiedAt > 0 && now - app.verifiedAt in 0 until VERIFIED_DAYS * DAY

    fun daysSince(epochMillis: Long, now: Long): Long =
        TimeUnit.MILLISECONDS.toDays((now - epochMillis).coerceAtLeast(0))

    /**
     * FRESH: updated within the last [agingAfterDays] days.
     * STALE: not updated for [staleAfterDays] days or more.
     * AGING: in between.
     */
    fun freshness(app: InstalledApp, now: Long, agingAfterDays: Int, staleAfterDays: Int): Freshness {
        // Its store offers a newer version: it needs an update, however recent the last one was.
        if (app.latestVersion != null) return Freshness.STALE
        // Old but confirmed by its store to be the latest version: nothing to update.
        if (isVerified(app, now)) return Freshness.FRESH
        val d = daysSince(app.lastUpdate, now)
        val byDate = when {
            d >= staleAfterDays -> Freshness.STALE
            d >= agingAfterDays -> Freshness.AGING
            else -> Freshness.FRESH
        }
        // No store has it any more, so no store can update it: it is shown apart, not counted as stale.
        return if (app.notInStore && byDate == Freshness.STALE) Freshness.AGING else byDate
    }

    /**
     * Applies the saved store answers to a new scan. An answer counts only for the version code it was
     * made for: once the app is updated, the old answer no longer says anything about it.
     */
    fun withChecks(apps: List<InstalledApp>, checks: Map<String, StoreCheck>): List<InstalledApp> = apps.map { app ->
        // Start clean, so applying the answers twice gives the same result.
        val a = app.copy(verifiedAt = 0L, latestVersion = null, notInStore = false, onPlay = false)
        val c = checks[a.packageName]?.takeIf { it.code == a.versionCode } ?: return@map a
        when (c.status) {
            StoreStatus.CURRENT -> a.copy(verifiedAt = c.at)
            StoreStatus.UPDATE -> a.copy(latestVersion = c.latest)
            // A system app missing from a store is part of the phone, updated with it, not removed.
            StoreStatus.MISSING -> if (a.isSystem) a else a.copy(notInStore = true)
            StoreStatus.LISTED -> if (a.store == Store.SIDELOADED) a.copy(onPlay = true) else a
        }
    }

    enum class Sort { STALEST, RECENT, NAME, USED }

    /** Extra list filters next to "Stale". */
    enum class Special { UPDATES, NOT_IN_STORE, ASLEEP }

    data class Filter(
        val query: String = "",
        val store: Store? = null,
        val onlyStale: Boolean = false,
        val special: Special? = null,
    )

    fun apply(
        apps: List<InstalledApp>,
        filter: Filter,
        sort: Sort,
        now: Long,
        agingAfterDays: Int,
        staleAfterDays: Int,
        ignored: Set<String>,
    ): List<InstalledApp> {
        val q = filter.query.trim().lowercase()
        return apps.asSequence()
            .filter { it.packageName !in ignored }
            .filter { filter.store == null || it.store == filter.store }
            .filter { q.isEmpty() || it.label.lowercase().contains(q) || it.packageName.contains(q) }
            .filter { !filter.onlyStale || freshness(it, now, agingAfterDays, staleAfterDays) == Freshness.STALE }
            .filter {
                when (filter.special) {
                    null -> true
                    Special.UPDATES -> it.latestVersion != null
                    Special.NOT_IN_STORE -> it.notInStore
                    Special.ASLEEP -> it.asleep
                }
            }
            .sortedWith(
                when (sort) {
                    Sort.STALEST -> compareBy<InstalledApp> { it.lastUpdate }.thenBy { it.label.lowercase() }
                    Sort.RECENT -> compareByDescending<InstalledApp> { it.lastUpdate }.thenBy { it.label.lowercase() }
                    Sort.NAME -> compareBy { it.label.lowercase() }
                    // Most recently used first; among never-used apps, the stalest first.
                    Sort.USED -> compareByDescending<InstalledApp> { it.lastUsed }.thenBy { it.lastUpdate }
                },
            )
            .toList()
    }

    data class Summary(
        val total: Int,
        val fresh: Int,
        val aging: Int,
        val stale: Int,
        val byStore: Map<Store, Int>,
        /** Apps whose store offers a newer version (online check). */
        val updates: Int = 0,
        /** Apps their store no longer has. */
        val notInStore: Int = 0,
        /** Apps the system turned off until used (Samsung's deep sleep). */
        val asleep: Int = 0,
    )

    fun summary(apps: List<InstalledApp>, now: Long, agingAfterDays: Int, staleAfterDays: Int, ignored: Set<String>): Summary {
        val visible = apps.filter { it.packageName !in ignored }
        val counts = visible.groupingBy { freshness(it, now, agingAfterDays, staleAfterDays) }.eachCount()
        return Summary(
            total = visible.size,
            fresh = counts[Freshness.FRESH] ?: 0,
            aging = counts[Freshness.AGING] ?: 0,
            stale = counts[Freshness.STALE] ?: 0,
            byStore = visible.groupingBy { it.store }.eachCount(),
            updates = visible.count { it.latestVersion != null },
            notInStore = visible.count { it.notInStore },
            asleep = visible.count { it.asleep },
        )
    }

    /** Apps whose version code changed between [before] and [after]; new installs are not counted as updates. */
    fun changes(before: Map<String, Pair<Long, String>>, after: List<InstalledApp>, now: Long): List<AppChange> =
        after.mapNotNull { app ->
            val (oldCode, oldName) = before[app.packageName] ?: return@mapNotNull null
            if (oldCode == app.versionCode) null
            else AppChange(app.packageName, app.label, oldName, app.versionName, if (app.lastUpdate > 0) app.lastUpdate else now)
        }.sortedByDescending { it.at }
}
