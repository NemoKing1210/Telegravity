package io.github.telegravity.app.navigation

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.telegravity.core.domain.AccountRepository
import io.github.telegravity.core.domain.MediaRepository
import io.github.telegravity.core.model.MediaKey
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext

@HiltViewModel
class MediaArtworkViewModel @Inject constructor(
    accounts: AccountRepository,
    private val media: MediaRepository
) : ViewModel() {
    val account = accounts.account

    fun observePaths(key: MediaKey) = media.observePreviewPath(key)
}

@Composable
internal fun MediaArtwork(mediaKey: MediaKey, viewModel: MediaArtworkViewModel) {
    key(mediaKey) {
        val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = viewModel) {
            viewModel.observePaths(mediaKey).collectLatest { path ->
                value = null
                if (path != null) value = withContext(Dispatchers.IO) { decodeArtwork(path) }
            }
        }
        bitmap?.let {
            Image(
                bitmap = it,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().testTag("media_artwork"),
                contentScale = ContentScale.Crop
            )
        }
    }
}

private fun decodeArtwork(path: String): ImageBitmap? {
    val dimensions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, dimensions)
    if (dimensions.outWidth <= 0 || dimensions.outHeight <= 0) return null
    var sample = 1
    while (maxOf(dimensions.outWidth, dimensions.outHeight) / sample > MAX_ARTWORK_EDGE) {
        sample *= 2
    }
    return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
}

private const val MAX_ARTWORK_EDGE = 640
