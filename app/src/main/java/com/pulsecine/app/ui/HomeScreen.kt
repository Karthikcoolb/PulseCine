package com.pulsecine.app.ui

import android.graphics.Bitmap
import android.net.Uri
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
import com.pulsecine.app.data.VideoRepository
import com.pulsecine.app.data.formatDuration
import com.pulsecine.app.data.formatFileSize
import com.pulsecine.app.dsp.HapticSettings
import com.pulsecine.app.haptics.HapticCapability
import com.pulsecine.app.haptics.SidecarAhapTrack

private enum class PlayerTab(val label: String) {
    VIDEOS("Videos"),
    FOLDERS("Folders"),
    STREAM("Stream")
}

@Composable
fun HomeScreen(
    videos: List<VideoItem>,
    folders: List<VideoFolder>,
    hasMediaPermission: Boolean,
    isGridView: Boolean,
    recentPlayback: RecentPlayback?,
    recentStreams: List<String>,
    capability: HapticCapability,
    settings: HapticSettings,
    showPulseBar: Boolean,
    loadedAhap: SidecarAhapTrack?,
    ahapError: String?,
    onRequestPermission: () -> Unit,
    onToggleGridView: (Boolean) -> Unit,
    onPlayVideo: (Uri, String) -> Unit,
    onPickFile: () -> Unit,
    onOpenStreamUrl: (String) -> Unit,
    onRemoveStreamUrl: (String) -> Unit,
    onSettingsChange: (HapticSettings) -> Unit,
    onShowPulseBarChange: (Boolean) -> Unit,
    onPickAhap: () -> Unit,
    onClearAhap: () -> Unit,
    onDemoF1: () -> Unit,
    onDemoExplosion: () -> Unit,
    onDemoPitStop: () -> Unit,
    onDemoHeartbeat: () -> Unit
) {
    var activeTab by remember { mutableStateOf(PlayerTab.VIDEOS) }
    var selectedFolder by remember { mutableStateOf<String?>(null) }
    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showSettingsSheet by remember { mutableStateOf(false) }

    val filteredVideos = remember(videos, searchQuery, selectedFolder, activeTab) {
        val base = if (activeTab == PlayerTab.FOLDERS && selectedFolder != null) {
            videos.filter { it.folderName == selectedFolder }
        } else {
            videos
        }
        if (searchQuery.isBlank()) base
        else base.filter { it.title.contains(searchQuery, ignoreCase = true) }
    }

    Scaffold(
        containerColor = PulseColors.Background,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PulseColors.Surface)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (activeTab == PlayerTab.FOLDERS && selectedFolder != null) {
                        IconButton(onClick = { selectedFolder = null }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to folders",
                                tint = PulseColors.TextPrimary
                            )
                        }
                        Text(
                            text = selectedFolder ?: "Folders",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = PulseColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.app_logo),
                            contentDescription = "PulseCine",
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(9.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "PulseCine",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.4).sp,
                            color = PulseColors.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (activeTab != PlayerTab.STREAM) {
                        IconButton(onClick = {
                            searchExpanded = !searchExpanded
                            if (!searchExpanded) searchQuery = ""
                        }) {
                            Icon(
                                imageVector = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = "Search",
                                tint = PulseColors.TextPrimary
                            )
                        }
                        IconButton(onClick = { onToggleGridView(!isGridView) }) {
                            Icon(
                                imageVector = if (isGridView) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                                contentDescription = "Switch view",
                                tint = PulseColors.TextPrimary
                            )
                        }
                    }

                    // Settings gear (houses all haptics controls cleanly off the home screen)
                    Box {
                        IconButton(onClick = { showSettingsSheet = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Haptics Settings",
                                tint = PulseColors.TextPrimary
                            )
                        }
                        if (settings.enabled) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 11.dp, end = 11.dp)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(PulseColors.Primary)
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = searchExpanded && activeTab != PlayerTab.STREAM) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        placeholder = { Text("Search videos…", color = PulseColors.TextSecondary, fontSize = 14.sp) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = PulseColors.TextSecondary)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PulseColors.Primary,
                            unfocusedBorderColor = PulseColors.Outline,
                            focusedContainerColor = PulseColors.SurfaceElevated,
                            unfocusedContainerColor = PulseColors.SurfaceElevated
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = PulseColors.Surface,
                tonalElevation = 0.dp
            ) {
                NavigationBarItem(
                    selected = activeTab == PlayerTab.VIDEOS,
                    onClick = {
                        activeTab = PlayerTab.VIDEOS
                        selectedFolder = null
                    },
                    icon = { Icon(Icons.Rounded.VideoLibrary, contentDescription = "Videos") },
                    label = { Text("Videos", fontSize = 11.sp) },
                    colors = navItemColors()
                )
                NavigationBarItem(
                    selected = activeTab == PlayerTab.FOLDERS,
                    onClick = { activeTab = PlayerTab.FOLDERS },
                    icon = { Icon(Icons.Rounded.Folder, contentDescription = "Folders") },
                    label = { Text("Folders", fontSize = 11.sp) },
                    colors = navItemColors()
                )
                NavigationBarItem(
                    selected = activeTab == PlayerTab.STREAM,
                    onClick = {
                        activeTab = PlayerTab.STREAM
                        searchExpanded = false
                    },
                    icon = { Icon(Icons.Rounded.Wifi, contentDescription = "Stream") },
                    label = { Text("Stream", fontSize = 11.sp) },
                    colors = navItemColors()
                )
            }
        },
        floatingActionButton = {
            if (activeTab != PlayerTab.STREAM) {
                FloatingActionButton(
                    onClick = onPickFile,
                    containerColor = PulseColors.Primary,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp)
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
                PlayerTab.VIDEOS -> {
                    VideosFeed(
                        videos = filteredVideos,
                        hasMediaPermission = hasMediaPermission,
                        isGridView = isGridView,
                        recentPlayback = if (searchQuery.isBlank()) recentPlayback else null,
                        onRequestPermission = onRequestPermission,
                        onPickFile = onPickFile,
                        onPlayVideo = onPlayVideo
                    )
                }

                PlayerTab.FOLDERS -> {
                    if (selectedFolder != null) {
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
                }

                PlayerTab.STREAM -> {
                    StreamTab(
                        recentStreams = recentStreams,
                        onOpenUrl = onOpenStreamUrl,
                        onRemoveUrl = onRemoveStreamUrl
                    )
                }
            }
        }
    }

    if (showSettingsSheet) {
        HapticsSettingsSheet(
            capability = capability,
            settings = settings,
            showPulseBar = showPulseBar,
            loadedAhap = loadedAhap,
            ahapError = ahapError,
            includeDemosAndHardware = true,
            onSettingsChange = onSettingsChange,
            onShowPulseBarChange = onShowPulseBarChange,
            onPickAhap = onPickAhap,
            onClearAhap = onClearAhap,
            onDemoF1 = onDemoF1,
            onDemoExplosion = onDemoExplosion,
            onDemoPitStop = onDemoPitStop,
            onDemoHeartbeat = onDemoHeartbeat,
            onDismiss = { showSettingsSheet = false }
        )
    }
}

@Composable
private fun navItemColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = PulseColors.Primary,
    selectedTextColor = PulseColors.Primary,
    unselectedIconColor = PulseColors.TextSecondary,
    unselectedTextColor = PulseColors.TextSecondary,
    indicatorColor = PulseColors.Primary.copy(alpha = 0.14f)
)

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
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(PulseColors.SurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.VideoLibrary,
                    contentDescription = null,
                    tint = PulseColors.Primary,
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Browse Your Videos",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = PulseColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Grant media access to display your video library with thumbnails, or open any single file directly.",
                fontSize = 13.sp,
                color = PulseColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onRequestPermission,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PulseColors.Primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Allow Video Access", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onPickFile,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, PulseColors.Outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = PulseColors.TextPrimary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Open Single File", color = PulseColors.TextPrimary)
            }
        }
        return
    }

    if (videos.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = PulseColors.TextSecondary, modifier = Modifier.size(44.dp))
                Spacer(modifier = Modifier.height(10.dp))
                Text("No videos found", color = PulseColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Tap the folder button below to pick a video.", color = PulseColors.TextSecondary, fontSize = 13.sp)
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
                item(key = "continue_watching") {
                    ContinueWatchingCard(
                        recent = recentPlayback,
                        onClick = { onPlayVideo(Uri.parse(recentPlayback.uriString), recentPlayback.title) }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
            item(key = "count_header") {
                Text(
                    text = "${videos.size} video${if (videos.size == 1) "" else "s"}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PulseColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
                )
            }
            items(videos, key = { it.id }) { item ->
                VideoListRow(item = item, onClick = { onPlayVideo(item.uri, item.title) })
            }
        }
    }
}

@Composable
private fun ContinueWatchingCard(
    recent: RecentPlayback,
    onClick: () -> Unit
) {
    val progress = if (recent.durationMs > 0L) {
        (recent.positionMs.toFloat() / recent.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PulseColors.Surface,
        border = BorderStroke(1.dp, PulseColors.Outline),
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
                    .width(104.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(PulseColors.SurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                VideoThumbnail(
                    uri = Uri.parse(recent.uriString),
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.62f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "CONTINUE WATCHING",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = PulseColors.Primary
                )
                Text(
                    text = recent.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PulseColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (recent.durationMs > 0L) {
                    Text(
                        text = "${formatDuration(recent.positionMs)} / ${formatDuration(recent.durationMs)}",
                        fontSize = 11.sp,
                        color = PulseColors.TextSecondary
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        color = PulseColors.Primary,
                        trackColor = PulseColors.SurfaceElevated,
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
private fun VideoListRow(
    item: VideoItem,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(128.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(10.dp))
                .background(PulseColors.Surface)
        ) {
            VideoThumbnail(uri = item.uri, modifier = Modifier.fillMaxSize())
            if (item.durationMs > 0L) {
                DurationBadge(
                    text = formatDuration(item.durationMs),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(5.dp)
                )
            }
            if (item.resolutionLabel.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color.Black.copy(alpha = 0.68f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(5.dp)
                ) {
                    Text(
                        text = item.resolutionLabel,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = item.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = PulseColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val meta = listOfNotNull(
                item.folderName.takeIf { it.isNotBlank() },
                formatFileSize(item.sizeBytes).takeIf { it.isNotBlank() }
            ).joinToString(" · ")
            if (meta.isNotEmpty()) {
                Text(
                    text = meta,
                    fontSize = 11.sp,
                    color = PulseColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun VideoGridCard(
    item: VideoItem,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(12.dp))
                .background(PulseColors.Surface)
        ) {
            VideoThumbnail(uri = item.uri, modifier = Modifier.fillMaxSize())
            if (item.durationMs > 0L) {
                DurationBadge(
                    text = formatDuration(item.durationMs),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = item.title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = PulseColors.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = listOfNotNull(
                item.resolutionLabel.takeIf { it.isNotEmpty() },
                formatFileSize(item.sizeBytes).takeIf { it.isNotEmpty() }
            ).joinToString(" · "),
            fontSize = 11.sp,
            color = PulseColors.TextSecondary,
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
    if (!hasMediaPermission && folders.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Rounded.Folder, contentDescription = null, tint = PulseColors.Secondary, modifier = Modifier.size(48.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text("Grant access to browse folders", color = PulseColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onRequestPermission,
                colors = ButtonDefaults.buttonColors(containerColor = PulseColors.Primary),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Allow Video Access")
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onPickFile,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, PulseColors.Outline)
            ) {
                Text("Pick File Manually", color = PulseColors.TextPrimary)
            }
        }
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(folders, key = { it.name }) { folder ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PulseColors.Surface,
                border = BorderStroke(1.dp, PulseColors.Outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectFolder(folder) }
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(84.dp)
                            .aspectRatio(16f / 10f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(PulseColors.SurfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        if (folder.coverUri != null) {
                            VideoThumbnail(uri = folder.coverUri, modifier = Modifier.fillMaxSize())
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                                    )
                                )
                        )
                        Icon(
                            Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(6.dp)
                                .size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = folder.name,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PulseColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${folder.videos.size} video${if (folder.videos.size == 1) "" else "s"}",
                            fontSize = 12.sp,
                            color = PulseColors.TextSecondary
                        )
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
    var urlInput by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Network Stream",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = PulseColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Play any direct MP4, MKV, or HLS (.m3u8) video URL.",
                fontSize = 13.sp,
                color = PulseColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                singleLine = true,
                placeholder = { Text("https://example.com/video.mp4", color = PulseColors.TextSecondary) },
                leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null, tint = PulseColors.TextSecondary) },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PulseColors.Primary,
                    unfocusedBorderColor = PulseColors.Outline,
                    focusedContainerColor = PulseColors.Surface,
                    unfocusedContainerColor = PulseColors.Surface
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = {
                    val trimmed = urlInput.trim()
                    if (trimmed.isNotEmpty()) {
                        onOpenUrl(trimmed)
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PulseColors.Primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Play Stream", fontWeight = FontWeight.Bold)
            }
        }

        if (recentStreams.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = PulseColors.TextSecondary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "RECENT STREAMS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = PulseColors.TextSecondary
                    )
                }
            }
            items(recentStreams, key = { it }) { url ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PulseColors.Surface,
                    border = BorderStroke(1.dp, PulseColors.Outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenUrl(url) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Link, contentDescription = null, tint = PulseColors.Secondary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = url,
                            fontSize = 12.sp,
                            color = PulseColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onRemoveUrl(url) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", tint = PulseColors.TextSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoThumbnail(
    uri: Uri,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var bitmap by remember(uri) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(uri) {
        bitmap = VideoRepository.loadThumbnail(context, uri)
    }

    val bmp = bitmap
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(
                Brush.linearGradient(
                    listOf(Color(0xFF1D212A), Color(0xFF12151B))
                )
            ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = PulseColors.TextSecondary.copy(alpha = 0.45f),
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun DurationBadge(
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(5.dp),
        color = Color.Black.copy(alpha = 0.78f),
        modifier = modifier
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
        )
    }
}
