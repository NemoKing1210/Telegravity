package io.github.telegravity.feature.onboarding

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import io.github.telegravity.core.designsystem.theme.GravityShapes

/** Renders the TDLib `tg://login?token=…` link as a scannable QR code. */
@Composable
fun QrCodeImage(link: String, modifier: Modifier = Modifier) {
    val bitmap = remember(link) { runCatching { render(link) }.getOrNull() }
    Box(
        modifier = modifier
            .clip(GravityShapes.compact)
            .background(Color.White)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap == null) {
            // The link is a sign-in credential: it is never shown as text, only as a QR code.
            Text(
                text = stringResource(R.string.onboarding_qr_unavailable),
                color = Color.Black
            )
        } else {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = stringResource(R.string.onboarding_qr_content_description),
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

private fun render(content: String): Bitmap {
    val size = QR_SIZE_PX
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size)
    val pixels = IntArray(size * size)
    for (y in 0 until size) {
        for (x in 0 until size) {
            pixels[y * size + x] = if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
        }
    }
    return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
}

private const val QR_SIZE_PX = 640
