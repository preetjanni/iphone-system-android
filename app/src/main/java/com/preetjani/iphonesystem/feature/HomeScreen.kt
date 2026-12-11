package com.preetjani.iphonesystem.feature

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.provider.ContactsContract
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AirplanemodeActive
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Note
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.preetjani.iphonesystem.RustBridge
import com.preetjani.iphonesystem.Screen
import com.preetjani.iphonesystem.data.InstalledApp
import com.preetjani.iphonesystem.data.Prefs
import com.preetjani.iphonesystem.data.appIconBitmap
import com.preetjani.iphonesystem.data.categoryName
import com.preetjani.iphonesystem.data.launchApp
import com.preetjani.iphonesystem.data.loadLauncherApps
import com.preetjani.iphonesystem.data.openAppInfo
import com.preetjani.iphonesystem.data.openDefaultSmsApp
import com.preetjani.iphonesystem.data.requestUninstall
import com.preetjani.iphonesystem.ui.BatteryGlyph
import com.preetjani.iphonesystem.ui.GlassPanel
import com.preetjani.iphonesystem.ui.IOS
import com.preetjani.iphonesystem.ui.IOSAppIcon
import com.preetjani.iphonesystem.ui.IOSIconTile
import com.preetjani.iphonesystem.ui.SignalGlyph
import com.preetjani.iphonesystem.util.SystemActions
import com.preetjani.iphonesystem.util.rememberPermissionState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Wallpaper: user-picked photo if set, otherwise our drawn deep gradient. */
@Composable
fun WallpaperBackground(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val uri = Prefs.wallpaperUri(context)
    Box(modifier = modifier) {
        // Gradient always underneath, so a lost/invalid photo URI never
        // leaves a blank background.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF0B1E4B),
                            Color(0xFF2B1055),
                            Color(0xFF12082B),
                            Color.Black,
                        )
                    )
                )
        )
        if (uri.isNotBlank()) {
            AsyncImage(
                model = uri,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
    }
}

private data class InternalApp(
    val label: String,
    val screen: Screen,
    val glyph: ImageVector,
    val colors: List<Color>,
    val glyphColor: Color = Color.White,
)

private fun internalApps(): List<InternalApp> = listOf(
    InternalApp("Photos", Screen.PHOTOS, Icons.Filled.LocalFlorist, listOf(Color.White, IOS.Gray5), IOS.Pink),
    InternalApp("Camera", Screen.CAMERA, Icons.Filled.PhotoCamera, listOf(IOS.Gray3, IOS.Gray)),
    InternalApp("App Store", Screen.STORE, Icons.Filled.ShoppingBag, listOf(Color(0xFF19C3FB), IOS.Blue)),
    InternalApp("Settings", Screen.SETTINGS, Icons.Filled.Settings, listOf(IOS.Gray3, IOS.Gray)),
    InternalApp("Clock", Screen.CLOCK, Icons.Filled.AccessTime, listOf(Color(0xFF2C2C2E), Color.Black)),
    InternalApp("Calendar", Screen.CALENDAR, Icons.Filled.CalendarMonth, listOf(Color.White, IOS.Gray5), IOS.Red),
    InternalApp("Notes", Screen.NOTES, Icons.Filled.Note, listOf(IOS.Yellow, Color.White), Color(0xFF6B6B70)),
    InternalApp("Weather", Screen.WEATHER, Icons.Filled.WbSunny, listOf(Color(0xFF3A7BD5), Color(0xFF1C4E9E)), IOS.Yellow),
    InternalApp("Reminders", Screen.REMINDERS, Icons.Filled.Checklist, listOf(Color.White, IOS.Gray5), IOS.Orange),
    InternalApp("Voice Memos", Screen.MEMOS, Icons.Filled.GraphicEq, listOf(Color.White, IOS.Gray5), IOS.Red),
    InternalApp("Files", Screen.FILES, Icons.Filled.Folder, listOf(Color.White, IOS.Gray5), IOS.Blue),
    InternalApp("Calculator", Screen.CALCULATOR, Icons.Filled.Calculate, listOf(Color(0xFF2C2C2E), Color.Black), IOS.Orange),
)

private fun timeString(millis: Long): String =
    SimpleDateFormat("h:mm", Locale.ENGLISH).format(Date(millis))

private fun toast(context: Context, message: String) {
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(onNavigate: (Screen) -> Unit, onOpenControlCenter: () -> Unit) {
    val context = LocalContext.current

    var apps by remember { mutableStateOf<List<InstalledApp>?>(null) }
    var folders by remember { mutableStateOf(Prefs.folders(context)) }
    var wallpaperUri by remember { mutableStateOf(Prefs.wallpaperUri(context)) }
    var tick by remember { mutableStateOf(0) }
    var resumeTick by remember { mutableStateOf(0) }

    var spotlightOpen by remember { mutableStateOf(false) }
    var homeMenuOpen by remember { mutableStateOf(false) }
    var openFolderIndex by remember { mutableStateOf<Int?>(null) }
    var addToFolderApp by remember { mutableStateOf<InstalledApp?>(null) }
    var newFolderApp by remember { mutableStateOf<InstalledApp?>(null) }
    var newFolderName by remember { mutableStateOf("") }
    var renameFolderIndex by remember { mutableStateOf<Int?>(null) }
    var renameFolderName by remember { mutableStateOf("") }
    var deleteFolderIndex by remember { mutableStateOf<Int?>(null) }

    // Clock / battery / connectivity refresh.
    LaunchedEffect(Unit) {
        while (true) {
            delay(20_000)
            tick++
        }
    }
    // Returning from another app (e.g. after uninstall) refreshes everything.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(resumeTick) {
        folders = Prefs.folders(context)
        wallpaperUri = Prefs.wallpaperUri(context)
        val loaded = withContext(Dispatchers.IO) { loadLauncherApps(context) }
        apps = loaded
    }

    val refreshKey = tick * 1000 + resumeTick
    val nowMillis = remember(refreshKey) { System.currentTimeMillis() }
    val battery = remember(refreshKey) { SystemActions.batteryPercent(context) }
    val charging = remember(refreshKey) { SystemActions.isCharging(context) }
    val airplane = remember(refreshKey) { SystemActions.isAirplaneModeOn(context) }
    val wifiConnected = remember(refreshKey) { SystemActions.isWifiConnected(context) }
    val mobileConnected = remember(refreshKey) { SystemActions.isMobileDataConnected(context) }

    fun saveFolders(updated: List<Prefs.Folder>) {
        folders = updated
        Prefs.saveFolders(context, updated)
    }

    fun addAppToFolder(app: InstalledApp, folderIndex: Int) {
        val cleaned = folders.map { it.copy(packages = it.packages - app.packageName) }
        val updated = cleaned.mapIndexed { index, folder ->
            if (index == folderIndex) folder.copy(packages = folder.packages + app.packageName)
            else folder
        }
        saveFolders(updated)
        toast(context, "${app.label} folder me daal diya")
    }

    val wallpaperPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            Prefs.setWallpaperUri(context, uri.toString())
            wallpaperUri = uri.toString()
            toast(context, "Wallpaper lag gaya")
        }
    }

    val allApps = apps ?: emptyList()
    val appsByPackage = remember(allApps) { allApps.associateBy { it.packageName } }
    val folderedPackages = remember(folders) { folders.flatMap { it.packages }.toSet() }
    val gridApps = remember(allApps, folderedPackages) {
        allApps.filter { it.packageName !in folderedPackages }
    }
    val appPages = remember(gridApps) { gridApps.chunked(24) }
    // Page 1 (widgets + internal apps + folders) + app pages + App Library.
    val pageCount = 1 + appPages.size + 1
    val pagerState = rememberPagerState(pageCount = { pageCount })

    val longPressAction by rememberUpdatedState {
        if (!spotlightOpen && openFolderIndex == null) homeMenuOpen = true
    }
    val openControlCenter by rememberUpdatedState(onOpenControlCenter)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(onLongPress = { longPressAction() })
            }
    ) {
        // key() forces the wallpaper to re-read Prefs after a change.
        key(wallpaperUri) {
            WallpaperBackground(modifier = Modifier.fillMaxSize())
        }

        Column(modifier = Modifier.fillMaxSize()) {
            StatusBarRow(
                nowMillis = nowMillis,
                airplane = airplane,
                mobileConnected = mobileConnected,
                wifiConnected = wifiConnected,
                battery = battery,
                charging = charging,
                onTap = { openControlCenter() },
                onSwipeDown = { openControlCenter() },
            )

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) { page ->
                when {
                    page == 0 -> FirstPage(
                        nowMillis = nowMillis,
                        battery = battery,
                        charging = charging,
                        folders = folders,
                        appsByPackage = appsByPackage,
                        appsLoading = apps == null,
                        onNavigate = onNavigate,
                        onOpenFolder = { openFolderIndex = it },
                        onRenameFolder = { index ->
                            renameFolderName = folders.getOrNull(index)?.name ?: ""
                            renameFolderIndex = index
                        },
                        onDeleteFolder = { deleteFolderIndex = it },
                    )
                    page == pageCount - 1 -> AppLibraryPage(
                        apps = apps,
                        onAddToFolder = { addToFolderApp = it },
                    )
                    else -> {
                        val pageApps = appPages.getOrElse(page - 1) { emptyList() }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            IconGridRows(pageApps) { app, cellModifier ->
                                InstalledAppCell(
                                    app = app,
                                    modifier = cellModifier,
                                    onAddToFolder = { addToFolderApp = it },
                                )
                            }
                        }
                    }
                }
            }

            // Page dots.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                repeat(pageCount) { index ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(
                                if (index == pagerState.currentPage) Color.White
                                else Color.White.copy(alpha = 0.4f)
                            )
                    )
                }
            }

            // Spotlight search pill.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                GlassPanel(radius = 16.dp) {
                    Row(
                        modifier = Modifier
                            .clickable { spotlightOpen = true }
                            .padding(horizontal = 14.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = "Search",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("Search", color = Color.White, fontSize = 13.sp)
                    }
                }
            }

            Dock(
                onNavigate = onNavigate,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 12.dp),
            )
        }

        if (spotlightOpen) {
            SpotlightOverlay(
                apps = apps,
                onNavigate = onNavigate,
                onClose = { spotlightOpen = false },
            )
        }

        val folderIndex = openFolderIndex
        if (folderIndex != null && folderIndex in folders.indices) {
            FolderOverlay(
                folder = folders[folderIndex],
                appsByPackage = appsByPackage,
                onClose = { openFolderIndex = null },
                onAddToFolder = { addToFolderApp = it },
                onRemoveFromFolder = { app ->
                    val updated = folders.mapIndexed { index, folder ->
                        if (index == folderIndex) {
                            folder.copy(packages = folder.packages - app.packageName)
                        } else folder
                    }
                    saveFolders(updated)
                    toast(context, "${app.label} folder se hata diya")
                },
                onDeleteFolder = {
                    deleteFolderIndex = folderIndex
                },
            )
        }
    }

    // ---- Dialogs ----

    if (homeMenuOpen) {
        AlertDialog(
            onDismissRequest = { homeMenuOpen = false },
            title = { Text("Home Screen") },
            text = {
                Column {
                    TextButton(onClick = {
                        homeMenuOpen = false
                        wallpaperPicker.launch(
                            PickVisualMediaRequest(
                                ActivityResultContracts.PickVisualMedia.ImageOnly
                            )
                        )
                    }) { Text("Change wallpaper") }
                    if (wallpaperUri.isNotBlank()) {
                        TextButton(onClick = {
                            homeMenuOpen = false
                            Prefs.setWallpaperUri(context, "")
                            wallpaperUri = ""
                            toast(context, "Wallpaper hata diya")
                        }) { Text("Remove wallpaper") }
                    }
                    TextButton(onClick = {
                        homeMenuOpen = false
                        onNavigate(Screen.SETTINGS)
                    }) { Text("Home settings") }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { homeMenuOpen = false }) { Text("Cancel") }
            },
        )
    }

    val folderTargetApp = addToFolderApp
    if (folderTargetApp != null) {
        AlertDialog(
            onDismissRequest = { addToFolderApp = null },
            title = { Text("Add ${folderTargetApp.label} to folder") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (folders.isEmpty()) {
                        Text("Abhi koi folder nahi hai. Naya folder banao.")
                    }
                    folders.forEachIndexed { index, folder ->
                        TextButton(onClick = {
                            addToFolderApp = null
                            addAppToFolder(folderTargetApp, index)
                        }) {
                            Text("${folder.name} (${folder.packages.size})")
                        }
                    }
                    TextButton(onClick = {
                        addToFolderApp = null
                        newFolderName = ""
                        newFolderApp = folderTargetApp
                    }) { Text("New folder…") }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { addToFolderApp = null }) { Text("Cancel") }
            },
        )
    }

    val newFolderTargetApp = newFolderApp
    if (newFolderTargetApp != null) {
        AlertDialog(
            onDismissRequest = { newFolderApp = null },
            title = { Text("New folder") },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    label = { Text("Folder name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = newFolderName.isNotBlank(),
                    onClick = {
                        val cleaned = folders.map {
                            it.copy(packages = it.packages - newFolderTargetApp.packageName)
                        }
                        saveFolders(
                            cleaned + Prefs.Folder(
                                newFolderName.trim(),
                                listOf(newFolderTargetApp.packageName),
                            )
                        )
                        newFolderApp = null
                        toast(context, "Folder ban gaya")
                    },
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { newFolderApp = null }) { Text("Cancel") }
            },
        )
    }

    val renameIndex = renameFolderIndex
    if (renameIndex != null && renameIndex in folders.indices) {
        AlertDialog(
            onDismissRequest = { renameFolderIndex = null },
            title = { Text("Rename folder") },
            text = {
                OutlinedTextField(
                    value = renameFolderName,
                    onValueChange = { renameFolderName = it },
                    label = { Text("Folder name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = renameFolderName.isNotBlank(),
                    onClick = {
                        saveFolders(
                            folders.mapIndexed { index, folder ->
                                if (index == renameIndex) {
                                    folder.copy(name = renameFolderName.trim())
                                } else folder
                            }
                        )
                        renameFolderIndex = null
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameFolderIndex = null }) { Text("Cancel") }
            },
        )
    }

    val deleteIndex = deleteFolderIndex
    if (deleteIndex != null && deleteIndex in folders.indices) {
        AlertDialog(
            onDismissRequest = { deleteFolderIndex = null },
            title = { Text("Delete folder?") },
            text = {
                Text(
                    "\"${folders[deleteIndex].name}\" folder delete ho jayega. " +
                        "Andar ke apps home screen par wapas aa jayenge, delete nahi honge."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    saveFolders(folders.filterIndexed { index, _ -> index != deleteIndex })
                    if (openFolderIndex == deleteIndex) openFolderIndex = null
                    deleteFolderIndex = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteFolderIndex = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun StatusBarRow(
    nowMillis: Long,
    airplane: Boolean,
    mobileConnected: Boolean,
    wifiConnected: Boolean,
    battery: Int,
    charging: Boolean,
    onTap: () -> Unit,
    onSwipeDown: () -> Unit,
) {
    val swipeAction by rememberUpdatedState(onSwipeDown)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .pointerInput(Unit) {
                var totalDrag = 0f
                var fired = false
                detectVerticalDragGestures(
                    onDragStart = {
                        totalDrag = 0f
                        fired = false
                    },
                    onVerticalDrag = { change, dragAmount ->
                        totalDrag += dragAmount
                        if (!fired && totalDrag > 60f) {
                            fired = true
                            swipeAction()
                        }
                        change.consume()
                    },
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onTap() }
            .padding(horizontal = 26.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            timeString(nowMillis),
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.weight(1f))
        if (airplane) {
            Icon(
                Icons.Filled.AirplanemodeActive,
                contentDescription = "Airplane mode on",
                tint = Color.White,
                modifier = Modifier.size(16.dp),
            )
        } else {
            SignalGlyph(level = if (mobileConnected) 4 else 0)
        }
        if (wifiConnected) {
            Spacer(Modifier.width(6.dp))
            Icon(
                Icons.Filled.Wifi,
                contentDescription = "Wi-Fi connected",
                tint = Color.White,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.width(7.dp))
        if (battery >= 0) {
            Text("$battery%", color = Color.White, fontSize = 13.sp)
            Spacer(Modifier.width(4.dp))
            BatteryGlyph(percent = battery, charging = charging)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FirstPage(
    nowMillis: Long,
    battery: Int,
    charging: Boolean,
    folders: List<Prefs.Folder>,
    appsByPackage: Map<String, InstalledApp>,
    appsLoading: Boolean,
    onNavigate: (Screen) -> Unit,
    onOpenFolder: (Int) -> Unit,
    onRenameFolder: (Int) -> Unit,
    onDeleteFolder: (Int) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
    ) {
        WidgetsRow(nowMillis, battery, charging, onNavigate)
        Spacer(Modifier.height(20.dp))

        IconGridRows(internalApps()) { app, cellModifier ->
            Box(cellModifier, contentAlignment = Alignment.Center) {
                IOSAppIcon(
                    label = app.label,
                    modifier = Modifier.clickable { onNavigate(app.screen) },
                ) {
                    IOSIconTile(app.glyph, app.colors, glyphColor = app.glyphColor)
                }
            }
        }
        if (folders.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            IconGridRows(folders.indices.toList()) { index, cellModifier ->
                FolderTile(
                    folder = folders[index],
                    appsByPackage = appsByPackage,
                    modifier = cellModifier,
                    onOpen = { onOpenFolder(index) },
                    onRename = { onRenameFolder(index) },
                    onDelete = { onDeleteFolder(index) },
                )
            }
        }

        if (appsLoading) {
            Spacer(Modifier.height(28.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator(color = Color.White)
                Spacer(Modifier.height(10.dp))
                Text("Apps load ho rahe hain…", color = Color.White, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun WidgetsRow(
    nowMillis: Long,
    battery: Int,
    charging: Boolean,
    onNavigate: (Screen) -> Unit,
) {
    val context = LocalContext.current
    val date = Date(nowMillis)
    val weekday = SimpleDateFormat("EEE", Locale.ENGLISH).format(date)
    val dayOfMonth = SimpleDateFormat("d", Locale.ENGLISH).format(date)
    val month = SimpleDateFormat("MMM", Locale.ENGLISH).format(date)
    val fullDate = SimpleDateFormat("EEE, d MMM", Locale.ENGLISH).format(date)
    val freeGb = remember(nowMillis / 60_000) {
        runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            stat.availableBytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
        }.getOrDefault(-1.0)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Clock widget — real time and date.
        GlassPanel(
            modifier = Modifier
                .weight(1f)
                .height(96.dp)
                .clickable { onNavigate(Screen.CLOCK) },
            radius = 20.dp,
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    timeString(nowMillis),
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                Spacer(Modifier.height(2.dp))
                Text(fullDate, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
            }
        }
        // Calendar widget — real day and date.
        GlassPanel(
            modifier = Modifier
                .weight(1f)
                .height(96.dp)
                .clickable { onNavigate(Screen.CALENDAR) },
            radius = 20.dp,
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    weekday.uppercase(),
                    color = Color(0xFFFF6B61),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    dayOfMonth,
                    color = Color.White,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Light,
                )
                Text(month, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
            }
        }
        // Battery widget — real percentage; tap opens real battery settings.
        GlassPanel(
            modifier = Modifier
                .weight(1f)
                .height(96.dp)
                .clickable {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }.recoverCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                },
            radius = 20.dp,
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                BatteryGlyph(
                    percent = if (battery >= 0) battery else 0,
                    charging = charging,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (battery >= 0) "$battery%" else "—",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    if (charging) "Charging" else "Battery",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                )
            }
        }
        // Storage widget — real free space; tap opens real storage settings.
        GlassPanel(
            modifier = Modifier
                .weight(1f)
                .height(96.dp)
                .clickable {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }.recoverCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                },
            radius = 20.dp,
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    if (freeGb >= 0) String.format(Locale.US, "%.1f GB", freeGb) else "—",
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "Storage free",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                )
            }
        }
    }
}

/** Rows of 4 icon cells; last row is padded with spacers. */
@Composable
private fun <T> IconGridRows(
    items: List<T>,
    cell: @Composable (T, Modifier) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        items.chunked(4).forEach { rowItems ->
            Row(modifier = Modifier.fillMaxWidth()) {
                rowItems.forEach { item ->
                    cell(item, Modifier.weight(1f))
                }
                repeat(4 - rowItems.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun InstalledAppCell(
    app: InstalledApp,
    modifier: Modifier = Modifier,
    onAddToFolder: (InstalledApp) -> Unit,
    onRemoveFromFolder: ((InstalledApp) -> Unit)? = null,
) {
    val context = LocalContext.current
    var menuOpen by remember { mutableStateOf(false) }
    val bitmap = remember(app.packageName) { appIconBitmap(context, app.packageName) }

    Box(modifier, contentAlignment = Alignment.Center) {
        Box {
            IOSAppIcon(
                label = app.label,
                modifier = Modifier.combinedClickable(
                    onClick = {
                        if (!launchApp(context, app)) {
                            toast(context, "${app.label} nahi khula")
                        }
                    },
                    onLongClick = { menuOpen = true },
                ),
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = app.label,
                        modifier = Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(14.dp)),
                    )
                } else {
                    LetterTile(app.label)
                }
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("Open") },
                    onClick = {
                        menuOpen = false
                        if (!launchApp(context, app)) {
                            toast(context, "${app.label} nahi khula")
                        }
                    },
                )
                DropdownMenuItem(
                    text = { Text("App info") },
                    onClick = {
                        menuOpen = false
                        openAppInfo(context, app.packageName)
                    },
                )
                DropdownMenuItem(
                    text = { Text("Add to folder") },
                    onClick = {
                        menuOpen = false
                        onAddToFolder(app)
                    },
                )
                if (onRemoveFromFolder != null) {
                    DropdownMenuItem(
                        text = { Text("Remove from folder") },
                        onClick = {
                            menuOpen = false
                            onRemoveFromFolder(app)
                        },
                    )
                }
                DropdownMenuItem(
                    text = { Text("Uninstall") },
                    onClick = {
                        menuOpen = false
                        requestUninstall(context, app.packageName)
                    },
                )
            }
        }
    }
}

@Composable
private fun LetterTile(label: String) {
    Box(
        modifier = Modifier
            .size(60.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(IOS.Indigo, IOS.Purple))),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label.firstOrNull()?.uppercase() ?: "?",
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderTile(
    folder: Prefs.Folder,
    appsByPackage: Map<String, InstalledApp>,
    modifier: Modifier = Modifier,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    var menuOpen by remember { mutableStateOf(false) }
    val miniApps = folder.packages.mapNotNull { appsByPackage[it] }.take(4)

    Box(modifier, contentAlignment = Alignment.Center) {
        Box {
            IOSAppIcon(
                label = folder.name,
                modifier = Modifier.combinedClickable(
                    onClick = onOpen,
                    onLongClick = { menuOpen = true },
                ),
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.28f))
                        .padding(7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (miniApps.isEmpty()) {
                        Icon(
                            Icons.Filled.Folder,
                            contentDescription = folder.name,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp),
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            miniApps.chunked(2).forEach { rowApps ->
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    rowApps.forEach { miniApp ->
                                        val bitmap = remember(miniApp.packageName) {
                                            appIconBitmap(context, miniApp.packageName)
                                        }
                                        if (bitmap != null) {
                                            Image(
                                                bitmap = bitmap,
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(RoundedCornerShape(5.dp)),
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(RoundedCornerShape(5.dp))
                                                    .background(IOS.Indigo),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    miniApp.label.firstOrNull()
                                                        ?.uppercase() ?: "?",
                                                    color = Color.White,
                                                    fontSize = 10.sp,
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
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("Open folder") },
                    onClick = {
                        menuOpen = false
                        onOpen()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Rename folder") },
                    onClick = {
                        menuOpen = false
                        onRename()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Delete folder") },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    },
                )
            }
        }
    }
}

@Composable
private fun FolderOverlay(
    folder: Prefs.Folder,
    appsByPackage: Map<String, InstalledApp>,
    onClose: () -> Unit,
    onAddToFolder: (InstalledApp) -> Unit,
    onRemoveFromFolder: (InstalledApp) -> Unit,
    onDeleteFolder: () -> Unit,
) {
    val folderApps = folder.packages.mapNotNull { appsByPackage[it] }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onClose() }
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        GlassPanel(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { /* consume taps so the panel does not close */ },
            radius = 28.dp,
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        folder.name,
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "Close folder",
                        tint = Color.White,
                        modifier = Modifier
                            .size(26.dp)
                            .clickable { onClose() },
                    )
                }
                Spacer(Modifier.height(18.dp))
                if (folderApps.isEmpty()) {
                    Text(
                        "Ye folder khaali hai. Kisi app ko long-press karke " +
                            "\"Add to folder\" se yahan daalo.",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 14.sp,
                    )
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = onDeleteFolder) {
                        Text("Delete folder", color = Color(0xFFFF8A80))
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 440.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        IconGridRows(folderApps) { app, cellModifier ->
                            InstalledAppCell(
                                app = app,
                                modifier = cellModifier,
                                onAddToFolder = onAddToFolder,
                                onRemoveFromFolder = onRemoveFromFolder,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Dock(onNavigate: (Screen) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    GlassPanel(modifier = modifier, radius = 28.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
        ) {
            DockItem(
                label = "Phone",
                glyph = Icons.Filled.Call,
                colors = listOf(Color(0xFF65D95E), Color(0xFF1DB954)),
                modifier = Modifier.weight(1f),
            ) { onNavigate(Screen.PHONE) }
            DockItem(
                label = "Safari",
                glyph = Icons.Filled.Explore,
                colors = listOf(Color.White, IOS.Gray5),
                glyphColor = IOS.Blue,
                modifier = Modifier.weight(1f),
            ) { onNavigate(Screen.BROWSER) }
            DockItem(
                label = "Messages",
                glyph = Icons.Filled.ChatBubble,
                colors = listOf(Color(0xFF65D95E), Color(0xFF1DB954)),
                modifier = Modifier.weight(1f),
            ) {
                if (!openDefaultSmsApp(context)) {
                    toast(context, "Messages app nahi mila")
                }
            }
            DockItem(
                label = "Camera",
                glyph = Icons.Filled.PhotoCamera,
                colors = listOf(IOS.Gray3, IOS.Gray),
                modifier = Modifier.weight(1f),
            ) { onNavigate(Screen.CAMERA) }
        }
    }
}

@Composable
private fun DockItem(
    label: String,
    glyph: ImageVector,
    colors: List<Color>,
    modifier: Modifier = Modifier,
    glyphColor: Color = Color.White,
    onClick: () -> Unit,
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        IOSAppIcon(label = label, modifier = Modifier.clickable { onClick() }) {
            IOSIconTile(glyph, colors, glyphColor = glyphColor)
        }
    }
}

private data class ContactHit(val name: String, val number: String)

private fun queryContacts(context: Context, query: String): List<ContactHit> {
    val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
    val projection = arrayOf(
        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
        ContactsContract.CommonDataKinds.Phone.NUMBER,
    )
    val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?"
    val args = arrayOf("%$query%")
    val out = mutableListOf<ContactHit>()
    runCatching {
        context.contentResolver.query(uri, projection, selection, args, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
            )
            val numberIndex = cursor.getColumnIndex(
                ContactsContract.CommonDataKinds.Phone.NUMBER
            )
            while (cursor.moveToNext() && out.size < 20) {
                val name = if (nameIndex >= 0) cursor.getString(nameIndex) ?: "" else ""
                val number = if (numberIndex >= 0) cursor.getString(numberIndex) ?: "" else ""
                if (name.isNotBlank() && number.isNotBlank()) {
                    out.add(ContactHit(name, number))
                }
            }
        }
    }
    return out.distinctBy { it.name + it.number }
}

private class SpotlightEntry(
    val label: String,
    val subtitle: String,
    val glyph: ImageVector?,
    val colors: List<Color>,
    val glyphColor: Color,
    val packageName: String?,
    val action: () -> Unit,
)

@Composable
private fun SpotlightOverlay(
    apps: List<InstalledApp>?,
    onNavigate: (Screen) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var contacts by remember { mutableStateOf<List<ContactHit>>(emptyList()) }
    val (contactsGranted, requestContacts) =
        rememberPermissionState(Manifest.permission.READ_CONTACTS)
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }
    LaunchedEffect(query, contactsGranted) {
        contacts = if (contactsGranted && query.trim().length >= 2) {
            withContext(Dispatchers.IO) { queryContacts(context, query.trim()) }
        } else {
            emptyList()
        }
    }

    val entries = remember(apps) {
        val list = mutableListOf<SpotlightEntry>()
        list.add(
            SpotlightEntry(
                "Phone", "Phone", Icons.Filled.Call,
                listOf(Color(0xFF65D95E), Color(0xFF1DB954)), Color.White, null,
            ) { onNavigate(Screen.PHONE) }
        )
        list.add(
            SpotlightEntry(
                "Safari", "Browser", Icons.Filled.Explore,
                listOf(Color.White, IOS.Gray5), IOS.Blue, null,
            ) { onNavigate(Screen.BROWSER) }
        )
        list.add(
            SpotlightEntry(
                "Messages", "Messages app", Icons.Filled.ChatBubble,
                listOf(Color(0xFF65D95E), Color(0xFF1DB954)), Color.White, null,
            ) {
                if (!openDefaultSmsApp(context)) {
                    toast(context, "Messages app nahi mila")
                }
            }
        )
        internalApps().forEach { app ->
            list.add(
                SpotlightEntry(
                    app.label, app.label, app.glyph, app.colors, app.glyphColor, null,
                ) { onNavigate(app.screen) }
            )
        }
        (apps ?: emptyList()).forEach { app ->
            list.add(
                SpotlightEntry(
                    app.label, categoryName(app.category), null,
                    listOf(IOS.Indigo, IOS.Purple), Color.White, app.packageName,
                ) {
                    if (!launchApp(context, app)) {
                        toast(context, "${app.label} nahi khula")
                    }
                }
            )
        }
        list
    }

    val trimmed = query.trim()
    val results: List<SpotlightEntry> = if (trimmed.isEmpty()) {
        emptyList()
    } else {
        RustBridge.rank(trimmed, entries.map { it.label })
            .take(25)
            .mapNotNull { entries.getOrNull(it) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onClose() }
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester),
                    singleLine = true,
                    placeholder = { Text("Search") },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "Clear search",
                                modifier = Modifier.clickable { query = "" },
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White.copy(alpha = 0.92f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.92f),
                        focusedTextColor = Color.Black,
                        unfocusedTextColor = Color.Black,
                    ),
                )
                Spacer(Modifier.width(10.dp))
                TextButton(onClick = onClose) {
                    Text("Cancel", color = Color.White, fontSize = 16.sp)
                }
            }

            Spacer(Modifier.height(14.dp))

            if (trimmed.isEmpty()) {
                Text(
                    "App ya contact ka naam likho",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else if (results.isEmpty() && contacts.isEmpty()) {
                Text(
                    "\"$trimmed\" ke liye kuch nahi mila",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(results, key = { it.label + (it.packageName ?: "") }) { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                entry.action()
                                onClose()
                            }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (entry.packageName != null) {
                            val bitmap = remember(entry.packageName) {
                                appIconBitmap(context, entry.packageName)
                            }
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap,
                                    contentDescription = entry.label,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(11.dp)),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(
                                            Brush.verticalGradient(entry.colors)
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        entry.label.firstOrNull()?.uppercase() ?: "?",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        } else if (entry.glyph != null) {
                            IOSIconTile(
                                entry.glyph,
                                entry.colors,
                                size = 44.dp,
                                glyphColor = entry.glyphColor,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                entry.label,
                                color = Color.White,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                entry.subtitle,
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                if (contacts.isNotEmpty()) {
                    item(key = "contacts-header") {
                        Text(
                            "Contacts",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        )
                    }
                    items(contacts, key = { it.name + it.number }) { contact ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val dial = Intent(
                                        Intent.ACTION_DIAL,
                                        Uri.parse("tel:${contact.number}"),
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    runCatching { context.startActivity(dial) }
                                        .onFailure {
                                            toast(context, "Dialer nahi khula")
                                        }
                                    onClose()
                                }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IOSIconTile(
                                Icons.Filled.Person,
                                listOf(IOS.Gray2, IOS.Gray),
                                size = 44.dp,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    contact.name,
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    contact.number,
                                    color = Color.White.copy(alpha = 0.7f),
                                    fontSize = 13.sp,
                                )
                            }
                        }
                    }
                }

                if (!contactsGranted && trimmed.length >= 2) {
                    item(key = "contacts-permission") {
                        TextButton(onClick = requestContacts) {
                            Text(
                                "Contacts search ke liye permission do",
                                color = Color.White,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppLibraryPage(
    apps: List<InstalledApp>?,
    onAddToFolder: (InstalledApp) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val trimmed = query.trim()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 10.dp),
    ) {
        Text(
            "App Library",
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Search apps") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "Clear search",
                        modifier = Modifier.clickable { query = "" },
                    )
                }
            },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White.copy(alpha = 0.92f),
                unfocusedContainerColor = Color.White.copy(alpha = 0.92f),
                focusedTextColor = Color.Black,
                unfocusedTextColor = Color.Black,
            ),
        )
        Spacer(Modifier.height(14.dp))

        when {
            apps == null -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator(color = Color.White)
                    Spacer(Modifier.height(10.dp))
                    Text("Apps load ho rahe hain…", color = Color.White, fontSize = 14.sp)
                }
            }
            apps.isEmpty() -> {
                Text(
                    "Koi app nahi mila",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 15.sp,
                )
            }
            trimmed.isNotEmpty() -> {
                val ranked = RustBridge.rank(trimmed, apps.map { it.label })
                    .mapNotNull { apps.getOrNull(it) }
                if (ranked.isEmpty()) {
                    Text(
                        "\"$trimmed\" ke liye koi app nahi mila",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 15.sp,
                    )
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(ranked.chunked(4), key = { row ->
                            row.joinToString(",") { it.packageName }
                        }) { rowApps ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 18.dp),
                            ) {
                                rowApps.forEach { app ->
                                    InstalledAppCell(
                                        app = app,
                                        modifier = Modifier.weight(1f),
                                        onAddToFolder = onAddToFolder,
                                    )
                                }
                                repeat(4 - rowApps.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                val grouped = apps
                    .groupBy { categoryName(it.category) }
                    .entries
                    .sortedWith(compareBy({ it.key == "Other" }, { it.key }))
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    grouped.forEach { (category, categoryApps) ->
                        item(key = "header-$category") {
                            Text(
                                category,
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 14.dp, bottom = 10.dp),
                            )
                        }
                        items(
                            categoryApps.chunked(4),
                            key = { row ->
                                category + row.joinToString(",") { it.packageName }
                            },
                        ) { rowApps ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 18.dp),
                            ) {
                                rowApps.forEach { app ->
                                    InstalledAppCell(
                                        app = app,
                                        modifier = Modifier.weight(1f),
                                        onAddToFolder = onAddToFolder,
                                    )
                                }
                                repeat(4 - rowApps.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
