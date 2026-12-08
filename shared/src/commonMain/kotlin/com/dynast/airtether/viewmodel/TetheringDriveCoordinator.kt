package com.dynast.airtether.viewmodel

import com.dynast.airtether.core.googledrive.auth.GoogleAuthState
import com.dynast.airtether.core.googledrive.auth.GoogleDriveAuthManager
import com.dynast.airtether.core.googledrive.sync.GoogleDriveSyncManager
import com.dynast.airtether.model.TetherMediaItem
import com.dynast.airtether.model.TetheringUiState
import com.dynast.airtether.model.TransferStatus
import com.dynast.airtether.model.UserProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Coordinates Google Drive OAuth authentication state and photo upload synchronization.
 */
internal class TetheringDriveCoordinator(
    private val scope: CoroutineScope,
    private val uiState: MutableStateFlow<TetheringUiState>,
    private val authManager: GoogleDriveAuthManager?,
    private val syncManager: GoogleDriveSyncManager?,
) {
    fun startObserving() {
        val auth = authManager
        if (auth != null) {
            uiState.update { it.copy(isGoogleOAuthConfigured = auth.isConfigured) }
            scope.launch { auth.restoreSession() }
            scope.launch {
                auth.authState.collect { authState ->
                    uiState.update { state ->
                        state.copy(
                            googleAuthState = authState,
                            userProfile = resolveUserProfile(authState, state.userProfile),
                        )
                    }
                }
            }
        }
        val sync = syncManager ?: return
        scope.launch {
            sync.settings.collect { settings ->
                uiState.update { it.copy(driveSyncSettings = settings) }
            }
        }
        scope.launch {
            sync.uploadStatuses.collect { statuses ->
                uiState.update { it.copy(driveUploadStatuses = statuses) }
            }
        }
    }

    fun signIn() {
        val auth = authManager ?: return
        scope.launch { auth.signIn() }
    }

    fun signOut() {
        val auth = authManager ?: return
        scope.launch {
            auth.signOut()
            syncManager?.clearStatuses()
        }
    }

    fun toggleAutoUpload() {
        val sync = syncManager ?: return
        sync.setAutoUploadEnabled(!sync.settings.value.autoUploadEnabled)
    }

    fun updateFormatFilter(includeRaw: Boolean, includeJpg: Boolean) {
        syncManager?.updateFormatFilter(
            includeRaw = includeRaw,
            includeJpg = includeJpg,
        )
    }

    fun uploadItem(itemId: String) {
        val sync = syncManager ?: return
        val state = uiState.value
        val item = state.items.find { it.id == itemId } ?: return
        if (item.transferStatus !is TransferStatus.Completed) return
        sync.enqueueUpload(
            itemId = item.id,
            sessionName = state.sessionName,
            fileName = item.fileName,
            localUri = item.localUri,
        )
    }

    fun uploadRatedItems(minRating: Int) {
        val sync = syncManager ?: return
        val state = uiState.value
        val threshold = minRating.coerceIn(1, 5)
        state.items
            .filter { (it.transferStatus is TransferStatus.Completed) && (it.rating >= threshold) }
            .forEach { item ->
                sync.enqueueUpload(
                    itemId = item.id,
                    sessionName = state.sessionName,
                    fileName = item.fileName,
                    localUri = item.localUri,
                )
            }
    }

    fun onPhotoIngested(item: TetherMediaItem, sessionName: String, localUri: String) {
        syncManager?.onPhotoIngested(
            itemId = item.id,
            sessionName = sessionName,
            fileName = item.fileName,
            localUri = localUri,
            isRaw = item.isRaw,
        )
    }

    private fun resolveUserProfile(
        authState: GoogleAuthState,
        currentProfile: UserProfile,
    ): UserProfile {
        return when (authState) {
            is GoogleAuthState.SignedIn -> {
                val email = authState.accountEmail
                UserProfile(
                    displayName = authState.accountName?.takeIf { it.isNotBlank() }
                        ?: email?.substringBefore('@')
                        ?: "Google User",
                    email = email,
                    avatarUrl = authState.avatarUrl,
                )
            }
            GoogleAuthState.SignedOut -> UserProfile()
            else -> currentProfile
        }
    }
}
