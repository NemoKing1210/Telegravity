package io.github.telegravity.feature.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.component.GravityCard
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.media.PlaybackTrack
import java.util.Locale

/** Audio and subtitle choices, scrollable so a long track list never pushes the controls off. */
@Composable
internal fun TracksPanel(state: PlayerUiState, onAction: (PlayerAction) -> Unit) {
    val firstFocus = remember { FocusRequester() }
    val audio = state.audioTracks.takeIf { it.size > 1 }.orEmpty()
    val initialAudio = (audio.firstOrNull { it.selected } ?: audio.firstOrNull())?.id
    val initialText = state.textTracks.firstOrNull { it.selected }?.id
    LaunchedEffect(initialAudio, initialText) { firstFocus.requestFocus() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = TRACKS_PANEL_MAX_HEIGHT)
            .verticalScroll(rememberScrollState())
            .testTag("player_tracks"),
        verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)
    ) {
        if (audio.isNotEmpty()) {
            SectionTitle(stringResource(R.string.player_audio_tracks), "player_tracks_audio_title")
            audio.forEachIndexed { index, track ->
                TrackRow(
                    label = trackLabel(track, index),
                    selected = track.selected,
                    tag = "player_track_audio_${track.id}",
                    modifier = if (track.id == initialAudio) Modifier.focusRequester(firstFocus) else Modifier,
                    onClick = { onAction(PlayerAction.SelectAudioTrack(track.id)) }
                )
            }
        }
        if (state.textTracks.isNotEmpty()) {
            SectionTitle(stringResource(R.string.player_subtitles), "player_tracks_text_title")
            TrackRow(
                label = stringResource(R.string.player_subtitles_off),
                selected = state.textTracks.none { it.selected },
                tag = "player_track_text_off",
                modifier = if (initialAudio == null && initialText == null) {
                    Modifier.focusRequester(firstFocus)
                } else {
                    Modifier
                },
                onClick = { onAction(PlayerAction.SelectTextTrack(null)) }
            )
            state.textTracks.forEachIndexed { index, track ->
                TrackRow(
                    label = trackLabel(track, index),
                    selected = track.selected,
                    tag = "player_track_text_${track.id}",
                    modifier = if (initialAudio == null && track.id == initialText) {
                        Modifier.focusRequester(firstFocus)
                    } else {
                        Modifier
                    },
                    onClick = { onAction(PlayerAction.SelectTextTrack(track.id)) }
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String, tag: String) {
    Text(
        text = text,
        modifier = Modifier.testTag(tag),
        style = MaterialTheme.typography.labelLarge,
        color = GravityColors.TextSecondary
    )
}

@Composable
private fun TrackRow(label: String, selected: Boolean, tag: String, modifier: Modifier, onClick: () -> Unit) {
    GravityCard(onClick = onClick, modifier = modifier.testTag(tag), selected = selected) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) GravityColors.Accent else GravityColors.TextPrimary
        )
    }
}

@Composable
private fun trackLabel(track: PlaybackTrack, index: Int): String = track.language?.let(::languageName)
    ?: track.label
    ?: track.mimeType
    ?: stringResource(R.string.player_track_fallback, index + 1)

private fun languageName(language: String): String =
    Locale.forLanguageTag(language).displayLanguage.takeIf { it.isNotBlank() }
        ?: language.uppercase(Locale.ROOT)

private val TRACKS_PANEL_MAX_HEIGHT = 200.dp
