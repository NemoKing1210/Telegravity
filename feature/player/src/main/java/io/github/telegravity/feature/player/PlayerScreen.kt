package io.github.telegravity.feature.player

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.text.format.DateUtils
import androidx.annotation.OptIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.component.GravityCard
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.MediaKind
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun PlayerScreen(onBack: () -> Unit, modifier: Modifier = Modifier, viewModel: PlayerViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SecureWindowWhileProtected(protected = state.media?.canBeSaved == false)
    DisposableEffect(Unit) {
        onDispose {
            viewModel.onAction(PlayerAction.SaveProgress)
            viewModel.releasePlayback()
        }
    }
    PlayerContent(
        state = state,
        platformPlayer = viewModel.platformPlayer,
        onAction = viewModel::onAction,
        onBack = onBack,
        modifier = modifier
    )
}

@OptIn(UnstableApi::class)
@Composable
fun PlayerContent(
    state: PlayerUiState,
    platformPlayer: Any?,
    onAction: (PlayerAction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var controlsVisible by rememberSaveable { mutableStateOf(true) }
    var interaction by remember { mutableIntStateOf(0) }
    val primaryFocus = remember { FocusRequester() }
    val promptFocus = remember { FocusRequester() }
    val surfaceFocus = remember { FocusRequester() }
    val promptVisible = state.resumePrompt != null
    val playing = state.isPlaying && !state.loading && state.error == null
    val canAutoHide = playing && !state.tracksVisible && !promptVisible
    val forcedVisible = !canAutoHide
    val overlayVisible = controlsVisible || forcedVisible
    val dispatch: (PlayerAction) -> Unit = { action ->
        controlsVisible = true
        interaction++
        onAction(action)
    }

    LaunchedEffect(
        state.isPlaying,
        state.loading,
        state.error,
        state.tracksVisible,
        promptVisible,
        interaction
    ) {
        if (canAutoHide) {
            delay(AUTO_HIDE_MS)
            controlsVisible = false
        }
    }
    LaunchedEffect(overlayVisible, promptVisible) {
        if (!overlayVisible) {
            return@LaunchedEffect
        }
        runCatching { (if (promptVisible) promptFocus else primaryFocus).requestFocus() }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(GravityColors.Background)
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    // Any remote press restarts the hide timer, as on every TV player.
                    interaction++
                }
                false
            }
    ) {
        PlayerMediaArea(state, platformPlayer, dispatch, Modifier.fillMaxSize())
        if (!overlayVisible) {
            HiddenKeySurface(surfaceFocus, onReveal = { controlsVisible = true })
        }
        if (overlayVisible) {
            PlayerOverlay(
                state = state,
                onBack = onBack,
                onAction = dispatch,
                primaryFocus = primaryFocus,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
        state.resumePrompt?.let { prompt ->
            ResumePromptPane(prompt, dispatch, promptFocus)
        }
    }
}

/** Full-bleed media surface; the controls float above it as an overlay. */
@OptIn(UnstableApi::class)
@Composable
private fun PlayerMediaArea(
    state: PlayerUiState,
    platformPlayer: Any?,
    onAction: (PlayerAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier) {
        when {
            state.error != null -> ErrorPane(
                error = state.error,
                fallbackAvailable = state.fallbackAvailable,
                onRetry = { onAction(PlayerAction.Retry) },
                onDownloadAndPlay = { onAction(PlayerAction.DownloadAndPlay) }
            )
            state.loading -> StatusText(stringResource(R.string.player_loading), "player_loading")
            state.photoPath != null -> PhotoPane(state.photoPath)
            state.documentPath != null -> DocumentPane(
                path = state.documentPath,
                fileName = state.media?.fileName,
                canBeSaved = state.media?.canBeSaved != false
            )
            platformPlayer is Player -> AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    PlayerView(context).apply {
                        useController = false
                        player = platformPlayer
                        keepScreenOn = true
                    }
                },
                update = { view ->
                    view.player = platformPlayer
                    view.resizeMode = state.scale.frameMode()
                }
            )
            else -> StatusText(stringResource(R.string.player_waiting), "player_waiting")
        }
    }
}

/**
 * Covers the video while the overlay is hidden so any D-pad key brings it back. Back and
 * Escape are left to the navigation host, and the focus is restored to the primary control.
 */
@Composable
private fun HiddenKeySurface(focusRequester: FocusRequester, onReveal: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("player_surface")
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) {
                    return@onKeyEvent false
                }
                when (event.key) {
                    Key.Back, Key.Escape -> false
                    else -> {
                        onReveal()
                        true
                    }
                }
            }
    )
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }
}

@Composable
private fun PlayerOverlay(
    state: PlayerUiState,
    onBack: () -> Unit,
    onAction: (PlayerAction) -> Unit,
    primaryFocus: FocusRequester,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(GravityColors.Scrim)
            .padding(horizontal = GravityDimens.contentHorizontalPadding, vertical = GravitySpacing.md)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            GravityCard(onClick = onBack, modifier = Modifier.testTag("player_back")) {
                Text(
                    text = stringResource(R.string.player_back),
                    style = MaterialTheme.typography.labelLarge,
                    color = GravityColors.TextPrimary
                )
            }
            Spacer(Modifier.width(GravitySpacing.md))
            Text(
                text = state.media?.caption ?: state.media?.fileName
                    ?: stringResource(R.string.player_fallback_title),
                modifier = Modifier
                    .weight(1f)
                    .testTag("player_title"),
                style = MaterialTheme.typography.headlineLarge,
                color = GravityColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (state.media?.kind?.isPlayable() == true) {
            Spacer(Modifier.height(GravitySpacing.md))
            ProgressRow(state)
        }
        if (state.tracksVisible) {
            Spacer(Modifier.height(GravitySpacing.md))
            TracksPanel(state, onAction)
        }
        Spacer(Modifier.height(GravitySpacing.md))
        Controls(state, onAction, primaryFocus)
    }
}

/** Asks how to continue instead of guessing; either answer starts playback. */
@Composable
private fun ResumePromptPane(prompt: ResumePrompt, onAction: (PlayerAction) -> Unit, focusRequester: FocusRequester) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GravityColors.Scrim)
            .padding(horizontal = GravityDimens.contentHorizontalPadding),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.player_resume_title),
                modifier = Modifier.testTag("player_resume_prompt"),
                style = MaterialTheme.typography.headlineLarge,
                color = GravityColors.TextPrimary
            )
            Spacer(Modifier.height(GravitySpacing.lg))
            Row(horizontalArrangement = Arrangement.spacedBy(GravitySpacing.md)) {
                GravityCard(
                    onClick = { onAction(PlayerAction.ResumeSaved) },
                    modifier = Modifier
                        .testTag("player_resume")
                        .focusRequester(focusRequester)
                ) {
                    Text(
                        text = stringResource(
                            R.string.player_resume_action,
                            DateUtils.formatElapsedTime(prompt.positionMs / 1000L)
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = GravityColors.TextPrimary
                    )
                }
                GravityCard(
                    onClick = { onAction(PlayerAction.StartOver) },
                    modifier = Modifier.testTag("player_start_over")
                ) {
                    Text(
                        text = stringResource(R.string.player_start_over),
                        style = MaterialTheme.typography.labelLarge,
                        color = GravityColors.TextPrimary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Controls(state: PlayerUiState, onAction: (PlayerAction) -> Unit, primaryFocus: FocusRequester) {
    val playable = state.media?.kind?.isPlayable() == true
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(GravitySpacing.md),
        verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)
    ) {
        if (playable) {
            PlaybackControls(state, onAction, primaryFocus)
        }
        GravityCard(
            onClick = { onAction(PlayerAction.ToggleFavorite) },
            modifier = Modifier
                .testTag("player_favorite")
                .then(if (playable) Modifier else Modifier.focusRequester(primaryFocus))
        ) {
            Text(
                text = stringResource(
                    if (state.isFavorite) R.string.player_unfavorite else R.string.player_favorite
                ),
                style = MaterialTheme.typography.labelLarge,
                color = if (state.isFavorite) GravityColors.Accent else GravityColors.TextPrimary
            )
        }
        if (state.hasTracks) {
            GravityCard(
                onClick = { onAction(PlayerAction.ToggleTracks) },
                modifier = Modifier.testTag("player_tracks_toggle")
            ) {
                Text(
                    text = stringResource(
                        if (state.tracksVisible) R.string.player_tracks_hide else R.string.player_tracks
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = GravityColors.TextPrimary
                )
            }
        }
        if (state.buffering) {
            Text(
                text = stringResource(R.string.player_buffering),
                modifier = Modifier.testTag("player_buffering"),
                style = MaterialTheme.typography.labelMedium,
                color = GravityColors.TextSecondary
            )
        }
    }
}

/** Transport and display controls; emitted into the controls row only for playable media. */
@Composable
private fun PlaybackControls(state: PlayerUiState, onAction: (PlayerAction) -> Unit, primaryFocus: FocusRequester) {
    GravityCard(
        onClick = { onAction(PlayerAction.SeekBy(-SEEK_STEP_MS)) },
        modifier = Modifier.testTag("player_rewind")
    ) {
        Text(
            text = stringResource(R.string.player_rewind),
            style = MaterialTheme.typography.labelLarge,
            color = GravityColors.TextPrimary
        )
    }
    GravityCard(
        onClick = { onAction(PlayerAction.TogglePlay) },
        modifier = Modifier
            .testTag("player_toggle")
            .focusRequester(primaryFocus)
    ) {
        Text(
            text = stringResource(
                if (state.isPlaying) R.string.player_pause else R.string.player_play
            ),
            style = MaterialTheme.typography.labelLarge,
            color = GravityColors.TextPrimary
        )
    }
    GravityCard(
        onClick = { onAction(PlayerAction.SeekBy(SEEK_STEP_MS)) },
        modifier = Modifier.testTag("player_forward")
    ) {
        Text(
            text = stringResource(R.string.player_forward),
            style = MaterialTheme.typography.labelLarge,
            color = GravityColors.TextPrimary
        )
    }
    GravityCard(
        onClick = { onAction(PlayerAction.CycleSpeed) },
        modifier = Modifier.testTag("player_speed")
    ) {
        Text(
            text = stringResource(R.string.player_speed, speedLabel(state.speed)),
            style = MaterialTheme.typography.labelLarge,
            color = GravityColors.TextPrimary
        )
    }
    GravityCard(
        onClick = { onAction(PlayerAction.CycleScale) },
        modifier = Modifier.testTag("player_scale")
    ) {
        Text(
            text = state.scale.label(),
            style = MaterialTheme.typography.labelLarge,
            color = GravityColors.TextPrimary
        )
    }
}

private fun MediaKind.isPlayable(): Boolean = this == MediaKind.VIDEO || this == MediaKind.AUDIO

/** Trims trailing zeros so the label reads 1× rather than 1,00× in the current locale. */
private fun speedLabel(speed: Float): String =
    String.format(Locale.getDefault(), "%.2f", speed).trimEnd('0').trimEnd('.', ',')

@Composable
private fun PlayerScale.label(): String = stringResource(
    when (this) {
        PlayerScale.FIT -> R.string.player_scale_fit
        PlayerScale.FILL -> R.string.player_scale_fill
        PlayerScale.ZOOM -> R.string.player_scale_zoom
    }
)

@OptIn(UnstableApi::class)
private fun PlayerScale.frameMode(): Int = when (this) {
    PlayerScale.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
    PlayerScale.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
    PlayerScale.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
}

@Composable
private fun DocumentPane(path: String, fileName: String?, canBeSaved: Boolean) {
    val context = LocalContext.current
    var failed by remember(path) { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = fileName ?: stringResource(R.string.player_document_fallback),
            modifier = Modifier.testTag("player_document_name"),
            style = MaterialTheme.typography.headlineLarge,
            color = GravityColors.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (failed) {
            Spacer(Modifier.height(GravitySpacing.md))
            Text(
                text = stringResource(R.string.player_document_no_handler),
                modifier = Modifier.testTag("player_document_error"),
                style = MaterialTheme.typography.bodyLarge,
                color = GravityColors.Error
            )
        }
        Spacer(Modifier.height(GravitySpacing.lg))
        if (canBeSaved) {
            GravityCard(
                onClick = { failed = !openDocument(context, path) },
                modifier = Modifier.testTag("player_document_open")
            ) {
                Text(
                    text = stringResource(R.string.player_document_open),
                    style = MaterialTheme.typography.labelLarge,
                    color = GravityColors.TextPrimary
                )
            }
        } else {
            Text(
                text = stringResource(R.string.player_protected_content),
                modifier = Modifier.testTag("player_protected"),
                style = MaterialTheme.typography.bodyLarge,
                color = GravityColors.TextSecondary
            )
        }
    }
}

/** Opens the downloaded file in whichever app can read it; a read grant is one-shot. */
private fun openDocument(context: Context, path: String): Boolean {
    val file = File(path)
    if (!file.exists()) {
        return false
    }
    return runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.documents", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, context.contentResolver.getType(uri) ?: "*/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }.isSuccess
}

@Composable
private fun PhotoPane(path: String) {
    val bitmap by produceState<Bitmap?>(initialValue = null, path) {
        value = withContext(Dispatchers.IO) { decodePhoto(path) }
    }
    val decoded = bitmap
    if (decoded == null) {
        StatusText(stringResource(R.string.player_photo_loading), "player_photo_loading")
    } else {
        Image(
            bitmap = decoded.asImageBitmap(),
            contentDescription = stringResource(R.string.player_photo_description),
            modifier = Modifier
                .fillMaxSize()
                .testTag("player_photo"),
            contentScale = ContentScale.Fit
        )
    }
}

/** Bounds decoded photos to roughly full-HD so a large Telegram photo cannot exhaust memory. */
private fun decodePhoto(path: String): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
        return null
    }
    var sample = 1
    while (bounds.outWidth / sample > MAX_PHOTO_EDGE || bounds.outHeight / sample > MAX_PHOTO_EDGE) {
        sample *= 2
    }
    return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
}

@Composable
private fun ProgressRow(state: PlayerUiState) {
    Column(modifier = Modifier.fillMaxWidth()) {
        val fraction = if (state.durationMs > 0L) {
            (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(GravitySpacing.xs)
                .background(GravityColors.SurfaceElevated)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(GravityColors.Accent)
            )
        }
        Spacer(Modifier.height(GravitySpacing.xs))
        Text(
            text = stringResource(
                R.string.player_time,
                DateUtils.formatElapsedTime(state.positionMs / 1000L),
                DateUtils.formatElapsedTime(state.durationMs / 1000L)
            ),
            modifier = Modifier.testTag("player_time"),
            style = MaterialTheme.typography.labelMedium,
            color = GravityColors.TextSecondary
        )
    }
}

@Composable
private fun StatusText(text: String, tag: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = text,
            modifier = Modifier.testTag(tag),
            style = MaterialTheme.typography.titleLarge,
            color = GravityColors.TextSecondary
        )
    }
}

@Composable
private fun ErrorPane(error: AppError, fallbackAvailable: Boolean, onRetry: () -> Unit, onDownloadAndPlay: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = when (error) {
                is AppError.Unsupported -> stringResource(R.string.player_error_unsupported)
                is AppError.NotFound -> stringResource(R.string.player_error_not_found)
                is AppError.Configuration -> stringResource(R.string.player_error_configuration)
                else -> stringResource(R.string.player_error_playback)
            },
            modifier = Modifier.testTag("player_error"),
            style = MaterialTheme.typography.titleLarge,
            color = GravityColors.Error
        )
        Spacer(Modifier.height(GravitySpacing.md))
        Row(horizontalArrangement = Arrangement.spacedBy(GravitySpacing.md)) {
            GravityCard(onClick = onRetry, modifier = Modifier.testTag("player_retry")) {
                Text(
                    text = stringResource(R.string.player_retry),
                    style = MaterialTheme.typography.labelLarge,
                    color = GravityColors.TextPrimary
                )
            }
            if (fallbackAvailable) {
                GravityCard(
                    onClick = onDownloadAndPlay,
                    modifier = Modifier.testTag("player_download_and_play")
                ) {
                    Text(
                        text = stringResource(R.string.player_download_and_play),
                        style = MaterialTheme.typography.labelLarge,
                        color = GravityColors.TextPrimary
                    )
                }
            }
        }
    }
}

private const val SEEK_STEP_MS = 10_000L
private const val MAX_PHOTO_EDGE = 1920

/** Controls retreat after this much uninterrupted playback, as on every TV player. */
private const val AUTO_HIDE_MS = 4_000L
