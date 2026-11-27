package com.calmlauncher.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.calmlauncher.data.model.GlassStyle

@Composable
fun GlassSurface(
    style: GlassStyle,
    tintColor: Color,
    tintPercent: Int,
    blurredWallpaper: Bitmap?,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val tintAlpha = (tintPercent.coerceIn(5, 85) / 100f)

    val overlayColor = when (style) {
        GlassStyle.CLEAR -> Color.White.copy(alpha = 0.08f)
        GlassStyle.TINTED -> tintColor.copy(alpha = tintAlpha)
        GlassStyle.SOLID -> if (isDark) Color(0xFF161120).copy(alpha = 0.94f) else Color(0xFFF3EFF6).copy(alpha = 0.94f)
    }

    val borderColor = when (style) {
        GlassStyle.CLEAR -> Color.White.copy(alpha = 0.38f)
        GlassStyle.TINTED -> Color(0xFFFFDCE6).copy(alpha = 0.34f)
        GlassStyle.SOLID -> if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f)
    }

    val imageBitmap = remember(blurredWallpaper) {
        blurredWallpaper?.asImageBitmap()
    }

    Box(
        modifier = modifier
            .clip(shape)
            .then(
                if (style != GlassStyle.SOLID && imageBitmap != null) {
                    Modifier
                } else {
                    Modifier
                }
            )
            .background(overlayColor)
            .border(width = 0.5.dp, color = borderColor, shape = shape)
    ) {
        if (style != GlassStyle.SOLID && imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = if (style == GlassStyle.CLEAR) 0.32f else 0.42f,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.14f),
                                overlayColor
                            )
                        )
                    )
            )
        }
        content()
    }
}
