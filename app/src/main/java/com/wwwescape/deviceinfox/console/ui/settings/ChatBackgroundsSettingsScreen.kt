package com.wwwescape.deviceinfox.console.ui.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.wwwescape.deviceinfox.R
import com.wwwescape.deviceinfox.console.data.settings.ChatBackground
import com.wwwescape.deviceinfox.console.data.settings.ChatBackgroundPreset
import java.io.File

private val TileShape = RoundedCornerShape(12.dp)

/** Settings → Messages → Chat backgrounds: a grid of None, Custom (pick from device), then every
 * [ChatBackgroundPreset]. A tap applies the choice right away, for both partners (see
 * `ChatBackgroundRepository`). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatBackgroundsSettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ConsoleSettingsViewModel = hiltViewModel(),
) {
    val selected by viewModel.chatBackground.collectAsStateWithLifecycle()
    val customPath by viewModel.chatBackgroundCustomPath.collectAsStateWithLifecycle()
    val isImporting by viewModel.isImportingChatBackground.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val invalidImageMessage = stringResource(R.string.console_chat_bg_import_failed)
    val syncFailedMessage = stringResource(R.string.console_chat_bg_sync_failed)

    LaunchedEffect(Unit) {
        viewModel.chatBackgroundError.collect { error ->
            val message = when (error) {
                ChatBackgroundError.INVALID_IMAGE -> invalidImageMessage
                ChatBackgroundError.SYNC_FAILED -> syncFailedMessage
            }
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    val pickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        viewModel.endPickerLaunch()
        if (uri != null) viewModel.importCustomChatBackground(uri)
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.console_settings_chat_backgrounds)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 100.dp),
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "shared_note", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = stringResource(R.string.console_chat_bg_shared_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item(key = "none") {
                BackgroundTile(
                    label = stringResource(R.string.console_chat_bg_none),
                    isSelected = selected == ChatBackground.None,
                    onClick = { viewModel.setChatBackground(ChatBackground.None) },
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Block, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item(key = "custom") {
                BackgroundTile(
                    label = stringResource(R.string.console_chat_bg_custom),
                    isSelected = selected is ChatBackground.Custom,
                    onClick = {
                        if (!isImporting) {
                            viewModel.beginPickerLaunch()
                            pickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    },
                ) {
                    CustomTileContent(customPath = customPath, isImporting = isImporting)
                }
            }
            items(ChatBackgroundPreset.entries, key = { it.key }) { preset ->
                BackgroundTile(
                    label = stringResource(preset.labelRes),
                    isSelected = (selected as? ChatBackground.Preset)?.preset == preset,
                    onClick = { viewModel.setChatBackground(ChatBackground.Preset(preset)) },
                ) {
                    AsyncImage(
                        model = preset.drawableRes,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

/** Shows the last imported custom image (if any) under a "+" badge, since tapping always opens
 * the picker to choose a new one. */
@Composable
private fun CustomTileContent(customPath: String?, isImporting: Boolean) {
    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        if (customPath != null) {
            AsyncImage(
                model = File(customPath),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (isImporting) {
            CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
        } else {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
    }
}

@Composable
private fun BackgroundTile(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .semantics { selected = isSelected }
            .clickable(role = Role.RadioButton, onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(9f / 16f)
                .clip(TileShape)
                .border(
                    width = if (isSelected) 3.dp else 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    shape = TileShape,
                ),
        ) {
            content()
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        )
    }
}

/** Short name of the current choice, for the row in Messages settings. */
@Composable
fun ChatBackground.displayName(): String = when (this) {
    ChatBackground.None -> stringResource(R.string.console_chat_bg_none)
    is ChatBackground.Custom -> stringResource(R.string.console_chat_bg_custom)
    is ChatBackground.Preset -> stringResource(preset.labelRes)
}
