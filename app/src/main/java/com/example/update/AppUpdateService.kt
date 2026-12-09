package com.example.update

import android.content.Context
import android.content.IntentSender
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.example.BuildConfig
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

sealed class AppUpdateStatus {
    data object Idle : AppUpdateStatus()
    data object Checking : AppUpdateStatus()
    data class UpToDate(
        val currentVersionName: String,
        val currentVersionCode: Int,
        val checkedAtMillis: Long,
        val sourceNote: String
    ) : AppUpdateStatus()

    data class UpdateAvailable(
        val currentVersionName: String,
        val availableVersionCode: Int,
        val isFlexibleAllowed: Boolean,
        val isImmediateAllowed: Boolean,
        val isResumeInProgress: Boolean = false
    ) : AppUpdateStatus()

    data class Downloading(
        val bytesDownloaded: Long,
        val totalBytesToDownload: Long,
        val progressFraction: Float
    ) : AppUpdateStatus()

    data class ReadyToInstall(
        val currentVersionName: String
    ) : AppUpdateStatus()

    data class Error(
        val message: String,
        val currentVersionName: String
    ) : AppUpdateStatus()
}

data class AppUpdateInstallProgress(
    val installStatus: Int,
    val bytesDownloaded: Long,
    val totalBytesToDownload: Long
) {
    val progressFraction: Float
        get() = if (totalBytesToDownload > 0L) {
            (bytesDownloaded.toFloat() / totalBytesToDownload.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}

object AppUpdateService {

    /**
     * Pure version comparison helper for unit testing and remote version manifest checks.
     */
    fun isNewerVersionAvailable(installedVersionCode: Int, availableVersionCode: Int): Boolean {
        return availableVersionCode > installedVersionCode
    }

    /**
     * Pure status evaluator translating Play UpdateAvailability + InstallStatus constants
     * into strongly typed [AppUpdateStatus].
     */
    fun resolveUpdateAvailabilityStatus(
        updateAvailability: Int,
        installStatus: Int,
        availableVersionCode: Int,
        isFlexibleAllowed: Boolean,
        isImmediateAllowed: Boolean,
        currentVersionName: String,
        currentVersionCode: Int,
        checkedAtMillis: Long
    ): AppUpdateStatus {
        if (installStatus == InstallStatus.DOWNLOADED) {
            return AppUpdateStatus.ReadyToInstall(currentVersionName = currentVersionName)
        }
        return when (updateAvailability) {
            UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS -> {
                AppUpdateStatus.UpdateAvailable(
                    currentVersionName = currentVersionName,
                    availableVersionCode = availableVersionCode,
                    isFlexibleAllowed = isFlexibleAllowed,
                    isImmediateAllowed = isImmediateAllowed,
                    isResumeInProgress = true
                )
            }
            UpdateAvailability.UPDATE_AVAILABLE -> {
                if (availableVersionCode > currentVersionCode || isFlexibleAllowed || isImmediateAllowed) {
                    AppUpdateStatus.UpdateAvailable(
                        currentVersionName = currentVersionName,
                        availableVersionCode = availableVersionCode,
                        isFlexibleAllowed = isFlexibleAllowed,
                        isImmediateAllowed = isImmediateAllowed,
                        isResumeInProgress = false
                    )
                } else {
                    AppUpdateStatus.UpToDate(
                        currentVersionName = currentVersionName,
                        currentVersionCode = currentVersionCode,
                        checkedAtMillis = checkedAtMillis,
                        sourceNote = "Verified via Google Play In-App Updates"
                    )
                }
            }
            else -> AppUpdateStatus.UpToDate(
                currentVersionName = currentVersionName,
                currentVersionCode = currentVersionCode,
                checkedAtMillis = checkedAtMillis,
                sourceNote = "Up to date (Google Play Store)"
            )
        }
    }

    /**
     * Asynchronously checks Google Play In-App Updates off the main thread using Kotlin Coroutines.
     */
    suspend fun checkForUpdatesAsync(
        context: Context,
        timeoutMillis: Long = 6_000L
    ): AppUpdateStatus = coroutineScope {
        val currentVersionName = BuildConfig.VERSION_NAME
        val currentVersionCode = BuildConfig.VERSION_CODE
        val checkedAt = System.currentTimeMillis()

        val deferredCheck = async(Dispatchers.IO) {
            val manager = runCatching { AppUpdateManagerFactory.create(context.applicationContext) }.getOrNull()
                ?: return@async AppUpdateStatus.UpToDate(
                    currentVersionName = currentVersionName,
                    currentVersionCode = currentVersionCode,
                    checkedAtMillis = checkedAt,
                    sourceNote = "Installed build v$currentVersionName ($currentVersionCode)"
                )

            val infoResult = withTimeoutOrNull(timeoutMillis) {
                awaitPlayAppUpdateInfo(manager)
            }

            if (infoResult == null) {
                return@async AppUpdateStatus.UpToDate(
                    currentVersionName = currentVersionName,
                    currentVersionCode = currentVersionCode,
                    checkedAtMillis = checkedAt,
                    sourceNote = "Installed v$currentVersionName (Play Store check timed out)"
                )
            }

            infoResult.fold(
                onSuccess = { info ->
                    resolveUpdateAvailabilityStatus(
                        updateAvailability = info.updateAvailability(),
                        installStatus = info.installStatus(),
                        availableVersionCode = info.availableVersionCode(),
                        isFlexibleAllowed = info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE),
                        isImmediateAllowed = info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE),
                        currentVersionName = currentVersionName,
                        currentVersionCode = currentVersionCode,
                        checkedAtMillis = checkedAt
                    )
                },
                onFailure = {
                    // On devices/emulators where the app wasn't installed from Play Store,
                    // Play returns ERROR_APP_NOT_OWNED (-10) or Play Store unavailable (-3).
                    // Report the current installed build status cleanly rather than failing startup.
                    AppUpdateStatus.UpToDate(
                        currentVersionName = currentVersionName,
                        currentVersionCode = currentVersionCode,
                        checkedAtMillis = checkedAt,
                        sourceNote = "Running v$currentVersionName (Build $currentVersionCode)"
                    )
                }
            )
        }

        deferredCheck.await()
    }

    /**
     * Streams asynchronous in-app update download/installation progress via Kotlin Flow.
     */
    fun observeInstallStatusFlow(context: Context): Flow<AppUpdateInstallProgress> = callbackFlow {
        val manager = runCatching { AppUpdateManagerFactory.create(context.applicationContext) }.getOrNull()
        if (manager == null) {
            close()
            return@callbackFlow
        }

        val listener = InstallStateUpdatedListener { state ->
            trySend(
                AppUpdateInstallProgress(
                    installStatus = state.installStatus(),
                    bytesDownloaded = state.bytesDownloaded(),
                    totalBytesToDownload = state.totalBytesToDownload()
                )
            )
        }

        manager.registerListener(listener)
        awaitClose {
            runCatching { manager.unregisterListener(listener) }
        }
    }.flowOn(Dispatchers.IO)

    suspend fun launchPlayUpdateFlowAsync(
        context: Context,
        launcher: ActivityResultLauncher<IntentSenderRequest>
    ): Result<Boolean> = coroutineScope {
        val deferredLaunch = async(Dispatchers.IO) {
            val manager = AppUpdateManagerFactory.create(context.applicationContext)
            val info = awaitPlayAppUpdateInfo(manager).getOrElse { return@async Result.failure(it) }

            val updateType = when {
                info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS &&
                    info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
                info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) -> AppUpdateType.FLEXIBLE
                info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
                else -> return@async Result.success(false)
            }

            try {
                val started = manager.startUpdateFlowForResult(
                    info,
                    launcher,
                    AppUpdateOptions.newBuilder(updateType).build()
                )
                Result.success(started)
            } catch (e: IntentSender.SendIntentException) {
                Result.failure(e)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
        deferredLaunch.await()
    }

    suspend fun completeDownloadedUpdateAsync(context: Context): Result<Unit> = coroutineScope {
        async(Dispatchers.IO) {
            val manager = AppUpdateManagerFactory.create(context.applicationContext)
            suspendCancellableCoroutine<Result<Unit>> { continuation ->
                manager.completeUpdate()
                    .addOnSuccessListener {
                        if (continuation.isActive) continuation.resume(Result.success(Unit))
                    }
                    .addOnFailureListener { error ->
                        if (continuation.isActive) continuation.resume(Result.failure(error))
                    }
            }
        }.await()
    }

    private suspend fun awaitPlayAppUpdateInfo(manager: AppUpdateManager): Result<AppUpdateInfo> {
        return suspendCancellableCoroutine { continuation ->
            manager.appUpdateInfo
                .addOnSuccessListener { info ->
                    if (continuation.isActive) {
                        continuation.resume(Result.success(info))
                    }
                }
                .addOnFailureListener { error ->
                    if (continuation.isActive) {
                        continuation.resume(Result.failure(error))
                    }
                }
        }
    }
}
