package com.wwwescape.deviceinfox.console.ui.profile

import android.graphics.Bitmap
import android.graphics.Rect
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wwwescape.deviceinfox.console.data.network.ConsoleApiException
import com.wwwescape.deviceinfox.console.data.profile.ProfilePhotoRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Backs [ProfilePhotoCropDialog], wherever it's opened from. */
@HiltViewModel
class ProfilePhotoViewModel @Inject constructor(
    private val repository: ProfilePhotoRepository,
) : ViewModel() {
    sealed interface SaveResult {
        data object Saved : SaveResult

        /** [detail] is the server's own message, or null for a plain network failure. */
        data class Failed(val detail: String?) : SaveResult
    }

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _saveResult = MutableSharedFlow<SaveResult>(extraBufferCapacity = 1)
    val saveResult: SharedFlow<SaveResult> = _saveResult.asSharedFlow()

    suspend fun load(uri: Uri): Bitmap? = repository.loadForCrop(uri)

    fun save(source: Bitmap, crop: Rect) {
        if (_isSaving.value) return
        _isSaving.value = true
        viewModelScope.launch {
            val result = runCatching { repository.setOwnPhoto(source, crop) }.fold(
                onSuccess = { SaveResult.Saved },
                onFailure = { SaveResult.Failed((it as? ConsoleApiException)?.detail) },
            )
            _isSaving.value = false
            _saveResult.tryEmit(result)
        }
    }
}
