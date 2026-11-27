package com.calmlauncher.service

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.calmlauncher.data.model.AppInfo
import com.calmlauncher.data.model.IconStyle
import org.xmlpull.v1.XmlPullParser

data class IconPackInfo(
    val packageName: String,
    val label: String
)

object IconLoader {

    private val cache = LruCache<String, Bitmap>(256)

    fun clearCache() {
        cache.evictAll()
    }

    fun getInstalledIconPacks(context: Context): List<IconPackInfo> {
        val pm = context.packageManager
        val intents = listOf(
            Intent("org.adw.launcher.THEMES"),
            Intent("com.novalauncher.THEME")
        )
        val seen = mutableSetOf<String>()
        val packs = mutableListOf<IconPackInfo>()
        for (intent in intents) {
            val resolved = runCatching { pm.queryIntentActivities(intent, 0) }.getOrDefault(emptyList())
            for (ri in resolved) {
                val pkg = ri.activityInfo.packageName
                if (seen.add(pkg)) {
                    packs.add(IconPackInfo(pkg, ri.loadLabel(pm).toString()))
                }
            }
        }
        return packs.sortedBy { it.label.lowercase() }
    }

    fun loadAppIconBitmap(
        context: Context,
        app: AppInfo,
        style: IconStyle,
        tintColor: Color,
        iconPackPackage: String?,
        sizePx: Int = 96
    ): Bitmap? {
        val cacheKey = "${app.uniqueKey}|$style|${tintColor.toArgb()}|$iconPackPackage|${app.customIconKey}"
        cache.get(cacheKey)?.let { return it }

        val pm = context.packageManager
        val component = ComponentName(app.packageName, app.activityName)

        // 1. Try icon pack if selected
        val packDrawable = iconPackPackage?.let { pkg ->
            loadFromIconPack(pm, pkg, component)
        }

        // 2. Load system app icon
        val rawDrawable = packDrawable ?: runCatching {
            pm.getActivityIcon(component)
        }.getOrElse {
            runCatching { pm.getApplicationIcon(app.packageName) }.getOrNull()
        } ?: return null

        val result = when (style) {
            IconStyle.ORIGINAL -> renderDrawableToBitmap(rawDrawable, sizePx)
            IconStyle.MONO -> renderThemedOrSilhouette(rawDrawable, sizePx, android.graphics.Color.WHITE)
            IconStyle.TINTED -> renderThemedOrSilhouette(rawDrawable, sizePx, tintColor.toArgb())
        }

        cache.put(cacheKey, result)
        return result
    }

    private fun renderDrawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(canvas)
        return bmp
    }

    private fun renderThemedOrSilhouette(
        drawable: Drawable,
        sizePx: Int,
        tintArgb: Int
    ): Bitmap {
        // Android 13+ (API 33): use native monochrome layer if the app provides one
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && drawable is AdaptiveIconDrawable) {
            val mono = drawable.monochrome
            if (mono != null) {
                val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                val bgAlpha = (0x38 shl 24) or (tintArgb and 0x00FFFFFF)
                canvas.drawColor(bgAlpha)
                val inset = (sizePx * 0.14f).toInt()
                mono.setBounds(inset, inset, sizePx - inset, sizePx - inset)
                mono.colorFilter = PorterDuffColorFilter(tintArgb, PorterDuff.Mode.SRC_IN)
                mono.draw(canvas)
                return bmp
            }
        }

        // Fallback: auto-generate a clean single-colour silhouette
        val source = renderDrawableToBitmap(drawable, sizePx)
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        // Subtle tinted container
        val bgColor = (0x33 shl 24) or (tintArgb and 0x00FFFFFF)
        canvas.drawColor(bgColor)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            val cm = ColorMatrix().apply { setSaturation(0f) }
            colorFilter = ColorMatrixColorFilter(cm)
        }
        val monoBmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val monoCanvas = Canvas(monoBmp)
        monoCanvas.drawBitmap(source, 0f, 0f, paint)

        val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = PorterDuffColorFilter(tintArgb, PorterDuff.Mode.SRC_ATOP)
        }
        val inset = (sizePx * 0.12f)
        val scale = (sizePx - inset * 2f) / sizePx.toFloat()
        canvas.save()
        canvas.translate(inset, inset)
        canvas.scale(scale, scale)
        canvas.drawBitmap(monoBmp, 0f, 0f, tintPaint)
        canvas.restore()

        return out
    }

    private fun loadFromIconPack(
        pm: PackageManager,
        packPackage: String,
        component: ComponentName
    ): Drawable? {
        return runCatching {
            val res = pm.getResourcesForApplication(packPackage)
            val xmlId = res.getIdentifier("appfilter", "xml", packPackage)
            if (xmlId == 0) return@runCatching null

            val target = "ComponentInfo{${component.packageName}/${component.className}}"
            val parser = res.getXml(xmlId)
            var drawableName: String? = null
            while (parser.eventType != XmlPullParser.END_DOCUMENT) {
                if (parser.eventType == XmlPullParser.START_TAG && parser.name == "item") {
                    val comp = parser.getAttributeValue(null, "component")
                    if (comp == target) {
                        drawableName = parser.getAttributeValue(null, "drawable")
                        break
                    }
                }
                parser.next()
            }
            val name = drawableName ?: return@runCatching null
            val resId = res.getIdentifier(name, "drawable", packPackage)
            if (resId != 0) res.getDrawable(resId, null) else null
        }.getOrNull()
    }
}
