package com.example

import com.example.data.update.AppUpdateCoordinator
import com.example.data.update.CachedUpdateLock
import com.example.data.update.CompositeUpdateManifestFetcher
import com.example.data.update.ConnectivityProbe
import com.example.data.update.UpdateLockState
import com.example.data.update.UpdateLockStorage
import com.example.data.update.UpdateManifest
import com.example.data.update.UpdateManifestFetcher
import com.example.data.update.UpdateUrlValidator
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateCoordinatorTest {

    private class InMemoryLockStorage : UpdateLockStorage {
        var stored: CachedUpdateLock? = null
        override fun read(): CachedUpdateLock? = stored
        override fun write(lock: CachedUpdateLock) { stored = lock }
        override fun clear() { stored = null }
    }

    private class FakeConnectivity(var online: Boolean) : ConnectivityProbe {
        override fun isOnline(): Boolean = online
    }

    private class FakeFetcher(var manifest: UpdateManifest?) : UpdateManifestFetcher {
        var fetchCalls: Int = 0
        override suspend fun fetch(): UpdateManifest? {
            fetchCalls++
            return manifest
        }
    }

    private val defaultPlayUrl = "https://play.google.com/store/apps/details?id=com.aistudio.findatagym.qkvrxz"

    @Test
    fun `offline launch without previously detected update sleeps silently and keeps app unlocked`() = runTest {
        val storage = InMemoryLockStorage()
        val connectivity = FakeConnectivity(online = false)
        val fetcher = FakeFetcher(
            UpdateManifest(latestVersionCode = 5, latestVersionName = "5.0")
        )

        val coordinator = AppUpdateCoordinator(
            currentVersionCode = 4,
            currentVersionName = "4.0",
            defaultStoreUrl = defaultPlayUrl,
            storage = storage,
            connectivity = connectivity,
            fetcher = fetcher
        )

        assertTrue(coordinator.lockState.value is UpdateLockState.Unlocked)
        coordinator.checkForUpdates()
        assertTrue(coordinator.lockState.value is UpdateLockState.Unlocked)
        assertEquals("Offline check must sleep without hitting network", 0, fetcher.fetchCalls)
        assertNull(storage.stored)
    }

    @Test
    fun `online detection blocks app and persists lock across app restart even when reopened offline`() = runTest {
        val storage = InMemoryLockStorage()
        val connectivity = FakeConnectivity(online = true)
        val fetcher = FakeFetcher(
            UpdateManifest(
                latestVersionCode = 5,
                latestVersionName = "5.0",
                minRequiredVersionCode = 5,
                storeUrl = defaultPlayUrl,
                releaseNotes = "Критичне оновлення уроків"
            )
        )

        // Session 1: User opens app WITH internet -> update detected -> blocked & persisted
        val session1 = AppUpdateCoordinator(
            currentVersionCode = 4,
            currentVersionName = "4.0",
            defaultStoreUrl = defaultPlayUrl,
            storage = storage,
            connectivity = connectivity,
            fetcher = fetcher
        )
        session1.checkForUpdates()

        val blockedOnline = session1.lockState.value as? UpdateLockState.Blocked
        assertNotNull("App must be blocked once newer version is detected online", blockedOnline)
        assertEquals(5, blockedOnline!!.requiredVersionCode)
        assertEquals("5.0", blockedOnline.requiredVersionName)
        assertFalse(blockedOnline.isOfflineNow)
        assertNotNull("Update lock must be persisted synchronously", storage.stored)

        // Session 2: User closes app, turns OFF internet (airplane mode), and reopens app!
        connectivity.online = false
        val session2 = AppUpdateCoordinator(
            currentVersionCode = 4,
            currentVersionName = "4.0",
            defaultStoreUrl = defaultPlayUrl,
            storage = storage,
            connectivity = connectivity,
            fetcher = FakeFetcher(null)
        )

        // MUST be blocked immediately at initialization before any check runs
        val blockedOfflineInit = session2.lockState.value as? UpdateLockState.Blocked
        assertNotNull("Reopening offline after online detection MUST keep app blocked", blockedOfflineInit)
        assertTrue(blockedOfflineInit!!.isOfflineNow)
        assertEquals(5, blockedOfflineInit.requiredVersionCode)

        // Even after tapping Retry while offline, lock remains active
        session2.checkForUpdates(manualRetry = true)
        val blockedAfterRetry = session2.lockState.value as? UpdateLockState.Blocked
        assertNotNull(blockedAfterRetry)
        assertTrue(blockedAfterRetry!!.isOfflineNow)
        assertTrue(blockedAfterRetry.statusHint?.contains("Немає інтернету") == true)
    }

    @Test
    fun `transient network failure online never clears an existing persisted update lock`() = runTest {
        val storage = InMemoryLockStorage().apply {
            stored = CachedUpdateLock(
                requiredVersionCode = 6,
                requiredVersionName = "6.0",
                storeUrl = defaultPlayUrl,
                releaseNotes = "Оновлення",
                detectedAtMs = 1_000L
            )
        }
        val coordinator = AppUpdateCoordinator(
            currentVersionCode = 4,
            currentVersionName = "4.0",
            defaultStoreUrl = defaultPlayUrl,
            storage = storage,
            connectivity = FakeConnectivity(online = true),
            fetcher = FakeFetcher(null) // timeout / HTTP 500
        )

        coordinator.checkForUpdates(manualRetry = true)
        val stillBlocked = coordinator.lockState.value as? UpdateLockState.Blocked
        assertNotNull("Network failure must never clear a persisted update lock", stillBlocked)
        assertNotNull(storage.stored)
    }

    @Test
    fun `installing updated version clears persisted lock automatically even offline`() = runTest {
        val storage = InMemoryLockStorage().apply {
            stored = CachedUpdateLock(
                requiredVersionCode = 5,
                requiredVersionName = "5.0",
                storeUrl = defaultPlayUrl,
                releaseNotes = "Оновлення",
                detectedAtMs = 1_000L
            )
        }
        val upgradedSession = AppUpdateCoordinator(
            currentVersionCode = 5,
            currentVersionName = "5.0",
            defaultStoreUrl = defaultPlayUrl,
            storage = storage,
            connectivity = FakeConnectivity(online = false),
            fetcher = FakeFetcher(null)
        )

        assertTrue("Upgraded app must unlock immediately even offline", upgradedSession.lockState.value is UpdateLockState.Unlocked)
        assertNull("Stale lock should be cleared after upgrade", storage.stored)
    }

    @Test
    fun `update url validator enforces https public manifest hosts and trusted store links`() {
        assertTrue(UpdateUrlValidator.isSafeManifestUrl("https://raw.githubusercontent.com/user/repo/main/version.json"))
        assertFalse(UpdateUrlValidator.isSafeManifestUrl("http://example.com/version.json"))
        assertFalse(UpdateUrlValidator.isSafeManifestUrl("https://localhost/version.json"))
        assertFalse(UpdateUrlValidator.isSafeManifestUrl("https://127.0.0.1/version.json"))
        assertFalse(UpdateUrlValidator.isSafeManifestUrl("https://169.254.169.254/latest/meta-data"))
        assertFalse(UpdateUrlValidator.isSafeManifestUrl("https://192.168.0.1/version.json"))
        assertFalse(UpdateUrlValidator.isSafeManifestUrl("file:///etc/passwd"))

        assertEquals(
            "https://play.google.com/store/apps/details?id=com.aistudio.findatagym.qkvrxz",
            UpdateUrlValidator.resolveSafeStoreUrl(
                "https://play.google.com/store/apps/details?id=com.aistudio.findatagym.qkvrxz",
                defaultPlayUrl
            )
        )
        val closedTestingUrl =
            "https://play.google.com/store/apps/details?id=com.aistudio.findatagym.qkvrxz&hl=en-US&ah=lQpMVi6h_lDDr19lzNOh7qicc4Q"
        assertEquals(
            closedTestingUrl,
            UpdateUrlValidator.resolveSafeStoreUrl(closedTestingUrl, defaultPlayUrl)
        )
        assertEquals(
            defaultPlayUrl,
            UpdateUrlValidator.resolveSafeStoreUrl("javascript:alert(1)", defaultPlayUrl)
        )
        assertEquals(
            defaultPlayUrl,
            UpdateUrlValidator.resolveSafeStoreUrl("https://evil.example.com/fake.apk", defaultPlayUrl)
        )
    }

    @Test
    fun `composite fetcher prioritizes Play Store primary source and falls back when unavailable`() = runTest {
        val playManifest = UpdateManifest(latestVersionCode = 7, latestVersionName = "білд 7")
        val httpManifest = UpdateManifest(latestVersionCode = 6, latestVersionName = "6.0")

        val primaryPresent = CompositeUpdateManifestFetcher(
            primary = FakeFetcher(playManifest),
            fallback = FakeFetcher(httpManifest)
        )
        assertEquals(7, primaryPresent.fetch()?.latestVersionCode)

        val primaryUnavailable = CompositeUpdateManifestFetcher(
            primary = FakeFetcher(null),
            fallback = FakeFetcher(httpManifest)
        )
        assertEquals(6, primaryUnavailable.fetch()?.latestVersionCode)
    }
}
