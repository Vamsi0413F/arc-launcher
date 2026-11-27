package com.calmlauncher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calmlauncher.data.model.AppInfo
import com.calmlauncher.data.model.IconShape
import com.calmlauncher.data.model.IconStyle
import com.calmlauncher.service.IconLoader
import com.calmlauncher.ui.theme.LocalLauncherTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AppIconView(
    app: AppInfo,
    iconStyle: IconStyle,
    iconShape: IconShape,
    iconSize: Dp,
    iconPackPackage: String?,
    showNotificationDot: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val theme = LocalLauncherTheme.current
    val density = LocalDensity.current
    val sizePx = with(density) { iconSize.roundToPx().coerceAtLeast(48) }

    var bitmap by remember(
        app.uniqueKey,
        iconStyle,
        theme.softAccent,
        iconPackPackage,
        app.customIconKey
    ) {
        mutableStateOf<ImageBitmap?>(null)
    }

    LaunchedEffect(app.uniqueKey, iconStyle, theme.softAccent, iconPackPackage, app.customIconKey) {
        val loaded = withContext(Dispatchers.IO) {
            IconLoader.loadAppIconBitmap(
                context = context,
                app = app,
                style = iconStyle,
                tintColor = theme.softAccent,
                iconPackPackage = iconPackPackage,
                sizePx = sizePx
            )?.asImageBitmap()
        }
        bitmap = loaded
    }

    val shape = when (iconShape) {
        IconShape.ROUNDED_SQUARE -> RoundedCornerShape(iconSize * 0.28f)
        IconShape.CIRCLE -> CircleShape
        IconShape.SQUIRCLE -> RoundedCornerShape(iconSize * 0.38f)
        IconShape.SYSTEM -> RoundedCornerShape(iconSize * 0.22f)
    }

    Box(modifier = modifier.size(iconSize)) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = app.effectiveLabel,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .clip(shape)
                    .then(
                        if (iconStyle == IconStyle.TINTED) {
                            Modifier.border(0.5.dp, theme.softAccent.copy(alpha = 0.30f), shape)
                        } else {
                            Modifier
                        }
                    )
            )
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .matchParentSize()
                    .clip(shape)
                    .background(theme.softAccent.copy(alpha = 0.20f))
                    .border(0.5.dp, theme.softAccent.copy(alpha = 0.30f), shape)
            ) {
                Text(
                    text = app.effectiveLabel.take(1).uppercase(),
                    color = theme.softAccent,
                    fontSize = 11.sp
                )
            }
        }

        if (showNotificationDot && app.unreadCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(theme.softAccent)
                    .border(1.5.dp, theme.deepTint, CircleShape)
            )
        }
    }
}
