package com.preetjani.iphonesystem.feature

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.preetjani.iphonesystem.Screen
import com.preetjani.iphonesystem.data.Prefs
import com.preetjani.iphonesystem.ui.IOS
import org.json.JSONArray
import org.json.JSONObject

private data class BrowserTab(val url: String, val title: String)
private data class Bookmark(val url: String, val title: String)

private const val START_URL = "https://www.google.com"
private const val DESKTOP_UA =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
        "(KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

/** Turns typed text into a real URL: no dot / has spaces -> Google search. */
private fun toUrl(input: String): String {
    val text = input.trim()
    if (text.isEmpty()) return START_URL
    if (text.startsWith("http://") || text.startsWith("https://")) return text
    return if (!text.contains('.') || text.contains(' ')) {
        "https://www.google.com/search?q=" + Uri.encode(text)
    } else {
        "https://$text"
    }
}

/**
 * Safari-look browser on a real WebView: bottom address bar, back/forward,
 * share, real tabs, stored bookmarks, progress bar, desktop-site toggle.
 */
@Composable
fun BrowserScreen(onNavigate: (Screen) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current

    // Explicit MutableState holders: WebView callbacks capture these safely.
    val currentUrl = remember { mutableStateOf(START_URL) }
    val currentTitle = remember { mutableStateOf("Google") }
    val addressText = remember { mutableStateOf(START_URL) }
    val addressFocused = remember { mutableStateOf(false) }
    val progress = remember { mutableIntStateOf(0) }
    val canGoBackState = remember { mutableStateOf(false) }
    val canGoForwardState = remember { mutableStateOf(false) }
    val tabsState = remember { mutableStateOf(listOf(BrowserTab(START_URL, "Google"))) }
    val activeTab = remember { mutableIntStateOf(0) }
    val desktopSite = remember { mutableStateOf(false) }

    var showTabs by remember { mutableStateOf(false) }
    var showBookmarks by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var bookmarks by remember { mutableStateOf(loadBookmarks(context)) }

    fun syncActiveTab(url: String, title: String) {
        val tabs = tabsState.value.toMutableList()
        val idx = activeTab.intValue
        if (idx in tabs.indices) {
            tabs[idx] = BrowserTab(url, title)
            tabsState.value = tabs
        }
    }

    val webView = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): Boolean = false // load inside this WebView

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    if (url != null) {
                        currentUrl.value = url
                        if (!addressFocused.value) addressText.value = url
                    }
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    if (url != null) {
                        currentUrl.value = url
                        if (!addressFocused.value) addressText.value = url
                    }
                    val title = view?.title
                    if (!title.isNullOrBlank()) currentTitle.value = title
                    canGoBackState.value = view?.canGoBack() == true
                    canGoForwardState.value = view?.canGoForward() == true
                    syncActiveTab(currentUrl.value, currentTitle.value)
                }

                override fun doUpdateVisitedHistory(
                    view: WebView?,
                    url: String?,
                    isReload: Boolean,
                ) {
                    canGoBackState.value = view?.canGoBack() == true
                    canGoForwardState.value = view?.canGoForward() == true
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    progress.intValue = newProgress
                }

                override fun onReceivedTitle(view: WebView?, title: String?) {
                    if (!title.isNullOrBlank()) {
                        currentTitle.value = title
                        syncActiveTab(currentUrl.value, title)
                    }
                }
            }
            loadUrl(START_URL)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                webView.stopLoading()
                webView.destroy()
            }
        }
    }

    // Back closes an open sheet first.
    BackHandler(enabled = showTabs || showBookmarks || showMenu) {
        showTabs = false
        showBookmarks = false
        showMenu = false
    }
    // System back: WebView history first, then leave the screen.
    BackHandler {
        if (webView.canGoBack()) webView.goBack() else onBack()
    }

    fun loadInput() {
        val url = toUrl(addressText.value)
        addressText.value = url
        keyboard?.hide()
        webView.loadUrl(url)
    }

    fun switchTab(index: Int) {
        val tabs = tabsState.value
        if (index !in tabs.indices) return
        syncActiveTab(currentUrl.value, currentTitle.value)
        activeTab.intValue = index
        val tab = tabsState.value[index]
        currentUrl.value = tab.url
        currentTitle.value = tab.title
        addressText.value = tab.url
        showTabs = false
        webView.loadUrl(tab.url)
    }

    fun newTab() {
        syncActiveTab(currentUrl.value, currentTitle.value)
        val tabs = tabsState.value + BrowserTab(START_URL, "New Tab")
        tabsState.value = tabs
        activeTab.intValue = tabs.lastIndex
        currentUrl.value = START_URL
        currentTitle.value = "New Tab"
        addressText.value = START_URL
        showTabs = false
        webView.loadUrl(START_URL)
    }

    fun closeTab(index: Int) {
        val tabs = tabsState.value.toMutableList()
        if (index !in tabs.indices) return
        val wasActive = index == activeTab.intValue
        tabs.removeAt(index)
        if (tabs.isEmpty()) {
            tabs.add(BrowserTab(START_URL, "New Tab"))
            tabsState.value = tabs
            activeTab.intValue = 0
            currentUrl.value = START_URL
            currentTitle.value = "New Tab"
            addressText.value = START_URL
            webView.loadUrl(START_URL)
            return
        }
        tabsState.value = tabs
        if (wasActive) {
            val next = minOf(index, tabs.lastIndex)
            activeTab.intValue = next
            val tab = tabs[next]
            currentUrl.value = tab.url
            currentTitle.value = tab.title
            addressText.value = tab.url
            webView.loadUrl(tab.url)
        } else if (index < activeTab.intValue) {
            activeTab.intValue -= 1
        }
    }

    fun toggleBookmark() {
        val url = currentUrl.value
        val existing = bookmarks.firstOrNull { it.url == url }
        bookmarks = if (existing != null) {
            Toast.makeText(context, "Bookmark hat gaya", Toast.LENGTH_SHORT).show()
            bookmarks - existing
        } else {
            Toast.makeText(context, "Bookmark save ho gaya", Toast.LENGTH_SHORT).show()
            bookmarks + Bookmark(url, currentTitle.value.ifBlank { url })
        }
        saveBookmarks(context, bookmarks)
    }

    fun shareCurrent() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, currentTitle.value)
            putExtra(Intent.EXTRA_TEXT, currentUrl.value)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Share"))
        }
    }

    fun setDesktopSite(enabled: Boolean) {
        desktopSite.value = enabled
        webView.settings.userAgentString = if (enabled) DESKTOP_UA else null
        webView.reload()
    }

    val isBookmarked = bookmarks.any { it.url == currentUrl.value }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        // Thin progress bar.
        Box(modifier = Modifier.fillMaxWidth().height(3.dp)) {
            if (progress.intValue in 1..99) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.intValue / 100f)
                        .height(3.dp)
                        .background(IOS.Blue),
                )
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(factory = { webView }, modifier = Modifier.fillMaxSize())

            if (showTabs) {
                SheetOverlay(onDismiss = { showTabs = false }) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Tabs (${tabsState.value.size})",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = "New tab",
                            tint = IOS.Blue,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable { newTab() }
                                .padding(2.dp),
                        )
                    }
                    LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                        itemsIndexed(tabsState.value) { index, tab ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { switchTab(index) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        tab.title.ifBlank { tab.url },
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (index == activeTab.intValue) {
                                            FontWeight.Bold
                                        } else {
                                            FontWeight.Normal
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        tab.url,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = "Close tab",
                                    tint = IOS.Gray,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .clickable { closeTab(index) }
                                        .padding(2.dp),
                                )
                            }
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                            )
                        }
                    }
                }
            }

            if (showBookmarks) {
                SheetOverlay(onDismiss = { showBookmarks = false }) {
                    Text(
                        "Bookmarks",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(16.dp),
                    )
                    if (bookmarks.isEmpty()) {
                        Text(
                            "Abhi koi bookmark nahi hai. Neeche bookmark wale button se is page ko save karo.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                            itemsIndexed(bookmarks) { _, bookmark ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            showBookmarks = false
                                            addressText.value = bookmark.url
                                            webView.loadUrl(bookmark.url)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        Icons.Filled.Bookmark,
                                        contentDescription = null,
                                        tint = IOS.Blue,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            bookmark.title.ifBlank { bookmark.url },
                                            style = MaterialTheme.typography.bodyLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            bookmark.url,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Delete bookmark",
                                        tint = IOS.Red,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                bookmarks = bookmarks - bookmark
                                                saveBookmarks(context, bookmarks)
                                            }
                                            .padding(2.dp),
                                    )
                                }
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 16.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                )
                            }
                        }
                    }
                }
            }

            if (showMenu) {
                SheetOverlay(onDismiss = { showMenu = false }) {
                    Text(
                        "Options",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(16.dp),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (desktopSite.value) Icons.Filled.Computer else Icons.Filled.Smartphone,
                            contentDescription = null,
                            tint = IOS.Blue,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Desktop Website", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                if (desktopSite.value) "Computer wala page dikh raha hai"
                                else "Phone wala page dikh raha hai",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = desktopSite.value,
                            onCheckedChange = { setDesktopSite(it) },
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = IOS.Green,
                                checkedThumbColor = Color.White,
                                uncheckedTrackColor = IOS.Gray5,
                                uncheckedThumbColor = Color.White,
                                uncheckedBorderColor = Color.Transparent,
                            ),
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 16.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showMenu = false
                                showBookmarks = true
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Filled.Bookmark,
                            contentDescription = null,
                            tint = IOS.Blue,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Text("Bookmarks dekho", style = MaterialTheme.typography.bodyLarge)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showMenu = false
                                onBack()
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = null,
                            tint = IOS.Red,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "Browser band karo",
                            style = MaterialTheme.typography.bodyLarge,
                            color = IOS.Red,
                        )
                    }
                }
            }
        }

        // Safari bottom bar: address field + controls.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            BasicTextField(
                value = addressText.value,
                onValueChange = { addressText.value = it },
                singleLine = true,
                textStyle = TextStyle(
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                ),
                cursorBrush = SolidColor(IOS.Blue),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Go,
                ),
                keyboardActions = KeyboardActions(onGo = { loadInput() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { state ->
                        addressFocused.value = state.isFocused
                        if (!state.isFocused) addressText.value = currentUrl.value
                    },
                decorationBox = { inner ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (currentUrl.value.startsWith("https://")) {
                            Icon(
                                Icons.Filled.Lock,
                                contentDescription = "Secure",
                                tint = IOS.Gray,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            if (addressText.value.isEmpty()) {
                                Text(
                                    "Search or enter website name",
                                    fontSize = 16.sp,
                                    color = IOS.Gray,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            inner()
                        }
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Filled.Refresh,
                            contentDescription = "Reload",
                            tint = IOS.Gray,
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .clickable { webView.reload() }
                                .padding(1.dp),
                        )
                    }
                },
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BarButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    description = "Back",
                    enabled = true,
                    tint = if (canGoBackState.value) IOS.Blue else IOS.Gray3,
                ) {
                    if (webView.canGoBack()) webView.goBack() else onBack()
                }
                Spacer(Modifier.weight(1f))
                BarButton(
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    description = "Forward",
                    enabled = canGoForwardState.value,
                    tint = if (canGoForwardState.value) IOS.Blue else IOS.Gray3,
                ) {
                    if (webView.canGoForward()) webView.goForward()
                }
                Spacer(Modifier.weight(1f))
                BarButton(
                    icon = Icons.Filled.Share,
                    description = "Share",
                    enabled = true,
                    tint = IOS.Blue,
                ) { shareCurrent() }
                Spacer(Modifier.weight(1f))
                BarButton(
                    icon = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    description = "Bookmark",
                    enabled = true,
                    tint = IOS.Blue,
                ) { toggleBookmark() }
                Spacer(Modifier.weight(1f))
                // Tabs button with real count badge.
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable {
                            showMenu = false
                            showBookmarks = false
                            showTabs = true
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Layers,
                        contentDescription = "Tabs",
                        tint = IOS.Blue,
                        modifier = Modifier.size(26.dp),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .clip(CircleShape)
                            .background(IOS.Red)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            tabsState.value.size.toString(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                BarButton(
                    icon = Icons.Filled.MoreVert,
                    description = "More options",
                    enabled = true,
                    tint = IOS.Blue,
                ) {
                    showTabs = false
                    showBookmarks = false
                    showMenu = true
                }
            }
        }
    }
}

@Composable
private fun BarButton(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    tint: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(26.dp))
    }
}

/** Bottom sheet look without experimental APIs: scrim + rounded card. */
@Composable
private fun SheetOverlay(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.35f))
            .clickable { onDismiss() },
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {}
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 8.dp)
                    .width(40.dp)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(IOS.Gray3),
            )
            content()
        }
    }
}

private fun loadBookmarks(context: android.content.Context): List<Bookmark> {
    val arr = Prefs.getJsonArray(context, "bookmarks")
    val out = mutableListOf<Bookmark>()
    for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        val url = o.optString("url")
        if (url.isNotBlank()) out.add(Bookmark(url, o.optString("title", url)))
    }
    return out
}

private fun saveBookmarks(context: android.content.Context, bookmarks: List<Bookmark>) {
    val arr = JSONArray()
    for (b in bookmarks) {
        val o = JSONObject()
        o.put("url", b.url)
        o.put("title", b.title)
        arr.put(o)
    }
    Prefs.putJsonArray(context, "bookmarks", arr)
}
