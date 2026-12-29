package com.pulsecine.app.ui

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulsecine.app.R
import com.pulsecine.app.data.RecentPlayback
import com.pulsecine.app.data.VideoFolder
import com.pulsecine.app.data.VideoItem
import com.pulsecine.app.data.VideoPreferences
import com.pulsecine.app.data.VideoRepository
import com.pulsecine.app.data.formatDuration
import com.pulsecine.app.data.formatFileSize
import com.pulsecine.app.dsp.HapticSettings
import com.pulsecine.app.haptics.HapticCapability
import com.pulsecine.app.haptics.SidecarAhapTrack

private enum class HomeTab(val label: String) {
    VIDEOS("Videos"),
    FOLDERS("Folders"),
    STREAM("Stream"),
    SETTINGS("Settings")
}

@Composable
fun HomeScreen(
    videos: List<VideoItem>,
    folders: List<VideoFolder>,
    hasMediaPermission: Boolean,
    isGridView: Boolean,
    recentPlayback: RecentPlayback?,
    recentStreams: List<String>,
    themeId: AppThemeId,
    capability: HapticCapability,
    settings: HapticSettings,
    videoPrefs: VideoPreferences,
    loadedAhap: SidecarAhapTrack?,
    ahapError: String?,
    onRequestPermission: () -> Unit,
    onToggleGridView: (Boolean) -> Unit,
    onPlayVideo: (Uri, String) -> Unit,
    onPickFile: () -> Unit,
    onOpenStreamUrl: (String) -> Unit,
    onRemoveStreamUrl: (String) -> Unit,
    onThemeChange: (AppThemeId) -> Unit,
    onSettingsChange: (HapticSettings) -> Unit,
    onVideoPrefsChange: (VideoPreferences) -> Unit,
    onPickAhap: () -> Unit,
    onClearAhap: () -> Unit,
    onDemoF1: () -> Unit,
    onDemoExplosion: () -> Unit,
    onDemoPitStop: () -> Unit,
    onDemoHeartbeat: () -> Unit
) {
    val p = RumblexThemeTokens.palette
    var activeTab by remember { mutableStateOf(HomeTab.VIDEOS) }
    var selectedFolder by remember { mutableStateOf<String?>(null) }
    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    // Proper system Back button handling inside Home
    BackHandler(enabled = searchExpanded || selectedFolder != null || activeTab != HomeTab.VIDEOS) {
        when {
            searchExpanded -> {
                searchExpanded = false
                searchQuery = ""
            }
            activeTab == HomeTab.FOLDERS && selectedFolder != null -> selectedFolder = null
            activeTab != HomeTab.VIDEOS -> activeTab = HomeTab.VIDEOS
        }
    }

    val filteredVideos = remember(videos, searchQuery, selectedFolder, activeTab) {
        val base = if (activeTab == HomeTab.FOLDERS && selectedFolder != null) {
            videos.filter { it.folderName == selectedFolder }
        } else {
            videos
        }
        if (searchQuery.isBlank()) base
        else base.filter { it.title.contains(searchQuery, ignoreCase = true) }
    }

    Scaffold(
        containerColor = p.background,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(p.surface)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (activeTab == HomeTab.FOLDERS && selectedFolder != null) {
                        IconButton(onClick = { selectedFolder = null }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = p.textPrimary)
                        }
                        Text(
                            text = selectedFolder ?: "Folders",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = p.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    } else if (activeTab == HomeTab.SETTINGS) {
                        Text(
                            text = "Settings",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = p.textPrimary,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 4.dp)
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.app_logo),
                            contentDescription = "Rumblex",
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Rumblex",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.4).sp,
                            color = p.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (activeTab == HomeTab.VIDEOS || activeTab == HomeTab.FOLDERS) {
                        IconButton(onClick = {
                            searchExpanded = !searchExpanded
                            if (!searchExpanded) searchQuery = ""
                        }) {
                            Icon(
                                imageVector = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = "Search",
                                tint = p.textPrimary
                            )
                        }
                        IconButton(onClick = { onToggleGridView(!isGridView) }) {
                            Icon(
                                imageVector = if (isGridView) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                                contentDescription = "Switch view",
                                tint = p.textPrimary
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = searchExpanded && (activeTab == HomeTab.VIDEOS || activeTab == HomeTab.FOLDERS)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        placeholder = { Text("Search videos", color = p.textSecondary, fontSize = 14.sp) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = p.textSecondary) },
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = p.primary,
                            unfocusedBorderColor = p.outline,
                            focusedContainerColor = p.surfaceElevated,
                            unfocusedContainerColor = p.surfaceElevated,
                            focusedTextColor = p.textPrimary,
                            unfocusedTextColor = p.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = p.surface, tonalElevation = 0.dp) {
                val itemColors = NavigationBarItemDefaults.colors(
                    selectedIconColor = p.primary,
                    selectedTextColor = p.primary,
                    unselectedIconColor = p.textSecondary,
                    unselectedTextColor = p.textSecondary,
                    indicatorColor = p.primary.copy(alpha = 0.14f)
                )
                NavigationBarItem(
                    selected = activeTab == HomeTab.VIDEOS,
                    onClick = { activeTab = HomeTab.VIDEOS; selectedFolder = null },
                    icon = { Icon(Icons.Rounded.VideoLibrary, contentDescription = "Videos") },
                    label = { Text("Videos", fontSize = 11.sp) },
                    colors = itemColors
                )
                NavigationBarItem(
                    selected = activeTab == HomeTab.FOLDERS,
                    onClick = { activeTab = HomeTab.FOLDERS },
                    icon = { Icon(Icons.Rounded.Folder, contentDescription = "Folders") },
                    label = { Text("Folders", fontSize = 11.sp) },
                    colors = itemColors
                )
                NavigationBarItem(
                    selected = activeTab == HomeTab.STREAM,
                    onClick = { activeTab = HomeTab.STREAM; searchExpanded = false },
                    icon = { Icon(Icons.Rounded.Wifi, contentDescription = "Stream") },
                    label = { Text("Stream", fontSize = 11.sp) },
                    colors = itemColors
                )
                NavigationBarItem(
                    selected = activeTab == HomeTab.SETTINGS,
                    onClick = { activeTab = HomeTab.SETTINGS; searchExpanded = false },
                    icon = { Icon(Icons.Rounded.Settings, contentDescription = "Settings") },
                    label = { Text("Settings", fontSize = 11.sp) },
                    colors = itemColors
                )
            }
        },
        floatingActionButton = {
            if (activeTab == HomeTab.VIDEOS || activeTab == HomeTab.FOLDERS) {
                FloatingActionButton(
                    onClick = onPickFile,
                    containerColor = p.primary,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = "Open file")
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (activeTab) {
                HomeTab.VIDEOS -> VideosFeed(
                    videos = filteredVideos,
                    hasMediaPermission = hasMediaPermission,
                    isGridView = isGridView,
                    recentPlayback = if (searchQuery.isBlank()) recentPlayback else null,
                    onRequestPermission = onRequestPermission,
                    onPickFile = onPickFile,
                    onPlayVideo = onPlayVideo
                )
                HomeTab.FOLDERS -> if (selectedFolder != null) {
                    VideosFeed(
                        videos = filteredVideos,
                        hasMediaPermission = hasMediaPermission,
                        isGridView = isGridView,
                        recentPlayback = null,
                        onRequestPermission = onRequestPermission,
                        onPickFile = onPickFile,
                        onPlayVideo = onPlayVideo
                    )
                } else {
                    FoldersView(
                        folders = folders.filter {
                            searchQuery.isBlank() || it.name.contains(searchQuery, ignoreCase = true)
                        },
                        hasMediaPermission = hasMediaPermission,
                        onRequestPermission = onRequestPermission,
                        onPickFile = onPickFile,
                        onSelectFolder = { selectedFolder = it.name }
                    )
                }
                HomeTab.STREAM -> StreamTab(
                    recentStreams = recentStreams,
                    onOpenUrl = onOpenStreamUrl,
                    onRemoveUrl = onRemoveStreamUrl
                )
                HomeTab.SETTINGS -> FullSettingsPage(
                    themeId = themeId,
                    capability = capability,
                    settings = settings,
                    videoPrefs = videoPrefs,
                    loadedAhap = loadedAhap,
                    ahapError = ahapError,
                    onThemeChange = onThemeChange,
                    onSettingsChange = onSettingsChange,
                    onVideoPrefsChange = onVideoPrefsChange,
                    onPickAhap = onPickAhap,
                    onClearAhap = onClearAhap,
                    onDemoF1 = onDemoF1,
                    onDemoExplosion = onDemoExplosion,
                    onDemoPitStop = onDemoPitStop,
                    onDemoHeartbeat = onDemoHeartbeat
                )
            }
        }
    }
}

@Composable
private fun VideosFeed(
    videos: List<VideoItem>,
    hasMediaPermission: Boolean,
    isGridView: Boolean,
    recentPlayback: RecentPlayback?,
    onRequestPermission: () -> Unit,
    onPickFile: () -> Unit,
    onPlayVideo: (Uri, String) -> Unit
) {
    val p = RumblexThemeTokens.palette
    if (!hasMediaPermission && videos.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (recentPlayback != null) {
                ContinueWatchingCard(
                    recent = recentPlayback,
                    onClick = { onPlayVideo(Uri.parse(recentPlayback.uriString), recentPlayback.title) }
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(p.surfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = p.primary, modifier = Modifier.size(30.dp))
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text("Video Library", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Allow media access to browse local videos, or open a single file.",
                fontSize = 13.sp,
                color = p.textSecondary
            )
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onRequestPermission,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = p.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Text("Allow Video Access", fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onPickFile,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, p.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Text("Open File", color = p.textPrimary)
            }
        }
        return
    }

    if (videos.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = p.textSecondary, modifier = Modifier.size(40.dp))
                Spacer(modifier = Modifier.height(8.dp))
                Text("No videos found", color = p.textPrimary, fontWeight = FontWeight.Medium)
            }
        }
        return
    }

    if (isGridView) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (recentPlayback != null) {
                Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    ContinueWatchingCard(
                        recent = recentPlayback,
                        onClick = { onPlayVideo(Uri.parse(recentPlayback.uriString), recentPlayback.title) }
                    )
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 92.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(videos, key = { it.id }) { item ->
                    VideoGridCard(item = item, onClick = { onPlayVideo(item.uri, item.title) })
                }
            }
        }
    } else {
        LazyColumn(
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (recentPlayback != null) {
                item(key = "continue") {
                    ContinueWatchingCard(
                        recent = recentPlayback,
                        onClick = { onPlayVideo(Uri.parse(recentPlayback.uriString), recentPlayback.title) }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
            item(key = "count") {
                Text(
                    text = "${videos.size} video${if (videos.size == 1) "" else "s"}",
                    fontSize = 12.sp,
                    color = p.textSecondary,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
            }
            items(videos, key = { it.id }) { item ->
                VideoListRow(item = item, onClick = { onPlayVideo(item.uri, item.title) })
            }
        }
    }
}

@Composable
private fun ContinueWatchingCard(recent: RecentPlayback, onClick: () -> Unit) {
    val p = RumblexThemeTokens.palette
    val progress = if (recent.durationMs > 0L) (recent.positionMs.toFloat() / recent.durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = p.surface,
        border = BorderStroke(1.dp, p.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(p.surfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                VideoThumbnail(uri = Uri.parse(recent.uriString), modifier = Modifier.fillMaxSize())
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("CONTINUE", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, color = p.primary)
                Text(recent.title, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = p.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (recent.durationMs > 0L) {
                    Text("${formatDuration(recent.positionMs)} / ${formatDuration(recent.durationMs)}", fontSize = 11.sp, color = p.textSecondary)
                    LinearProgressIndicator(
                        progress = { progress },
                        color = p.primary,
                        trackColor = p.surfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoListRow(item: VideoItem, onClick: () -> Unit) {
    val p = RumblexThemeTokens.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 3.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(126.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(9.dp))
                .background(p.surface)
        ) {
            VideoThumbnail(uri = item.uri, modifier = Modifier.fillMaxSize())
            if (item.durationMs > 0L) {
                DurationBadge(formatDuration(item.durationMs), Modifier.align(Alignment.BottomEnd).padding(5.dp))
            }
            if (item.resolutionLabel.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color.Black.copy(alpha = 0.68f),
                    modifier = Modifier.align(Alignment.TopStart).padding(5.dp)
                ) {
                    Text(item.resolutionLabel, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                }
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(item.title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = p.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val meta = listOfNotNull(
                item.folderName.takeIf { it.isNotBlank() },
                formatFileSize(item.sizeBytes).takeIf { it.isNotBlank() }
            ).joinToString(" · ")
            if (meta.isNotEmpty()) {
                Text(meta, fontSize = 11.sp, color = p.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun VideoGridCard(item: VideoItem, onClick: () -> Unit) {
    val p = RumblexThemeTokens.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(10.dp))
                .background(p.surface)
        ) {
            VideoThumbnail(uri = item.uri, modifier = Modifier.fillMaxSize())
            if (item.durationMs > 0L) {
                DurationBadge(formatDuration(item.durationMs), Modifier.align(Alignment.BottomEnd).padding(5.dp))
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(item.title, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = p.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(
            text = listOfNotNull(item.resolutionLabel.takeIf { it.isNotEmpty() }, formatFileSize(item.sizeBytes).takeIf { it.isNotEmpty() }).joinToString(" · "),
            fontSize = 11.sp,
            color = p.textSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun FoldersView(
    folders: List<VideoFolder>,
    hasMediaPermission: Boolean,
    onRequestPermission: () -> Unit,
    onPickFile: () -> Unit,
    onSelectFolder: (VideoFolder) -> Unit
) {
    val p = RumblexThemeTokens.palette
    if (!hasMediaPermission && folders.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Rounded.Folder, contentDescription = null, tint = p.secondary, modifier = Modifier.size(44.dp))
            Spacer(modifier = Modifier.height(10.dp))
            Text("Allow access to browse folders", color = p.textPrimary, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(12.dp))
            Button(onClick = onRequestPermission, colors = ButtonDefaults.buttonColors(containerColor = p.primary), shape = RoundedCornerShape(10.dp)) {
                Text("Allow Video Access")
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(onClick = onPickFile, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, p.outline)) {
                Text("Open File", color = p.textPrimary)
            }
        }
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(folders, key = { it.name }) { folder ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = p.surface,
                border = BorderStroke(1.dp, p.outline),
                modifier = Modifier.fillMaxWidth().clickable { onSelectFolder(folder) }
            ) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .width(80.dp)
                            .aspectRatio(16f / 10f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(p.surfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        if (folder.coverUri != null) {
                            VideoThumbnail(uri = folder.coverUri, modifier = Modifier.fillMaxSize())
                        }
                        Box(
                            modifier = Modifier.fillMaxSize().background(
                                Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.5f)))
                            )
                        )
                        Icon(Icons.Rounded.Folder, contentDescription = null, tint = Color.White, modifier = Modifier.align(Alignment.BottomStart).padding(5.dp).size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(folder.name, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = p.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${folder.videos.size} video${if (folder.videos.size == 1) "" else "s"}", fontSize = 12.sp, color = p.textSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamTab(
    recentStreams: List<String>,
    onOpenUrl: (String) -> Unit,
    onRemoveUrl: (String) -> Unit
) {
    val p = RumblexThemeTokens.palette
    var urlInput by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Network Stream", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
            Spacer(modifier = Modifier.height(4.dp))
            Text("Direct MP4, MKV, or HLS (.m3u8) URL.", fontSize = 13.sp, color = p.textSecondary)
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                singleLine = true,
                placeholder = { Text("https://example.com/video.mp4", color = p.textSecondary) },
                leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null, tint = p.textSecondary) },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = p.primary,
                    unfocusedBorderColor = p.outline,
                    focusedContainerColor = p.surface,
                    unfocusedContainerColor = p.surface,
                    focusedTextColor = p.textPrimary,
                    unfocusedTextColor = p.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = { val trimmed = urlInput.trim(); if (trimmed.isNotEmpty()) onOpenUrl(trimmed) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = p.primary),
                modifier = Modifier.fillMaxWidth().height(46.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Play", fontWeight = FontWeight.SemiBold)
            }
        }
        if (recentStreams.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = p.textSecondary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    SectionLabel("Recent")
                }
            }
            items(recentStreams, key = { it }) { url ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = p.surface,
                    border = BorderStroke(1.dp, p.outline),
                    modifier = Modifier.fillMaxWidth().clickable { onOpenUrl(url) }
                ) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Link, contentDescription = null, tint = p.secondary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(url, fontSize = 12.sp, color = p.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onRemoveUrl(url) }, modifier = Modifier.size(26.dp)) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", tint = p.textSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoThumbnail(uri: Uri, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val p = RumblexThemeTokens.palette
    var bitmap by remember(uri) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(uri) { bitmap = VideoRepository.loadThumbnail(context, uri) }
    val bmp = bitmap
    if (bmp != null) {
        Image(bitmap = bmp.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
    } else {
        Box(modifier = modifier.background(p.surfaceElevated), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = p.textSecondary.copy(alpha = 0.45f), modifier = Modifier.size(26.dp))
        }
    }
}

@Composable
private fun DurationBadge(text: String, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(4.dp), color = Color.Black.copy(alpha = 0.78f), modifier = modifier) {
        Text(text, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = Color.White, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
    }
}
