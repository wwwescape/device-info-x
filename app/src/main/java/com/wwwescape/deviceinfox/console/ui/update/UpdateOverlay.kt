package com.wwwescape.deviceinfox.console.ui.update

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.wwwescape.deviceinfox.console.data.release.AvailableUpdate
import com.wwwescape.deviceinfox.console.data.release.ReleaseRepository
import com.wwwescape.deviceinfox.console.data.settings.ConsoleSettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val POPUP_INTERVAL_MILLIS = 6 * 60 * 60 * 1000L

/** Decides once per console open whether to show the update popup: a newer build must be available,
 * and [POPUP_INTERVAL_MILLIS] must have passed since it last showed. It keeps coming back until the
 * update is installed, since there's no way to tell a downloaded APK from one never fetched. */
@HiltViewModel
class UpdateViewModel @Inject constructor(
    releaseRepository: ReleaseRepository,
    settingsRepository: ConsoleSettingsRepository,
) : ViewModel() {
    private val _popup = MutableStateFlow<AvailableUpdate?>(null)
    val popup: StateFlow<AvailableUpdate?> = _popup.asStateFlow()

    init {
        viewModelScope.launch {
            val update = releaseRepository.availableUpdate.filterNotNull().first()
            val now = System.currentTimeMillis()
            val lastShownAt = settingsRepository.lastUpdatePopupShownAtEpochMillis.first()
            // A last-shown time in the future means the clock was set back; don't wait it out.
            if (lastShownAt == null || now - lastShownAt !in 0 until POPUP_INTERVAL_MILLIS) {
                settingsRepository.setLastUpdatePopupShownAt(now)
                _popup.value = update
            }
        }
    }

    fun dismiss() {
        _popup.value = null
    }
}

/** Mounted once at [com.wwwescape.deviceinfox.console.ui.nav.ConsoleNavHost]'s level, like
 * `WhatsNewOverlay`. That one describes the build already installed; this one describes the build
 * waiting to be. */
@Composable
fun UpdateOverlay(viewModel: UpdateViewModel = hiltViewModel()) {
    val update by viewModel.popup.collectAsStateWithLifecycle()
    var showHowTo by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    update?.let { available ->
        UpdateDialog(
            notes = available.notes,
            onDownload = {
                viewModel.dismiss()
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, available.downloadUrl.toUri())) }
            },
            onHowToUpdate = { showHowTo = true },
            onDismiss = viewModel::dismiss,
        )
    }
    // Opens on top of the popup, so going back returns to its Download button.
    if (showHowTo) HowToUpdateDialog(onDismiss = { showHowTo = false })
}
