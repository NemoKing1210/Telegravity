package io.github.telegravity.feature.player

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.component.GravityCard
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.MediaKind
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun PlayerScreen(onBack: () -> Unit, modifier: Modifier = Modifier, viewModel: PlayerViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val photoPosition by viewModel.photoPosition.collectAsStateWithLifecycle()
    SecureWindowWhileProtected(protected = state.media?.canBeSaved == false)
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.pausePlayback() }
    DisposableEffect(Unit) {
        onDispose { viewModel.releasePlayback() }
    }
    val leave = {
        viewModel.releasePlayback()
        onBack()
    }
    if (viewModel.isGallery) {
        PhotoGalleryContent(photoPosition, state, viewModel::onAction, leave, modifier)
    } else {
        PlayerContent(state, viewModel.platformPlayer, viewModel::onAction, leave, modifier)
    }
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
    if (state.media?.kind == MediaKind.PHOTO) {
        PhotoGalleryContent(null, state, onAction, onBack, modifier, gallery = false)
        return
    }
    var controlsVisible by rememberSaveable { mutableStateOf(true) }
    var interaction by remember { mutableIntStateOf(0) }
    var timelineFocused by remember { mutableStateOf(false) }
    var optionsOpen by remember { mutableStateOf(false) }
    var seekTargetMs by remember { mutableStateOf<Long?>(null) }
    val primaryFocus = remember { FocusRequester() }
    val promptFocus = remember { FocusRequester() }
    val surfaceFocus = remember { FocusRequester() }
    val hasError = state.error != null
    val resumePrompt = state.resumePrompt.takeUnless { hasError }
    val promptVisible = resumePrompt != null
    val playable = state.media?.kind?.isPlayable() == true
    val playing = state.isActivelyPlaying
    // Modal states, a focused timeline and a pending seek all suspend the four-second hide.
    val canAutoHide = playing && !state.tracksVisible && !promptVisible &&
        !timelineFocused && !optionsOpen && seekTargetMs == null
    val forcedVisible = !canAutoHide
    val overlayVisible = controlsVisible || forcedVisible
    val dispatch: (PlayerAction) -> Unit = { action ->
        controlsVisible = true
        interaction++
        onAction(action)
    }

    PlayerBackHandler(
        seekTargetMs = seekTargetMs,
        optionsLayerOpen = !hasError && (optionsOpen || state.tracksVisible),
        primaryFocus = primaryFocus,
        onCancelSeek = { seekTargetMs = null },
        onBack = onBack
    )

    AutoHideOverlay(canAutoHide = canAutoHide, interaction = interaction) {
        controlsVisible = false
    }
    LaunchedEffect(overlayVisible, promptVisible, hasError, playable) {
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
        PlayerMediaArea(state, platformPlayer, dispatch, primaryFocus, Modifier.fillMaxSize())
        if (!overlayVisible) {
            HiddenKeySurface(surfaceFocus, onReveal = { controlsVisible = true })
        }
        if (overlayVisible && !promptVisible) {
            PlayerOverlay(
                state = state,
                onAction = dispatch,
                primaryFocus = primaryFocus,
                seekTargetMs = seekTargetMs,
                onSeekTargetChange = { seekTargetMs = it },
                onTimelineFocusChanged = { timelineFocused = it },
                onOptionsOpenChanged = { optionsOpen = it }
            )
        }
        resumePrompt?.let { prompt ->
            ResumePromptPane(prompt, dispatch, promptFocus)
        }
    }
}

/** The overlay retreats four seconds after the last key press, unless something holds it open. */
@Composable
private fun AutoHideOverlay(canAutoHide: Boolean, interaction: Int, onHide: () -> Unit) {
    LaunchedEffect(canAutoHide, interaction) {
        if (canAutoHide) {
            delay(AUTO_HIDE_MS)
            onHide()
        }
    }
}

/**
 * Back unwinds the innermost layer first: the pending seek, then an open panel or the tracks
 * list, and only then the route. The visible Back control runs through the same chain.
 */
@Composable
private fun PlayerBackHandler(
    seekTargetMs: Long?,
    optionsLayerOpen: Boolean,
    primaryFocus: FocusRequester,
    onCancelSeek: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(enabled = seekTargetMs == null && !optionsLayerOpen) { onBack() }
    BackHandler(enabled = seekTargetMs != null) {
        onCancelSeek()
        runCatching { primaryFocus.requestFocus() }
    }
}

/** Full-bleed media surface; the controls float above it as an overlay. */
@OptIn(UnstableApi::class)
@Composable
internal fun PlayerMediaArea(
    state: PlayerUiState,
    platformPlayer: Any?,
    onAction: (PlayerAction) -> Unit,
    retryFocus: FocusRequester,
    modifier: Modifier = Modifier
) {
    Box(modifier) {
        when {
            state.error != null -> ErrorPane(
                error = state.error,
                fallbackAvailable = state.fallbackAvailable,
                retryFocus = retryFocus,
                onRetry = { onAction(PlayerAction.Retry) },
                onDownloadAndPlay = { onAction(PlayerAction.DownloadAndPlay) }
            )
            state.loading -> StatusText(stringResource(R.string.player_loading), "player_loading")
            state.photoPath != null -> key(state.media?.key, state.photoPath) { PhotoPane(state.photoPath) }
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
private fun ErrorPane(
    error: AppError,
    fallbackAvailable: Boolean,
    retryFocus: FocusRequester,
    onRetry: () -> Unit,
    onDownloadAndPlay: () -> Unit
) {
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
            GravityCard(onClick = onRetry, modifier = Modifier.focusRequester(retryFocus).testTag("player_retry")) {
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

internal const val SEEK_STEP_MS = 10_000L
private const val MAX_PHOTO_EDGE = 1920

/** Controls retreat after this much uninterrupted playback, as on every TV player. */
private const val AUTO_HIDE_MS = 4_000L
