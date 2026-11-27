package com.calmlauncher.ui.search

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Message
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.calmlauncher.data.model.AppInfo
import com.calmlauncher.data.model.LauncherSettings
import com.calmlauncher.domain.AppListGrouping
import com.calmlauncher.domain.MathEvaluator
import com.calmlauncher.service.WallpaperPalette
import com.calmlauncher.ui.components.AppIconView
import com.calmlauncher.ui.components.GlassSurface
import com.calmlauncher.ui.theme.LocalLauncherTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class ContactResult(
    val name: String,
    val phone: String
)

private data class SystemSettingShortcut(
    val name: String,
    val subtitle: String,
    val action: String,
    val isLauncherSettings: Boolean = false
)

private val systemSettingsList = listOf(
    SystemSettingShortcut("Wi-Fi", "Network & internet", Settings.ACTION_WIFI_SETTINGS),
    SystemSettingShortcut("Bluetooth", "Connected devices", Settings.ACTION_BLUETOOTH_SETTINGS),
    SystemSettingShortcut("Battery", "Usage & saver", Settings.ACTION_BATTERY_SAVER_SETTINGS),
    SystemSettingShortcut("Display", "Brightness & dark theme", Settings.ACTION_DISPLAY_SETTINGS),
    SystemSettingShortcut("Sound", "Volume & vibration", Settings.ACTION_SOUND_SETTINGS),
    SystemSettingShortcut("Storage", "Files & space", Settings.ACTION_INTERNAL_STORAGE_SETTINGS),
    SystemSettingShortcut("Launcher Settings", "Customize Calm Launcher", "", isLauncherSettings = true)
)

@Composable
fun SearchOverlay(
    apps: List<AppInfo>,
    settings: LauncherSettings,
    palette: WallpaperPalette,
    onLaunchApp: (AppInfo) -> Unit,
    onOpenLauncherSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val theme = LocalLauncherTheme.current
    val focusRequester = remember { FocusRequester() }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var query by remember { mutableStateOf("") }
    var contacts by remember { mutableStateOf<List<ContactResult>>(emptyList()) }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    LaunchedEffect(query) {
        val q = query.trim()
        contacts = if (q.length >= 2) {
            queryContacts(context, q)
        } else {
            emptyList()
        }
    }

    val frequentApps = remember(apps) {
        apps.filterNot { it.isHidden }
            .sortedWith(
                compareByDescending<AppInfo> { it.launchCount }
                    .thenBy { it.effectiveLabel.lowercase() }
            )
            .take(8)
    }

    val mathAnswer = remember(query) { MathEvaluator.evaluate(query) }
    val matchingApps = remember(apps, query, settings.showHiddenInExactSearch) {
        AppListGrouping.filterForSearch(apps, query, settings.showHiddenInExactSearch).take(5)
    }
    val matchingSettings = remember(query) {
        val q = query.trim().replace("-", "")
        if (q.isEmpty()) emptyList()
        else systemSettingsList.filter {
            it.name.replace("-", "").contains(q, ignoreCase = true) ||
                it.subtitle.contains(q, ignoreCase = true)
        }
    }

    val tint = if (settings.glassColorAuto) palette.primaryAccent else Color(settings.glassCustomColorArgb)

    GlassSurface(
        style = settings.glassStyle,
        tintColor = tint,
        tintPercent = settings.glassTintPercent.coerceAtLeast(42),
        blurredWallpaper = palette.blurredBitmap,
        isDark = theme.isDark,
        cornerRadius = 0.dp,
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = statusTop + 14.dp, bottom = navBottom + 12.dp, start = 16.dp, end = 16.dp)
        ) {
            // Search box
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 11.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Search apps, contacts, settings, web",
                            color = Color.White.copy(alpha = 0.50f),
                            fontSize = 13.sp
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                        cursorBrush = SolidColor(theme.softAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Clear or close",
                    tint = Color.White.copy(alpha = 0.70f),
                    modifier = Modifier
                        .size(18.dp)
                        .clickable {
                            if (query.isNotEmpty()) query = "" else onClose()
                        }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                contentPadding = PaddingValues(bottom = 20.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (query.isBlank()) {
                    // Empty state: Frequent 4x2 grid
                    item(key = "freq_hdr") {
                        SectionTitle("FREQUENT")
                    }
                    val rows = frequentApps.chunked(4)
                    items(rows.size) { rowIndex ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        ) {
                            for (app in rows[rowIndex]) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onLaunchApp(app) }
                                        .padding(vertical = 6.dp)
                                ) {
                                    AppIconView(
                                        app = app,
                                        iconStyle = settings.iconStyle,
                                        iconShape = settings.iconShape,
                                        iconSize = 44.dp,
                                        iconPackPackage = settings.selectedIconPackPackage,
                                        showNotificationDot = settings.showNotificationDots
                                    )
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Text(
                                        text = app.effectiveLabel,
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            repeat(4 - rows[rowIndex].size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    val trimmed = query.trim()

                    // 1. Quick Answer
                    if (mathAnswer != null) {
                        item(key = "quick_answer") {
                            SectionTitle("QUICK ANSWER")
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(theme.softAccent)
                                    .clickable {
                                        clipboard.setText(AnnotatedString(mathAnswer))
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = "$trimmed =",
                                    color = theme.deepTint.copy(alpha = 0.75f),
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = mathAnswer,
                                    color = theme.deepTint,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    // If typed name is an app that is NOT installed, elevate Play Store row near the top
                    val elevatePlayStore = mathAnswer == null && matchingApps.isEmpty()
                    if (elevatePlayStore) {
                        item(key = "play_store_top") {
                            SectionTitle("PLAY STORE")
                            PlayStoreRow(
                                query = trimmed,
                                onClick = { openPlayStoreSearch(context, trimmed) }
                            )
                        }
                    }

                    // 2. Apps
                    if (matchingApps.isNotEmpty()) {
                        item(key = "apps_hdr") {
                            SectionTitle("APPS")
                        }
                        item(key = "apps_grp") {
                            GroupCard {
                                matchingApps.forEachIndexed { idx, app ->
                                    if (idx > 0) GroupDivider()
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onLaunchApp(app) }
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        AppIconView(
                                            app = app,
                                            iconStyle = settings.iconStyle,
                                            iconShape = settings.iconShape,
                                            iconSize = 24.dp,
                                            iconPackPackage = settings.selectedIconPackPackage,
                                            showNotificationDot = settings.showNotificationDots
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = app.effectiveLabel,
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Contacts
                    if (contacts.isNotEmpty()) {
                        item(key = "contacts_hdr") {
                            SectionTitle("CONTACTS")
                        }
                        item(key = "contacts_grp") {
                            GroupCard {
                                contacts.forEachIndexed { idx, contact ->
                                    if (idx > 0) GroupDivider()
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(theme.softAccent.copy(alpha = 0.25f))
                                        ) {
                                            Text(
                                                text = contact.name.take(1).uppercase(),
                                                color = theme.softAccent,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = contact.name,
                                                color = Color.White,
                                                fontSize = 13.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = contact.phone,
                                                color = Color.White.copy(alpha = 0.55f),
                                                fontSize = 10.sp
                                            )
                                        }
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.14f))
                                                .clickable {
                                                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contact.phone}"))
                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    runCatching { context.startActivity(intent) }
                                                }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Call,
                                                contentDescription = "Call",
                                                tint = theme.softAccent,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.14f))
                                                .clickable {
                                                    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${contact.phone}"))
                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    runCatching { context.startActivity(intent) }
                                                }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Message,
                                                contentDescription = "Message",
                                                tint = theme.softAccent,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. Settings
                    if (matchingSettings.isNotEmpty()) {
                        item(key = "settings_hdr") {
                            SectionTitle("SETTINGS")
                        }
                        item(key = "settings_grp") {
                            GroupCard {
                                matchingSettings.forEachIndexed { idx, shortcut ->
                                    if (idx > 0) GroupDivider()
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                if (shortcut.isLauncherSettings) {
                                                    onOpenLauncherSettings()
                                                } else {
                                                    runCatching {
                                                        context.startActivity(
                                                            Intent(shortcut.action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                        )
                                                    }
                                                }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(theme.softAccent.copy(alpha = 0.20f))
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Settings,
                                                contentDescription = null,
                                                tint = theme.softAccent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(text = shortcut.name, color = Color.White, fontSize = 13.sp)
                                            Text(text = shortcut.subtitle, color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 5. Play Store row directly below Settings (when not already elevated)
                    if (!elevatePlayStore && mathAnswer == null) {
                        item(key = "play_store_below") {
                            Spacer(modifier = Modifier.height(10.dp))
                            PlayStoreRow(
                                query = trimmed,
                                onClick = { openPlayStoreSearch(context, trimmed) }
                            )
                        }
                    }

                    // 6. Web fallback
                    if (mathAnswer == null) {
                        item(key = "web_hdr") {
                            SectionTitle("WEB")
                        }
                        item(key = "web_row") {
                            GroupCard {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val url = "https://www.google.com/search?q=${Uri.encode(trimmed)}"
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                )
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(theme.softAccent.copy(alpha = 0.20f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Public,
                                            contentDescription = null,
                                            tint = theme.softAccent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Search the web for \"$trimmed\"",
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Opens your browser",
                                            color = Color.White.copy(alpha = 0.55f),
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayStoreRow(query: String, onClick: () -> Unit) {
    val theme = LocalLauncherTheme.current
    GroupCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(theme.softAccent.copy(alpha = 0.20f))
            ) {
                Icon(
                    imageVector = Icons.Outlined.Shop,
                    contentDescription = null,
                    tint = theme.softAccent,
                    modifier = Modifier.size(14.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Search Play Store for '$query'",
                color = Color.White,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        color = Color.White.copy(alpha = 0.50f),
        fontSize = 10.sp,
        letterSpacing = 0.5.sp,
        modifier = Modifier.padding(start = 4.dp, top = 10.dp, bottom = 6.dp)
    )
}

@Composable
private fun GroupCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(0.5.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
    ) {
        content()
    }
}

@Composable
private fun GroupDivider() {
    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.07f))
}

private fun openPlayStoreSearch(context: Context, query: String) {
    val encoded = Uri.encode(query)
    val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=$encoded&c=apps"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val ok = runCatching { context.startActivity(marketIntent); true }.getOrDefault(false)
    if (!ok) {
        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/search?q=$encoded&c=apps")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(webIntent) }
    }
}

private suspend fun queryContacts(context: Context, query: String): List<ContactResult> =
    withContext(Dispatchers.IO) {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPerm) return@withContext emptyList()

        val results = mutableListOf<ContactResult>()
        val seen = mutableSetOf<String>()
        runCatching {
            val cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
                arrayOf("%$query%"),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )
            cursor?.use { c ->
                val nameIdx = c.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = c.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (c.moveToNext() && results.size < 4) {
                    val name = c.getString(nameIdx) ?: continue
                    val phone = c.getString(numIdx) ?: continue
                    if (seen.add(name)) {
                        results.add(ContactResult(name, phone))
                    }
                }
            }
        }
        results
    }
