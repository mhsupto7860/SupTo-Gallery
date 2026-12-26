package com.supto.gallery

import android.Manifest
import android.content.ContentUris
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

data class MediaItem(val uri: Uri, val name: String, val album: String, val isVideo: Boolean)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SupToGalleryApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupToGalleryApp() {
    val context = LocalContext.current
    var media by remember { mutableStateOf(emptyList<MediaItem>()) }
    var tab by remember { mutableStateOf("Photos") }
    var selected by remember { mutableStateOf<MediaItem?>(null) }
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }

    fun loadMedia() {
        val found = mutableListOf<MediaItem>()
        val collections = listOf(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI to false,
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI to true
        )
        collections.forEach { (collection, video) ->
            val requiredPermission = if (Build.VERSION.SDK_INT >= 33) {
                if (video) Manifest.permission.READ_MEDIA_VIDEO else Manifest.permission.READ_MEDIA_IMAGES
            } else Manifest.permission.READ_EXTERNAL_STORAGE
            if (context.checkSelfPermission(requiredPermission) != PackageManager.PERMISSION_GRANTED) return@forEach
            val projection = arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
            context.contentResolver.query(collection, projection, null, null, MediaStore.MediaColumns.DATE_ADDED + " DESC")?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val albumCol = cursor.getColumnIndex(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    found += MediaItem(ContentUris.withAppendedId(collection, id), cursor.getString(nameCol) ?: "Media", if (albumCol >= 0) cursor.getString(albumCol) ?: "Other" else "Other", video)
                }
            }
        }
        media = found.sortedByDescending { it.uri.lastPathSegment?.toLongOrNull() ?: 0L }
    }

    fun permissions() = if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO) else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    var hasPermission by remember { mutableStateOf(permissions().all { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        hasPermission = result.values.any { it }
        if (hasPermission) loadMedia()
    }
    LaunchedEffect(hasPermission) { if (hasPermission) loadMedia() }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFF9FC3FF), background = Color(0xFF101114),
        surface = Color(0xFF191B20), onBackground = Color(0xFFF1F0F7),
        onSurface = Color(0xFFF1F0F7)
    )) {
        Scaffold(
            containerColor = Color(0xFF101114),
            topBar = {
                TopAppBar(
                    title = { if (searching) TextField(query, { query = it }, placeholder = { Text("Search photos") }, singleLine = true) else Column {
                        Text("SupTo Gallery", fontWeight = FontWeight.Bold)
                        Text("${media.size} items", style = MaterialTheme.typography.labelSmall, color = Color.LightGray)
                    } },
                    actions = { IconButton(onClick = { searching = !searching; query = "" }) { Icon(Icons.Default.Search, "Search") } },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF101114))
                )
            },
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF191B20)) {
                    listOf("Photos", "Albums", "Videos").forEach { item ->
                        NavigationBarItem(selected = tab == item, onClick = { tab = item }, icon = {
                            Icon(when(item) { "Photos" -> Icons.Default.Image; "Albums" -> Icons.Default.Folder; else -> Icons.Default.Movie }, item)
                        }, label = { Text(item) })
                    }
                }
            }
        ) { padding ->
            if (!hasPermission) {
                Column(Modifier.fillMaxSize().padding(padding), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Icon(Icons.Default.Collections, null, tint = Color(0xFF9FC3FF), modifier = Modifier.size(64.dp))
                    Text("Your memories, beautifully organized", style = MaterialTheme.typography.titleMedium)
                    Text("Allow access to photos and videos to get started.", color = Color.LightGray)
                    Button(onClick = { launcher.launch(permissions()) }) { Text("Grant access") }
                }
            } else {
                val filtered = media.filter { item ->
                    (when(tab) { "Videos" -> item.isVideo; "Photos" -> !item.isVideo; else -> true }) &&
                    (query.isBlank() || item.name.contains(query, true) || item.album.contains(query, true))
                }
                if (tab == "Albums") {
                    val albums = filtered.groupBy { it.album }.toList()
                    androidx.compose.foundation.lazy.LazyColumn(contentPadding = padding) {
                        items(albums.size) { index ->
                            val (name, items) = albums[index]
                            ListItem(
                                headlineContent = { Text(name) },
                                supportingContent = { Text("${items.size} items") },
                                leadingContent = { AsyncImage(items.first().uri, null, Modifier.size(64.dp), contentScale = ContentScale.Crop) },
                                modifier = Modifier.clickable { tab = if (items.first().isVideo) "Videos" else "Photos" }
                            )
                        }
                    }
                } else if (filtered.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                        Text(if (media.isEmpty()) "No photos or videos found" else "No matching items", color = Color.LightGray)
                    }
                } else {
                    LazyVerticalGrid(columns = GridCells.Adaptive(112.dp), contentPadding = PaddingValues(start = 2.dp, end = 2.dp, top = 4.dp, bottom = padding.calculateBottomPadding() + 4.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        items(filtered, key = { it.uri.toString() }) { item ->
                            Box(Modifier.aspectRatio(1f).clickable { selected = item }) {
                                AsyncImage(item.uri, item.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                if (item.isVideo) Icon(Icons.Default.Movie, null, tint = Color.White, modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp))
                            }
                        }
                    }
                }
            }
        }
        selected?.let { item ->
            androidx.compose.ui.window.Dialog(onDismissRequest = { selected = null }) {
                Surface(color = Color(0xFF191B20), shape = MaterialTheme.shapes.large) {
                    Column(Modifier.fillMaxWidth().padding(8.dp)) {
                        AsyncImage(item.uri, item.name, Modifier.fillMaxWidth().heightIn(max = 560.dp), contentScale = ContentScale.Fit)
                        Text(item.name, Modifier.padding(12.dp), color = Color.White)
                        TextButton(onClick = { selected = null }, modifier = Modifier.align(Alignment.End)) { Text("Close") }
                    }
                }
            }
        }
    }
}
