package com.example.data.update

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.example.BuildConfig
import com.example.R
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.UpdateAvailability
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import kotlin.coroutines.resume

@JsonClass(generateAdapter = true)
data class UpdateManifest(
    @Json(name = "latest_version_code") val latestVersionCode: Int = 0,
    @Json(name = "latest_version_name") val latestVersionName: String = "",
    @Json(name = "min_required_version_code") val minRequiredVersionCode: Int = 0,
    @Json(name = "store_url") val storeUrl: String? = null,
    @Json(name = "release_notes") val releaseNotes: String? = null
)

data class CachedUpdateLock(
    val requiredVersionCode: Int,
    val requiredVersionName: String,
    val storeUrl: String,
    val releaseNotes: String,
    val detectedAtMs: Long
)

sealed interface UpdateLockState {
    data object Unlocked : UpdateLockState

    data class Blocked(
        val requiredVersionCode: Int,
        val requiredVersionName: String,
        val currentVersionCode: Int,
        val currentVersionName: String,
        val storeUrl: String,
        val releaseNotes: String,
        val isOfflineNow: Boolean,
        val isChecking: Boolean = false,
        val statusHint: String? = null
    ) : UpdateLockState
}

interface UpdateLockStorage {
    fun read(): CachedUpdateLock?
    fun write(lock: CachedUpdateLock)
    fun clear()
}

interface ConnectivityProbe {
    fun isOnline(): Boolean
}

interface UpdateManifestFetcher {
    suspend fun fetch(): UpdateManifest?
}

object UpdateUrlValidator {
    private val ALLOWED_STORE_HOSTS = setOf(
        "play.google.com",
        "github.com"
    )

    fun defaultPlayStoreUrl(packageName: String = BuildConfig.APPLICATION_ID): String =
        "https://play.google.com/store/apps/details?id=$packageName"

    /**
     * Validates that a remote update manifest URL uses HTTPS and targets a public host
     * (blocks loopback, link-local, and RFC1918 private network addresses).
     */
    fun isSafeManifestUrl(rawUrl: String?): Boolean {
        val trimmed = rawUrl?.trim().orEmpty()
        if (trimmed.isEmpty()) return false
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase()?.trim() ?: return false
        if (host.isEmpty() || isPrivateOrLoopbackHost(host)) return false
        return true
    }

    /**
     * Restricts the store redirect button to trusted store/release destinations.
     */
    fun resolveSafeStoreUrl(candidate: String?, fallback: String): String {
        val trimmed = candidate?.trim().orEmpty()
        if (trimmed.isEmpty()) return fallback
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return fallback
        return when {
            uri.scheme.equals("market", ignoreCase = true) && uri.host.equals("details", ignoreCase = true) -> trimmed
            uri.scheme.equals("https", ignoreCase = true) &&
                uri.host?.lowercase() in ALLOWED_STORE_HOSTS -> trimmed
            else -> fallback
        }
    }

    private fun isPrivateOrLoopbackHost(host: String): Boolean {
        val clean = host.removePrefix("[").removeSuffix("]")
        if (clean == "localhost" || clean == "::1" || clean == "0.0.0.0" || clean.endsWith(".local")) {
            return true
        }
        val ipv4Parts = clean.split(".")
        if (ipv4Parts.size == 4 && ipv4Parts.all { it.toIntOrNull() in 0..255 }) {
            val a = ipv4Parts[0].toInt()
            val b = ipv4Parts[1].toInt()
            if (a == 127 || a == 10 || a == 0) return true
            if (a == 169 && b == 254) return true
            if (a == 192 && b == 168) return true
            if (a == 172 && b in 16..31) return true
        }
        return false
    }
}

class SharedPrefsUpdateLockStorage(context: Context) : UpdateLockStorage {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun read(): CachedUpdateLock? {
        val code = prefs.getInt(KEY_REQUIRED_CODE, 0)
        if (code <= 0) return null
        return CachedUpdateLock(
            requiredVersionCode = code,
            requiredVersionName = prefs.getString(KEY_REQUIRED_NAME, "").orEmpty(),
            storeUrl = prefs.getString(KEY_STORE_URL, "").orEmpty(),
            releaseNotes = prefs.getString(KEY_RELEASE_NOTES, "").orEmpty(),
            detectedAtMs = prefs.getLong(KEY_DETECTED_AT, 0L)
        )
    }

    override fun write(lock: CachedUpdateLock) {
        // Use synchronous commit() so even an immediate force-close preserves the offline lock
        prefs.edit()
            .putInt(KEY_REQUIRED_CODE, lock.requiredVersionCode)
            .putString(KEY_REQUIRED_NAME, lock.requiredVersionName)
            .putString(KEY_STORE_URL, lock.storeUrl)
            .putString(KEY_RELEASE_NOTES, lock.releaseNotes)
            .putLong(KEY_DETECTED_AT, lock.detectedAtMs)
            .commit()
    }

    override fun clear() {
        prefs.edit().clear().commit()
    }

    companion object {
        private const val PREFS_NAME = "findata_mandatory_update_lock"
        private const val KEY_REQUIRED_CODE = "required_version_code"
        private const val KEY_REQUIRED_NAME = "required_version_name"
        private const val KEY_STORE_URL = "store_url"
        private const val KEY_RELEASE_NOTES = "release_notes"
        private const val KEY_DETECTED_AT = "detected_at_ms"
    }
}

class AndroidConnectivityProbe(context: Context) : ConnectivityProbe {
    private val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    override fun isOnline(): Boolean {
        val manager = cm ?: return false
        return runCatching {
            val active = manager.activeNetwork ?: return false
            val caps = manager.getNetworkCapabilities(active) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
        }.getOrDefault(false)
    }

    fun registerOnAvailable(onNetworkAvailable: () -> Unit): (() -> Unit) {
        val manager = cm ?: return {}
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                onNetworkAvailable()
            }
        }
        val registered = runCatching {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            manager.registerNetworkCallback(request, callback)
        }.isSuccess
        return {
            if (registered) {
                runCatching { manager.unregisterNetworkCallback(callback) }
            }
        }
    }
}

class HttpsUpdateManifestFetcher(
    private val manifestUrl: String,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : UpdateManifestFetcher {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    override suspend fun fetch(): UpdateManifest? = withContext(ioDispatcher) {
        if (!UpdateUrlValidator.isSafeManifestUrl(manifestUrl)) return@withContext null

        var connection: HttpURLConnection? = null
        try {
            val url = URL(manifestUrl.trim())
            connection = (url.openConnection() as? HttpURLConnection) ?: return@withContext null
            connection.requestMethod = "GET"
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.instanceFollowRedirects = false
            connection.useCaches = false
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("Cache-Control", "no-cache")

            val status = connection.responseCode
            if (status != HttpURLConnection.HTTP_OK) return@withContext null

            val rawJson = connection.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(2048)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_MANIFEST_BYTES) return@withContext null
                    out.write(buf, 0, read)
                }
                out.toString(Charsets.UTF_8.name())
            }
            moshi.adapter(UpdateManifest::class.java).fromJson(rawJson)
        } catch (_: Throwable) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    companion object {
        private const val TIMEOUT_MS = 5_000
        private const val MAX_MANIFEST_BYTES = 32_768
    }
}

/**
 * Official Google Play In-App Updates checker (supports Closed Testing, Internal Testing,
 * Open Testing, and Production tracks without needing a custom backend server).
 */
class PlayStoreUpdateFetcher(
    context: Context,
    private val currentVersionCode: Int,
    private val currentVersionName: String,
    private val defaultStoreUrl: String
) : UpdateManifestFetcher {

    private val playUpdateManager by lazy {
        AppUpdateManagerFactory.create(context.applicationContext)
    }

    @Volatile
    private var pendingUpdateInfo: AppUpdateInfo? = null

    @Volatile
    var isStalledImmediateUpdate: Boolean = false
        private set

    override suspend fun fetch(): UpdateManifest? {
        val info = withTimeoutOrNull(PLAY_IPC_TIMEOUT_MS) {
            suspendCancellableCoroutine<AppUpdateInfo?> { cont ->
                runCatching {
                    playUpdateManager.appUpdateInfo
                        .addOnSuccessListener { result ->
                            if (cont.isActive) cont.resume(result)
                        }
                        .addOnFailureListener {
                            if (cont.isActive) cont.resume(null)
                        }
                }.onFailure {
                    if (cont.isActive) cont.resume(null)
                }
            }
        } ?: return null

        return when (info.updateAvailability()) {
            UpdateAvailability.UPDATE_AVAILABLE,
            UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS -> {
                pendingUpdateInfo = info
                isStalledImmediateUpdate =
                    info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS
                val availableCode = maxOf(info.availableVersionCode(), currentVersionCode + 1)
                UpdateManifest(
                    latestVersionCode = availableCode,
                    latestVersionName = "білд $availableCode",
                    minRequiredVersionCode = availableCode,
                    storeUrl = defaultStoreUrl,
                    releaseNotes = "Доступна нова збірка у Google Play. Встановіть оновлення, щоб продовжити роботу з додатком."
                )
            }

            UpdateAvailability.UPDATE_NOT_AVAILABLE -> {
                pendingUpdateInfo = null
                isStalledImmediateUpdate = false
                UpdateManifest(
                    latestVersionCode = currentVersionCode,
                    latestVersionName = currentVersionName,
                    minRequiredVersionCode = currentVersionCode,
                    storeUrl = defaultStoreUrl
                )
            }

            else -> null
        }
    }

    fun tryStartImmediateUpdate(launcher: ActivityResultLauncher<IntentSenderRequest>): Boolean {
        val info = pendingUpdateInfo ?: return false
        if (!info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)) return false
        return runCatching {
            playUpdateManager.startUpdateFlowForResult(
                info,
                launcher,
                AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE).build()
            )
        }.getOrDefault(false)
    }

    companion object {
        private const val PLAY_IPC_TIMEOUT_MS = 6_000L
    }
}

/**
 * Checks primary source first (Google Play Store), then falls back to optional HTTPS manifest.
 */
class CompositeUpdateManifestFetcher(
    private val primary: UpdateManifestFetcher,
    private val fallback: UpdateManifestFetcher
) : UpdateManifestFetcher {
    override suspend fun fetch(): UpdateManifest? = primary.fetch() ?: fallback.fetch()
}

/**
 * Coordinates mandatory update verification on startup/resume with persistent offline enforcement:
 * 1. If a newer version was ever detected while online, the lock is persisted on disk and
 *    blocks the app immediately on every future launch — even completely offline!
 * 2. If NO update has been detected yet and the device is offline, the check sleeps silently
 *    without blocking or interrupting app usage.
 * 3. Once the installed app's [currentVersionCode] reaches or exceeds the required version code,
 *    any cached lock clears automatically (even offline).
 */
class AppUpdateCoordinator(
    private val currentVersionCode: Int,
    private val currentVersionName: String,
    private val defaultStoreUrl: String,
    private val storage: UpdateLockStorage,
    private val connectivity: ConnectivityProbe,
    private val fetcher: UpdateManifestFetcher,
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
    private val immediateUpdateStarter: ((ActivityResultLauncher<IntentSenderRequest>) -> Boolean)? = null,
    private val stalledUpdateChecker: (() -> Boolean)? = null
) {
    private val _lockState = MutableStateFlow(evaluatePersistedLock())
    val lockState: StateFlow<UpdateLockState> = _lockState.asStateFlow()

    private fun evaluatePersistedLock(): UpdateLockState {
        val cached = storage.read() ?: return UpdateLockState.Unlocked
        if (cached.requiredVersionCode <= currentVersionCode) {
            // Installed version is now up-to-date -> clear stale lock even offline
            storage.clear()
            return UpdateLockState.Unlocked
        }
        return UpdateLockState.Blocked(
            requiredVersionCode = cached.requiredVersionCode,
            requiredVersionName = cached.requiredVersionName.ifBlank { "${cached.requiredVersionCode}.0" },
            currentVersionCode = currentVersionCode,
            currentVersionName = currentVersionName,
            storeUrl = UpdateUrlValidator.resolveSafeStoreUrl(cached.storeUrl, defaultStoreUrl),
            releaseNotes = cached.releaseNotes,
            isOfflineNow = !connectivity.isOnline()
        )
    }

    suspend fun checkForUpdates(manualRetry: Boolean = false) {
        val persisted = evaluatePersistedLock()

        if (!connectivity.isOnline()) {
            // OFFLINE:
            // - If already locked from an earlier online detection -> KEEP LOCKED!
            // - If unlocked -> sleep silently without interfering with the app!
            _lockState.value = when (persisted) {
                is UpdateLockState.Blocked -> persisted.copy(
                    isOfflineNow = true,
                    isChecking = false,
                    statusHint = if (manualRetry) {
                        "Немає інтернету. Підключіться до мережі, щоб завантажити оновлення."
                    } else {
                        null
                    }
                )
                UpdateLockState.Unlocked -> UpdateLockState.Unlocked
            }
            return
        }

        if (persisted is UpdateLockState.Blocked) {
            _lockState.value = persisted.copy(isOfflineNow = false, isChecking = true, statusHint = null)
        }

        val manifest = fetcher.fetch()
        if (manifest == null) {
            // Network error / timeout / unconfigured manifest:
            // - Never unlock a previously persisted mandatory update!
            // - If unlocked, sleep silently.
            _lockState.value = when (persisted) {
                is UpdateLockState.Blocked -> persisted.copy(
                    isOfflineNow = !connectivity.isOnline(),
                    isChecking = false,
                    statusHint = if (manualRetry) {
                        "Не вдалося зв’язатися з сервером оновлень. Спробуйте ще раз або оновіть через Google Play."
                    } else {
                        null
                    }
                )
                UpdateLockState.Unlocked -> UpdateLockState.Unlocked
            }
            return
        }

        val targetCode = maxOf(manifest.latestVersionCode, manifest.minRequiredVersionCode)
        if (targetCode > currentVersionCode) {
            val safeStoreUrl = UpdateUrlValidator.resolveSafeStoreUrl(manifest.storeUrl, defaultStoreUrl)
            val targetName = manifest.latestVersionName.trim().ifBlank { "$targetCode.0" }
            val notes = manifest.releaseNotes?.trim().orEmpty()

            // Persist lock synchronously BEFORE blocking UI so force-closing + going offline cannot bypass it
            storage.write(
                CachedUpdateLock(
                    requiredVersionCode = targetCode,
                    requiredVersionName = targetName,
                    storeUrl = safeStoreUrl,
                    releaseNotes = notes,
                    detectedAtMs = nowProvider()
                )
            )

            _lockState.value = UpdateLockState.Blocked(
                requiredVersionCode = targetCode,
                requiredVersionName = targetName,
                currentVersionCode = currentVersionCode,
                currentVersionName = currentVersionName,
                storeUrl = safeStoreUrl,
                releaseNotes = notes,
                isOfflineNow = false,
                isChecking = false,
                statusHint = if (manualRetry) {
                    "Оновлення до версії $targetName досі обов’язкове."
                } else {
                    null
                }
            )
        } else if (targetCode > 0) {
            // Authoritative online check confirmed current installed build is up to date
            storage.clear()
            _lockState.value = UpdateLockState.Unlocked
        }
    }

    fun tryLaunchNativePlayUpdate(launcher: ActivityResultLauncher<IntentSenderRequest>): Boolean {
        if (!connectivity.isOnline()) return false
        return immediateUpdateStarter?.invoke(launcher) ?: false
    }

    fun hasStalledNativeUpdate(): Boolean = stalledUpdateChecker?.invoke() ?: false

    companion object {
        fun createDefault(context: Context): AppUpdateCoordinator {
            val defaultPlayUrl = UpdateUrlValidator.resolveSafeStoreUrl(
                candidate = context.getString(R.string.play_store_update_url),
                fallback = UpdateUrlValidator.defaultPlayStoreUrl(BuildConfig.APPLICATION_ID)
            )
            val manifestUrl = context.getString(R.string.update_manifest_url)
            val playFetcher = PlayStoreUpdateFetcher(
                context = context,
                currentVersionCode = BuildConfig.VERSION_CODE,
                currentVersionName = BuildConfig.VERSION_NAME,
                defaultStoreUrl = defaultPlayUrl
            )
            val compositeFetcher = CompositeUpdateManifestFetcher(
                primary = playFetcher,
                fallback = HttpsUpdateManifestFetcher(manifestUrl)
            )
            return AppUpdateCoordinator(
                currentVersionCode = BuildConfig.VERSION_CODE,
                currentVersionName = BuildConfig.VERSION_NAME,
                defaultStoreUrl = defaultPlayUrl,
                storage = SharedPrefsUpdateLockStorage(context),
                connectivity = AndroidConnectivityProbe(context),
                fetcher = compositeFetcher,
                immediateUpdateStarter = playFetcher::tryStartImmediateUpdate,
                stalledUpdateChecker = { playFetcher.isStalledImmediateUpdate }
            )
        }
    }
}
