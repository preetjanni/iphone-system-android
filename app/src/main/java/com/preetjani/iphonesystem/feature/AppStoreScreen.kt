package com.preetjani.iphonesystem.feature

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.preetjani.iphonesystem.RustBridge
import com.preetjani.iphonesystem.Screen
import com.preetjani.iphonesystem.data.appIconBitmap
import com.preetjani.iphonesystem.data.isInstalled
import com.preetjani.iphonesystem.data.launchPackage
import com.preetjani.iphonesystem.data.openPlayStorePage
import com.preetjani.iphonesystem.data.openPlayStoreSearch
import com.preetjani.iphonesystem.ui.IOS
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class StoreTab(val label: String, val icon: ImageVector) {
    TODAY("Today", Icons.Filled.Today),
    GAMES("Games", Icons.Filled.SportsEsports),
    APPS("Apps", Icons.Filled.Apps),
    SEARCH("Search", Icons.Filled.Search),
}

private val TileGradients: List<List<Color>> = listOf(
    listOf(Color(0xFF0A84FF), Color(0xFF5E5CE6)),
    listOf(Color(0xFFFF375F), Color(0xFFFF9F0A)),
    listOf(Color(0xFF30D158), Color(0xFF64D2FF)),
    listOf(Color(0xFFBF5AF2), Color(0xFFFF375F)),
    listOf(Color(0xFFFF9F0A), Color(0xFFFFD60A)),
    listOf(Color(0xFF64D2FF), Color(0xFF0A84FF)),
    listOf(Color(0xFF5E5CE6), Color(0xFFBF5AF2)),
    listOf(Color(0xFF32ADE6), Color(0xFF30D158)),
)

private fun gradientFor(name: String): List<Color> {
    val idx = ((name.hashCode() % TileGradients.size) + TileGradients.size) % TileGradients.size
    return TileGradients[idx]
}

/**
 * App Store-look page. Real actions only: GET opens the app's real Google
 * Play Store page, OPEN launches the installed app, Search opens a real
 * Play Store search. Catalog data comes from the Rust core (RustBridge).
 */
@Composable
fun AppStoreScreen(onNavigate: (Screen) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val catalog = remember { RustBridge.catalog() }
    var tab by remember { mutableStateOf(StoreTab.TODAY) }

    // Returning from Play Store / an opened app must refresh GET vs OPEN.
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh++ }

    val today = remember(catalog) { catalog.filter { it.section == "today" } }
    val games = remember(catalog) { catalog.filter { it.section == "games" } }
    val apps = remember(catalog) { catalog.filter { it.section == "apps" } }

    fun openEntry(entry: RustBridge.StoreEntry) {
        if (isInstalled(context, entry.packageName)) {
            if (!launchPackage(context, entry.packageName)) {
                Toast.makeText(context, "${entry.name} khul nahi paya", Toast.LENGTH_SHORT).show()
                openPlayStorePage(context, entry.packageName)
            }
        } else {
            openPlayStorePage(context, entry.packageName)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (tab) {
                StoreTab.TODAY -> TodayTab(today, refresh, onBack) { openEntry(it) }
                StoreTab.GAMES -> ListTab("Games", games, refresh, onBack) { openEntry(it) }
                StoreTab.APPS -> ListTab("Apps", apps, refresh, onBack) { openEntry(it) }
                StoreTab.SEARCH -> SearchTab(catalog, refresh, onBack) { openEntry(it) }
            }
        }

        // Honesty note, always visible above the tab bar.
        Text(
            "Install Google Play Store se hoga. iPhone ke apps Android par nahi chalte.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

        // Bottom tab bar (real switching).
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .navigationBarsPadding()
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            for (t in StoreTab.values()) {
                val selected = t == tab
                Column(
                    modifier = Modifier
                        .width(72.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { tab = t }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        t.icon,
                        contentDescription = t.label,
                        tint = if (selected) IOS.Blue else IOS.Gray,
                        modifier = Modifier.size(26.dp),
                    )
                    Text(
                        t.label,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) IOS.Blue else IOS.Gray,
                    )
                }
            }
        }
    }
}

@Composable
private fun StoreHeader(title: String, subtitle: String?, onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = IOS.Blue,
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable { onBack() }
                    .padding(2.dp),
            )
            Spacer(Modifier.width(8.dp))
            if (subtitle != null) {
                Text(
                    subtitle.uppercase(),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(title, style = MaterialTheme.typography.displayLarge)
    }
}

@Composable
private fun TodayTab(
    entries: List<RustBridge.StoreEntry>,
    refresh: Int,
    onBack: () -> Unit,
    onOpen: (RustBridge.StoreEntry) -> Unit,
) {
    val dateText = remember {
        SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date())
    }
    val featured = entries.take(3)
    val rest = entries.drop(3)
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item { StoreHeader(title = "Today", subtitle = dateText, onBack = onBack) }
        item { Spacer(Modifier.height(12.dp)) }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(featured, key = { it.packageName }) { entry ->
                    FeaturedCard(entry = entry, refresh = refresh, onOpen = { onOpen(entry) })
                }
            }
        }
        if (rest.isNotEmpty()) {
            item {
                Text(
                    "Featured Apps",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 4.dp),
                )
            }
            items(rest, key = { it.packageName }) { entry ->
                StoreRow(entry = entry, refresh = refresh, onOpen = { onOpen(entry) })
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun FeaturedCard(
    entry: RustBridge.StoreEntry,
    refresh: Int,
    onOpen: () -> Unit,
) {
    val context = LocalContext.current
    val installed = remember(refresh, entry.packageName) { isInstalled(context, entry.packageName) }
    Column(
        modifier = Modifier
            .width(300.dp)
            .height(380.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(gradientFor(entry.name)))
            .clickable { onOpen() }
            .padding(20.dp),
    ) {
        Text(
            "FEATURED",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White.copy(alpha = 0.85f),
        )
        Spacer(Modifier.height(10.dp))
        StoreIcon(entry = entry, installed = installed, sizeDp = 72)
        Spacer(Modifier.height(16.dp))
        Text(
            entry.name,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            entry.tagline,
            fontSize = 16.sp,
            color = Color.White.copy(alpha = 0.9f),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.weight(1f))
        GetOpenPill(installed = installed, onDark = true, onClick = onOpen)
    }
}

@Composable
private fun ListTab(
    title: String,
    entries: List<RustBridge.StoreEntry>,
    refresh: Int,
    onBack: () -> Unit,
    onOpen: (RustBridge.StoreEntry) -> Unit,
) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item { StoreHeader(title = title, subtitle = null, onBack = onBack) }
        item { Spacer(Modifier.height(8.dp)) }
        items(entries, key = { it.packageName }) { entry ->
            StoreRow(entry = entry, refresh = refresh, onOpen = { onOpen(entry) })
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun SearchTab(
    catalog: List<RustBridge.StoreEntry>,
    refresh: Int,
    onBack: () -> Unit,
    onOpen: (RustBridge.StoreEntry) -> Unit,
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()
    val results = remember(q, catalog) {
        if (q.isEmpty()) emptyList()
        else catalog.filter {
            it.name.lowercase().contains(q) || it.tagline.lowercase().contains(q)
        }
    }
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item { StoreHeader(title = "Search", subtitle = null, onBack = onBack) }
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        fontSize = 17.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(IOS.Blue),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        if (query.isNotBlank()) openPlayStoreSearch(context, query.trim())
                    }),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Filled.Search,
                                contentDescription = null,
                                tint = IOS.Gray,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (query.isEmpty()) {
                                    Text(
                                        "Games, Apps, and More",
                                        fontSize = 17.sp,
                                        color = IOS.Gray,
                                    )
                                }
                                inner()
                            }
                        }
                    },
                )
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (query.isBlank()) IOS.Gray3 else IOS.Blue)
                        .clickable(enabled = query.isNotBlank()) {
                            openPlayStoreSearch(context, query.trim())
                        }
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "Play Store par Search karo",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                }
            }
        }
        if (q.isNotEmpty()) {
            item {
                Text(
                    if (results.isEmpty()) "Is list me kuch nahi mila — upar wale button se Play Store par search karo."
                    else "Is list me mile apps",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
            items(results, key = { it.packageName }) { entry ->
                StoreRow(entry = entry, refresh = refresh, onOpen = { onOpen(entry) })
            }
        } else {
            item {
                Text(
                    "App ka naam likho — list me turant result dikhega, aur button se poora Play Store search khulega.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun StoreRow(
    entry: RustBridge.StoreEntry,
    refresh: Int,
    onOpen: () -> Unit,
) {
    val context = LocalContext.current
    val installed = remember(refresh, entry.packageName) { isInstalled(context, entry.packageName) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen() }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StoreIcon(entry = entry, installed = installed, sizeDp = 58)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                entry.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                entry.tagline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(10.dp))
        GetOpenPill(installed = installed, onDark = false, onClick = onOpen)
    }
    HorizontalDivider(
        modifier = Modifier.padding(start = 86.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
    )
}

/** Real app icon when installed; otherwise a drawn letter tile (no fake artwork). */
@Composable
private fun StoreIcon(entry: RustBridge.StoreEntry, installed: Boolean, sizeDp: Int) {
    val context = LocalContext.current
    val bitmap = remember(installed, entry.packageName) {
        if (installed) appIconBitmap(context, entry.packageName) else null
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = entry.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape((sizeDp * 0.225f).dp)),
        )
    } else {
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape((sizeDp * 0.225f).dp))
                .background(Brush.verticalGradient(gradientFor(entry.name))),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                entry.name.trim().firstOrNull()?.uppercase() ?: "?",
                fontSize = (sizeDp * 0.42f).sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
        }
    }
}

/** iOS GET / OPEN pill: gray pill with blue text (white pill on featured cards). */
@Composable
private fun GetOpenPill(installed: Boolean, onDark: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (onDark) Color.White else MaterialTheme.colorScheme.surfaceVariant)
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (installed) "OPEN" else "GET",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = IOS.Blue,
        )
    }
}
