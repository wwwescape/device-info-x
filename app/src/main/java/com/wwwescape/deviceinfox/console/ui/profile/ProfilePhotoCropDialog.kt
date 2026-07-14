package com.wwwescape.deviceinfox.console.ui.profile

import android.graphics.Bitmap
import android.graphics.Rect
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect as ComposeRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wwwescape.deviceinfox.R
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val MAX_ZOOM = 5f

/** Share of the shorter side the circle fills, leaving some of the picture visible around it. */
private const val CIRCLE_FRACTION = 0.9f

/** Where the picture sits behind the fixed crop circle. The picture always covers the whole
 * circle: at zoom 1 its shorter side equals the diameter, and panning stops at its edges. */
@Stable
private class CropState(private val imageWidth: Int, private val imageHeight: Int) {
    var zoom by mutableFloatStateOf(1f)
        private set
    var offset by mutableStateOf(Offset.Zero)
        private set
    private var viewport by mutableStateOf(IntSize.Zero)

    val center: Offset get() = Offset(viewport.width / 2f, viewport.height / 2f)
    val diameter: Float get() = min(viewport.width, viewport.height) * CIRCLE_FRACTION

    /** Screen pixels per bitmap pixel. */
    val scale: Float get() = diameter / min(imageWidth, imageHeight) * zoom

    fun onViewportChanged(size: IntSize) {
        // Offsets are in screen pixels, so keep the same part of the picture in the circle.
        val before = diameter
        viewport = size
        offset = clamp(if (before > 0f) offset * (diameter / before) else Offset.Zero)
    }

    fun onGesture(centroid: Offset, pan: Offset, zoomChange: Float) {
        val newZoom = (zoom * zoomChange).coerceIn(1f, MAX_ZOOM)
        val fromCenter = centroid - center
        val moved = (offset - fromCenter) * (newZoom / zoom) + fromCenter + pan
        zoom = newZoom
        offset = clamp(moved)
    }

    private fun clamp(desired: Offset): Offset {
        val maxX = max(0f, (imageWidth * scale - diameter) / 2f)
        val maxY = max(0f, (imageHeight * scale - diameter) / 2f)
        return Offset(desired.x.coerceIn(-maxX, maxX), desired.y.coerceIn(-maxY, maxY))
    }

    /** The square around the circle, in bitmap pixels. Null before the first layout. */
    fun cropRect(): Rect? {
        if (diameter <= 0f) return null
        val side = (diameter / scale).roundToInt().coerceIn(1, min(imageWidth, imageHeight))
        val left = (imageWidth / 2f - offset.x / scale - side / 2f).roundToInt().coerceIn(0, imageWidth - side)
        val top = (imageHeight / 2f - offset.y / scale - side / 2f).roundToInt().coerceIn(0, imageHeight - side)
        return Rect(left, top, left + side, top + side)
    }
}

/** WhatsApp-style "move and zoom under a circle" step for setting your own profile photo, shared
 * by Settings → Profile, Shared media and Safe Locker. Saving uploads right away, so there's no
 * separate Save on the calling screen. */
@Composable
fun ProfilePhotoCropDialog(source: Uri, onDismiss: () -> Unit, viewModel: ProfilePhotoViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    var bitmap by remember(source) { mutableStateOf<Bitmap?>(null) }

    val savedMessage = stringResource(R.string.console_profile_photo_updated)
    val loadFailedMessage = stringResource(R.string.console_profile_photo_load_failed)
    val networkErrorMessage = stringResource(R.string.console_error_network)
    LaunchedEffect(source) {
        val loaded = viewModel.load(source)
        if (loaded == null) {
            Toast.makeText(context, loadFailedMessage, Toast.LENGTH_LONG).show()
            currentOnDismiss()
        } else {
            bitmap = loaded
        }
    }
    LaunchedEffect(Unit) {
        viewModel.saveResult.collect { result ->
            when (result) {
                ProfilePhotoViewModel.SaveResult.Saved -> {
                    Toast.makeText(context, savedMessage, Toast.LENGTH_SHORT).show()
                    currentOnDismiss()
                }
                is ProfilePhotoViewModel.SaveResult.Failed ->
                    Toast.makeText(context, result.detail ?: networkErrorMessage, Toast.LENGTH_LONG).show()
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().background(Color.Black),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            IconButton(onClick = onDismiss, enabled = !isSaving, modifier = Modifier.align(Alignment.Start).padding(8.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.console_pin_cancel), tint = Color.White)
            }
            val loaded = bitmap
            val cropState = remember(loaded) { loaded?.let { CropState(it.width, it.height) } }
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (loaded == null || cropState == null) {
                    CircularProgressIndicator(color = Color.White)
                } else {
                    CropArea(bitmap = loaded, state = cropState, enabled = !isSaving)
                }
            }
            Text(
                text = stringResource(R.string.console_profile_photo_adjust_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
            )
            Button(
                onClick = {
                    val crop = cropState?.cropRect()
                    if (loaded != null && crop != null) viewModel.save(loaded, crop)
                },
                enabled = loaded != null && !isSaving,
                modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.console_profile_photo_set_action))
                }
            }
        }
    }
}

@Composable
private fun CropArea(bitmap: Bitmap, state: CropState, enabled: Boolean) {
    val image = remember(bitmap) { bitmap.asImageBitmap() }
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged(state::onViewportChanged)
            .pointerInput(state, enabled) {
                if (enabled) {
                    detectTransformGestures { centroid, pan, zoom, _ -> state.onGesture(centroid, pan, zoom) }
                }
            },
    ) {
        val imageScale = state.scale
        if (imageScale <= 0f) return@Canvas
        val topLeft = state.center + state.offset - Offset(bitmap.width * imageScale / 2f, bitmap.height * imageScale / 2f)
        withTransform({
            translate(topLeft.x, topLeft.y)
            scale(imageScale, imageScale, pivot = Offset.Zero)
        }) {
            drawImage(image)
        }

        val radius = state.diameter / 2f
        val outside = Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(ComposeRect(0f, 0f, size.width, size.height))
            addOval(ComposeRect(center = state.center, radius = radius))
        }
        drawPath(outside, Color.Black.copy(alpha = 0.6f))
        drawCircle(Color.White, radius = radius, center = state.center, style = Stroke(width = 2.dp.toPx()))
    }
}
