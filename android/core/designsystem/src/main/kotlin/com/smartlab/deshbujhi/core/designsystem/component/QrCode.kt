package com.smartlab.deshbujhi.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder

/** Draws [text] as a QR code that fills the space it is given. */
@Composable
fun QrCode(text: String, description: String, color: Color, modifier: Modifier = Modifier) {
    val matrix = remember(text) { Encoder.encode(text, ErrorCorrectionLevel.M).matrix }
    Canvas(modifier.semantics { contentDescription = description }) {
        val cell = size.minDimension / matrix.width
        val square = Size(cell, cell)
        for (y in 0 until matrix.height) {
            for (x in 0 until matrix.width) {
                if (matrix.get(x, y).toInt() == 1) drawRect(color, Offset(x * cell, y * cell), square)
            }
        }
    }
}
