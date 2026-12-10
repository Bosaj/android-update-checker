package ma.bosaj.updateradar.data

/** Where an app was installed from, as reported by the system. */
enum class Store(val packageName: String?) {
    PLAY("com.android.vending"),
    GALAXY("com.sec.android.app.samsungapps"),
    AMAZON("com.amazon.venezia"),
    HUAWEI("com.huawei.appmarket"),
    FDROID("org.fdroid.fdroid"),
    OTHER_STORE(null),
    SIDELOADED(null),
    PREINSTALLED(null);

    companion object {
        private val known = mapOf(
            "com.android.vending" to PLAY,
            "com.google.android.feedback" to PLAY,
            "com.sec.android.app.samsungapps" to GALAXY,
            "com.amazon.venezia" to AMAZON,
            "com.huawei.appmarket" to HUAWEI,
            "org.fdroid.fdroid" to FDROID,
            "org.fdroid.basic" to FDROID,
            // Samsung installers whose apps are updated by Galaxy Store.
            "com.samsung.android.goodlock" to GALAXY,
            "com.samsung.android.app.updatecenter" to GALAXY,
            "com.samsung.android.themestore" to GALAXY,
            "com.samsung.android.app.watchmanager" to GALAXY,
        )
        /** Package installers (file managers, browsers, adb) that mean "installed by hand". */
        private val manual = setOf(
            "com.google.android.packageinstaller",
            "com.android.packageinstaller",
            "com.samsung.android.packageinstaller",
            "com.android.shell",
        )

        fun fromInstaller(installer: String?, isSystem: Boolean): Store = when {
            installer == null -> if (isSystem) PREINSTALLED else SIDELOADED
            installer in known -> known.getValue(installer)
            // Galaxy Wearable plugins (Buds, Watch) install their own helper apps from Galaxy Store.
            installer.startsWith("com.samsung.accessory.") -> GALAXY
            installer in manual -> SIDELOADED
            else -> OTHER_STORE
        }
    }
}

data class InstalledApp(
    val packageName: String,
    val label: String,
    val versionName: String,
    val versionCode: Long,
    /** Epoch millis of the last install or update. */
    val lastUpdate: Long,
    val firstInstall: Long,
    val store: Store,
    val installerPackage: String?,
    val isSystem: Boolean,
    /** Epoch millis of the last time the app was used; 0 when unknown (no Usage access, or no use recorded). */
    val lastUsed: Long = 0L,
    /** When its store last showed this exact version as the latest (no Update button); 0 if never checked. */
    val verifiedAt: Long = 0L,
    /** It has an icon in the app drawer, so it can be opened. Fonts, voices and plugins have none. */
    val launchable: Boolean = true,
    /** The newer version its store offers, found by the online check; null when none is known. */
    val latestVersion: String? = null,
    /** Its store no longer has it (removed, or not offered here), so it will get no more updates from there. */
    val notInStore: Boolean = false,
    /** Installed by hand, but Play Store has it: installing it from there would bring updates. */
    val onPlay: Boolean = false,
    /**
     * Turned off by the system until it is opened again (Samsung's "deep sleeping" apps). An app in this state
     * gets no store updates and cannot be opened from another app, so the helper wakes it first.
     */
    val asleep: Boolean = false,
) {
    /** Not installed by a known store (by hand, or by an unknown installer), so only Play Store was asked about it. */
    val outsideStores: Boolean get() = store == Store.SIDELOADED || store == Store.OTHER_STORE
}

/** What a store said about one app, by the online check or by a store page the helper opened. */
enum class StoreStatus {
    /** The store has a newer version. */
    UPDATE,

    /** The store's version is the one installed. */
    CURRENT,

    /** The store has no page for it any more. */
    MISSING,

    /** The store has a page, but did not say which version (Play Store's web page). */
    LISTED,
}

/** One store answer, valid for the version code it was made for. */
data class StoreCheck(
    val code: Long,
    val at: Long,
    val status: StoreStatus = StoreStatus.CURRENT,
    val latest: String? = null,
    /** Seen on the store's own app page (by the helper), which always answers for this phone. */
    val fromPage: Boolean = false,
)

enum class Freshness { FRESH, AGING, STALE }

/** One app whose version changed between two scans. */
data class AppChange(
    val packageName: String,
    val label: String,
    val fromVersion: String,
    val toVersion: String,
    val at: Long,
)
