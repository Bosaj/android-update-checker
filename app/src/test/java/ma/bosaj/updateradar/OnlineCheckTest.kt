package ma.bosaj.updateradar

import ma.bosaj.updateradar.data.Freshness
import ma.bosaj.updateradar.data.InstalledApp
import ma.bosaj.updateradar.data.OnlineCheck
import ma.bosaj.updateradar.data.Radar
import ma.bosaj.updateradar.data.Store
import ma.bosaj.updateradar.data.StoreCheck
import ma.bosaj.updateradar.data.StoreStatus
import ma.bosaj.updateradar.helper.PageNode
import ma.bosaj.updateradar.helper.PageState
import ma.bosaj.updateradar.helper.StorePage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Answers shaped like those Galaxy Store and Google Play gave for a Galaxy S23+ in Dec 2026. */
class OnlineCheckTest {
    private val now = 1_800_000_000_000L

    private fun app(pkg: String, store: Store, code: Long = 10, name: String = "1.0", daysAgo: Int = 2) =
        InstalledApp(pkg, pkg, name, code, now - daysAgo * Radar.DAY, now - 400 * Radar.DAY, store, store.packageName, false)

    private fun stub(result: String, code: String = "", name: String = "") =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><result><appInfo><appId>com.sec.android.app.popupcalculator</appId>""" +
            "<resultCode>$result</resultCode><resultMsg>x</resultMsg><versionCode>$code</versionCode><versionName>$name</versionName></appInfo></result>"

    // ---- Galaxy Store update service ----

    @Test fun stubWithNewerCodeIsAnUpdate() {
        assertEquals(StoreStatus.UPDATE to "15.1.02.6", OnlineCheck.parseStub(stub("2", "1510026", "15.1.02.6"), 1500001))
    }

    @Test fun stubWithSameCodeIsCurrent() {
        assertEquals(StoreStatus.CURRENT to null, OnlineCheck.parseStub(stub("2", "1500001", "15.0"), 1500001))
    }

    @Test fun stubNoUpdateIsCurrent() {
        assertEquals(StoreStatus.CURRENT to null, OnlineCheck.parseStub(stub("1"), 5))
    }

    @Test fun stubNotApprovedSaysNothing() {
        // Code 0 also comes back for apps that ARE in Galaxy Store (Spotify, Outlook): it must not mean "gone".
        assertNull(OnlineCheck.parseStub(stub("0"), 5))
        assertNull(OnlineCheck.parseStub("", 5))
    }

    @Test fun stubReadsCdata() {
        val xml = "<result><resultCode><![CDATA[2]]></resultCode><versionCode><![CDATA[9]]></versionCode><versionName><![CDATA[2.0]]></versionName></result>"
        assertEquals(StoreStatus.UPDATE to "2.0", OnlineCheck.parseStub(xml, 8))
    }

    // ---- Galaxy Store app page data ----

    @Test fun detailNotRegisteredIsMissing() {
        val json = """{"errCode":"9900","errMsg":"this content is not registered at store"}"""
        assertEquals(StoreStatus.MISSING to null, OnlineCheck.parseDetail(json, "1.0"))
    }

    @Test fun detailNewerVersionIsAnUpdate() {
        val json = """{"DetailMain":{"contentName":"Spotify","contentBinaryVersion":"9.2.8.2987"}}"""
        assertEquals(StoreStatus.UPDATE to "9.2.8.2987", OnlineCheck.parseDetail(json, "9.1.6.1137"))
    }

    @Test fun detailSameOrOlderVersionIsCurrent() {
        val json = """{"DetailMain":{"contentBinaryVersion":"9.2.8.2987"}}"""
        assertEquals(StoreStatus.CURRENT to null, OnlineCheck.parseDetail(json, "9.2.8.2987"))
        assertEquals(StoreStatus.CURRENT to null, OnlineCheck.parseDetail(json, "9.3.0"))
    }

    @Test fun detailWithoutVersionIsListed() {
        assertEquals(StoreStatus.LISTED to null, OnlineCheck.parseDetail("""{"DetailMain":{"contentName":"X"}}""", "1"))
        assertNull(OnlineCheck.parseDetail("<html>", "1"))
    }

    // ---- Google Play ----

    @Test fun playAnswers() {
        assertEquals(StoreStatus.LISTED, OnlineCheck.parsePlay(200))
        assertEquals(StoreStatus.MISSING, OnlineCheck.parsePlay(404))
        assertNull(OnlineCheck.parsePlay(429))
        assertNull(OnlineCheck.parsePlay(500))
    }

    // ---- Versions ----

    @Test fun comparesDottedVersions() {
        assertTrue(OnlineCheck.isNewer("1.9", "1.10"))
        assertTrue(OnlineCheck.isNewer("9.95.0 build 3", "9.96"))
        assertFalse(OnlineCheck.isNewer("2.0.0", "2.0"))
        assertFalse(OnlineCheck.isNewer("2.1", "2.0.9"))
        assertFalse(OnlineCheck.isNewer("beta", "1.0"))
        assertFalse(OnlineCheck.isNewer("1.0", ""))
    }

    // ---- Which store is asked ----

    @Test fun picksTheStoreToAsk() {
        assertEquals(OnlineCheck.Source.GALAXY, OnlineCheck.sourceFor(app("com.spotify.music", Store.GALAXY), true))
        assertEquals(OnlineCheck.Source.GALAXY, OnlineCheck.sourceFor(app("com.samsung.android.app.notes", Store.PREINSTALLED), true))
        assertNull(OnlineCheck.sourceFor(app("com.samsung.android.app.notes", Store.PREINSTALLED), false))
        assertNull(OnlineCheck.sourceFor(app("com.android.settings", Store.PREINSTALLED), true))
        assertEquals(OnlineCheck.Source.PLAY, OnlineCheck.sourceFor(app("org.telegram.messenger", Store.PLAY), true))
        // Play Store, Main components and the like: updated by Play, but with no public page.
        assertNull(OnlineCheck.sourceFor(app("com.google.android.modulemetadata", Store.PLAY).copy(isSystem = true), true))
        assertEquals(OnlineCheck.Source.PLAY, OnlineCheck.sourceFor(app("ma.example", Store.SIDELOADED), true))
        // Chrome's web apps (org.chromium.webapk.*) have no store page.
        assertNull(OnlineCheck.sourceFor(app("org.chromium.webapk.a1", Store.fromInstaller("com.android.chrome", false)), true))
    }

    @Test fun playAnswersAreKeptForAWeek() {
        val a = app("org.telegram.messenger", Store.PLAY, code = 10)
        val fresh = StoreCheck(10, now - 2 * Radar.DAY, StoreStatus.LISTED)
        assertFalse(OnlineCheck.needsCheck(a, OnlineCheck.Source.PLAY, fresh, now))
        assertTrue(OnlineCheck.needsCheck(a, OnlineCheck.Source.PLAY, fresh.copy(at = now - 8 * Radar.DAY), now))
        assertTrue(OnlineCheck.needsCheck(a, OnlineCheck.Source.PLAY, fresh.copy(code = 9), now))
        assertTrue(OnlineCheck.needsCheck(a, OnlineCheck.Source.GALAXY, fresh, now))
        assertTrue(OnlineCheck.needsCheck(a, OnlineCheck.Source.PLAY, null, now))
        assertTrue(OnlineCheck.needsCheck(a, OnlineCheck.Source.PLAY, fresh.copy(status = StoreStatus.MISSING), now))
    }

    @Test fun storePageAnswerBeatsAppPageData() {
        // NordVPN: the page data names 9.19.1, but Galaxy Store's page on this phone shows Open.
        val a = app("com.nordvpn.android", Store.GALAXY, code = 10)
        val seen = StoreCheck(10, now - Radar.DAY, StoreStatus.CURRENT, fromPage = true)
        assertTrue(OnlineCheck.keepsPageAnswer(a, seen, fromDetail = true))
        assertFalse(OnlineCheck.keepsPageAnswer(a, seen, fromDetail = false)) // the update service answers for this phone
        assertFalse(OnlineCheck.keepsPageAnswer(a, seen.copy(code = 9), fromDetail = true)) // the app changed since
        assertFalse(OnlineCheck.keepsPageAnswer(a, seen.copy(fromPage = false), fromDetail = true))
    }

    // ---- Installers ----

    @Test fun samsungInstallersCountAsGalaxyStore() {
        assertEquals(Store.GALAXY, Store.fromInstaller("com.samsung.android.goodlock", false))
        assertEquals(Store.GALAXY, Store.fromInstaller("com.samsung.android.app.updatecenter", true))
        assertEquals(Store.GALAXY, Store.fromInstaller("com.samsung.accessory.budsunitemgr", false))
    }

    // ---- Answers on the list ----

    @Test fun storeAnswersApplyOnlyToTheirVersion() {
        val apps = listOf(
            app("up", Store.GALAXY, code = 10, daysAgo = 1),
            app("gone", Store.PLAY, code = 10, daysAgo = 300),
            app("ok", Store.GALAXY, code = 10, daysAgo = 300),
            app("hand", Store.SIDELOADED, code = 10),
            app("moved", Store.GALAXY, code = 11),
        )
        val checks = mapOf(
            "up" to StoreCheck(10, now, StoreStatus.UPDATE, "2.0"),
            "gone" to StoreCheck(10, now, StoreStatus.MISSING),
            "ok" to StoreCheck(10, now, StoreStatus.CURRENT),
            "hand" to StoreCheck(10, now, StoreStatus.LISTED),
            "moved" to StoreCheck(10, now, StoreStatus.UPDATE, "2.0"),
        )
        val r = Radar.withChecks(apps, checks).associateBy { it.packageName }
        assertEquals("2.0", r.getValue("up").latestVersion)
        assertTrue(r.getValue("gone").notInStore)
        assertEquals(now, r.getValue("ok").verifiedAt)
        assertTrue(r.getValue("hand").onPlay)
        // Updated since the answer: the answer no longer applies.
        assertNull(r.getValue("moved").latestVersion)
        // A system part missing from a store is not "removed".
        val sys = Radar.withChecks(listOf(app("gone", Store.PLAY, code = 10).copy(isSystem = true)), checks).single()
        assertFalse(sys.notInStore)
        // Applying twice gives the same list.
        assertEquals(r.values.toList(), Radar.withChecks(r.values.toList(), checks))

        val f = { pkg: String -> Radar.freshness(r.getValue(pkg), now, 30, 90) }
        assertEquals(Freshness.STALE, f("up")) // updated yesterday, but the store has a newer version
        assertEquals(Freshness.AGING, f("gone")) // old, but no store can update it
        assertEquals(Freshness.FRESH, f("ok")) // old, but confirmed as the latest

        val s = Radar.summary(r.values.toList(), now, 30, 90, emptySet())
        assertEquals(1, s.updates)
        assertEquals(1, s.notInStore)
        val updates = Radar.apply(r.values.toList(), Radar.Filter(special = Radar.Special.UPDATES), Radar.Sort.NAME, now, 30, 90, emptySet())
        assertEquals(listOf("up"), updates.map { it.packageName })
        val missing = Radar.apply(r.values.toList(), Radar.Filter(special = Radar.Special.NOT_IN_STORE), Radar.Sort.NAME, now, 30, 90, emptySet())
        assertEquals(listOf("gone"), missing.map { it.packageName })
    }

    // ---- Store pages for apps that are gone ----

    @Test fun playItemNotFoundIsMissingNotCurrent() {
        // Play's not-found page also shows a "Play while you wait" game with a Play button.
        val page = listOf("Item not found.", "Try again", "Play while you wait", "Play").map { PageNode(it) }
        assertEquals(PageState.MISSING, StorePage.classify(page, wantUpdateAll = false))
    }

    @Test fun galaxyNotRegisteredDialogIsMissing() {
        val page = listOf(
            PageNode("The linked page doesn't exist in the Galaxy Store. (com.example.gone:2290:9900:abc)"),
            PageNode("OK"),
        )
        assertEquals(PageState.MISSING, StorePage.classify(page, wantUpdateAll = false))
    }
}
