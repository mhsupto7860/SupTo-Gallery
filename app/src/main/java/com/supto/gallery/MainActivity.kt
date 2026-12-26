package com.supto.gallery

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ContentUris
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class MediaItem(val uri: Uri, val name: String, val album: String, val isVideo: Boolean, val dateAdded: Long = 0L)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setContent { SupToGalleryApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SupToGalleryApp() {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val preferences = remember { context.getSharedPreferences("supto_gallery", android.content.Context.MODE_PRIVATE) }
    var favourites by remember {
        mutableStateOf(preferences.getStringSet("favourites", emptySet())?.toSet() ?: emptySet())
    }
    var media by remember { mutableStateOf(emptyList<MediaItem>()) }
    var isLoading by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf("Photos") }
    var selected by remember { mutableStateOf<MediaItem?>(null) }
    var selectedAlbum by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }

    fun toggleFavourite(item: MediaItem) {
        val updated = favourites.toMutableSet()
        if (!updated.add(item.uri.toString())) updated.remove(item.uri.toString())
        favourites = updated
        preferences.edit().putStringSet("favourites", updated).apply()
    }

    fun hasMediaAccess(video: Boolean): Boolean {
        val mediaPermission = if (Build.VERSION.SDK_INT >= 33) {
            if (video) Manifest.permission.READ_MEDIA_VIDEO else Manifest.permission.READ_MEDIA_IMAGES
        } else Manifest.permission.READ_EXTERNAL_STORAGE
        val hasFullAccess = context.checkSelfPermission(mediaPermission) == PackageManager.PERMISSION_GRANTED
        val hasSelectedAccess = Build.VERSION.SDK_INT >= 34 &&
            context.checkSelfPermission(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == PackageManager.PERMISSION_GRANTED
        return hasFullAccess || hasSelectedAccess
    }

    suspend fun loadMedia(): List<MediaItem> = withContext(Dispatchers.IO) {
        val found = mutableListOf<MediaItem>()
        val collections = listOf(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI to false,
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI to true
        )
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.BUCKET_DISPLAY_NAME,
            MediaStore.MediaColumns.DATE_ADDED
        )
        collections.forEach { (collection, video) ->
            if (!hasMediaAccess(video)) return@forEach
            try {
                context.contentResolver.query(
                    collection, projection, null, null,
                    MediaStore.MediaColumns.DATE_ADDED + " DESC"
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                    val albumCol = cursor.getColumnIndex(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
                    val dateCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_ADDED)
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        found += MediaItem(
                            uri = ContentUris.withAppendedId(collection, id),
                            name = cursor.getString(nameCol) ?: "Media",
                            album = if (albumCol >= 0) cursor.getString(albumCol) ?: "Other" else "Other",
                            isVideo = video,
                            dateAdded = if (dateCol >= 0) cursor.getLong(dateCol) else 0L
                        )
                    }
                }
            } catch (_: SecurityException) {
                // Media permissions can change while a query is running.
            }
        }
        found.sortedByDescending { it.dateAdded }
    }

    fun permissions() = when {
        Build.VERSION.SDK_INT >= 34 -> arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
        )
        Build.VERSION.SDK_INT >= 33 -> arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO
        )
        else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    var hasPermission by remember {
        mutableStateOf(permissions().any { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED })
    }

    fun refreshMedia() {
        coroutineScope.launch {
            isLoading = true
            hasPermission = permissions().any {
                context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
            }
            try {
                if (hasPermission) media = loadMedia() else media = emptyList()
            } catch (_: SecurityException) {
                hasPermission = permissions().any {
                    context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
                }
                if (!hasPermission) media = emptyList()
                Toast.makeText(context, "Media access changed. Please refresh.", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                Toast.makeText(context, "Unable to load media. Please try again.", Toast.LENGTH_SHORT).show()
            } finally {
                isLoading = false
            }
        }
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        hasPermission = permissions().any {
            context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
        }
        if (hasPermission) refreshMedia() else media = emptyList()
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshMedia()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        refreshMedia()
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Share one filtered list between the grid and viewer so browsing stays in context.
    val filtered = remember(media, tab, favourites, selectedAlbum, query) {
        media.filter { item ->
            (when (tab) {
                "Photos" -> true
                "Favourites" -> item.uri.toString() in favourites
                else -> true
            }) &&
                (selectedAlbum == null || item.album == selectedAlbum) &&
                (query.isBlank() || item.name.contains(query, true) || item.album.contains(query, true))
        }
    }

    fun shareItem(item: MediaItem) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = if (item.isVideo) "video/*" else "image/*"
            putExtra(Intent.EXTRA_STREAM, item.uri)
            clipData = ClipData.newUri(context.contentResolver, item.name, item.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(Intent.createChooser(send, "Share media"))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No app is available to share this media.", Toast.LENGTH_SHORT).show()
        } catch (_: SecurityException) {
            Toast.makeText(context, "Unable to share this media.", Toast.LENGTH_SHORT).show()
        }
    }

    fun openVideo(item: MediaItem) {
        val view = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(item.uri, "video/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(view)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No video player is installed.", Toast.LENGTH_SHORT).show()
        } catch (_: SecurityException) {
            Toast.makeText(context, "Unable to open this video.", Toast.LENGTH_SHORT).show()
        }
    }

    fun editImage(item: MediaItem) {
        val edit = Intent(Intent.ACTION_EDIT).apply {
            setDataAndType(item.uri, "image/*")
            clipData = ClipData.newUri(context.contentResolver, item.name, item.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(Intent.createChooser(edit, "Edit image"))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No photo editor is installed.", Toast.LENGTH_SHORT).show()
        } catch (_: SecurityException) {
            Toast.makeText(context, "Unable to open this image in an editor.", Toast.LENGTH_SHORT).show()
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFF9FC3FF), background = Color(0xFF101114),
        surface = Color(0xFF191B20), onBackground = Color(0xFFF1F0F7),
        onSurface = Color(0xFFF1F0F7)
    )) {
        Scaffold(
            containerColor = Color(0xFF101114),
            topBar = {
                TopAppBar(
                    title = {
                        if (searching) TextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Search photos and videos") },
                            singleLine = true,
                            trailingIcon = {
                                if (query.isNotEmpty()) {
                                    IconButton(onClick = { query = "" }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Clear search")
                                    }
                                }
                            }
                        )
                        else Column {
                            Text(selectedAlbum ?: "SupTo Gallery", fontWeight = FontWeight.Bold)
                            Text("${media.size} photos & videos", style = MaterialTheme.typography.labelSmall, color = Color.LightGray)
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            tab = if (tab == "Favourites") "Photos" else "Favourites"
                            selectedAlbum = null
                            selected = null
                            searching = false
                            query = ""
                        }) {
                            Icon(
                                Icons.Default.Favorite,
                                "Show favourites",
                                tint = if (tab == "Favourites") Color(0xFFFF6B83) else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = { launcher.launch(permissions()) }) { Icon(Icons.Default.LockOpen, "Manage media access") }
                        if (selectedAlbum != null) { IconButton(onClick = { selectedAlbum = null }) { Icon(Icons.Default.Folder, "All albums") } }
                        IconButton(onClick = { refreshMedia() }, enabled = !isLoading) {
                            if (isLoading) {
                                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Collections, "Refresh gallery")
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF101114))
                )
            },
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF191B20)) {
                    listOf("Photos", "Albums", "Search").forEach { item ->
                        NavigationBarItem(
                            selected = tab == item,
                            onClick = {
                                tab = item
                                selectedAlbum = null
                                selected = null
                                if (item == "Search") searching = true
                                else { searching = false; query = "" }
                            },
                            icon = { Icon(when(item) {
                                "Photos" -> Icons.Default.Image
                                "Albums" -> Icons.Default.Folder
                                "Search" -> Icons.Default.Search
                                else -> Icons.Default.Favorite
                            }, item) },
                            label = { Text(item) }
                        )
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
                if (tab == "Albums" && selectedAlbum == null) {
                    val albums = filtered.groupBy { it.album }.toList()
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = padding.calculateBottomPadding() + 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        gridItems(albums, key = { it.first }) { (name, albumItems) ->
                            Column(Modifier.clickable { selectedAlbum = name }) {
                                Box(Modifier.fillMaxWidth().aspectRatio(1.12f).clip(MaterialTheme.shapes.large)) {
                                    AsyncImage(model = albumItems.first().uri, contentDescription = name, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.58f),
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                                    ) {
                                        Text("${albumItems.size}", color = Color.White, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                    }
                                }
                                Text(name, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 7.dp), maxLines = 1)
                                Text("${albumItems.size} items", color = Color.LightGray, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                } else if (isLoading && media.isEmpty()) {
                    Column(
                        Modifier.fillMaxSize().padding(padding),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            color = Color(0xFF202A3A),
                            shape = MaterialTheme.shapes.extraLarge,
                            modifier = Modifier.size(88.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Collections,
                                    contentDescription = null,
                                    tint = Color(0xFF9FC3FF),
                                    modifier = Modifier.size(48.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                        Text("SupTo Gallery", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text("Your memories, beautifully organized", color = Color.LightGray)
                        Spacer(Modifier.height(24.dp))
                        CircularProgressIndicator()
                    }
                } else if (filtered.isEmpty()) {
                    Column(
                        Modifier.fillMaxSize().padding(padding).padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            if (query.isNotBlank()) Icons.Default.Search else Icons.Default.Collections,
                            contentDescription = null,
                            tint = Color(0xFF9FC3FF),
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            when {
                                query.isNotBlank() -> "No matching items"
                                selectedAlbum != null -> "This album is empty"
                                else -> "No photos or videos found"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            when {
                                query.isNotBlank() -> "Try another name or clear your search."
                                selectedAlbum != null -> "Items in this album may have been moved or removed."
                                else -> "Add photos or videos to your device, then refresh."
                            },
                            color = Color.LightGray
                        )
                        Spacer(Modifier.height(16.dp))
                        if (query.isNotBlank()) {
                            OutlinedButton(onClick = { query = "" }) { Text("Clear search") }
                        } else {
                            Button(onClick = { refreshMedia() }, enabled = !isLoading) { Text("Refresh gallery") }
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(116.dp),
                        contentPadding = PaddingValues(start = 2.dp, end = 2.dp, top = 4.dp, bottom = padding.calculateBottomPadding() + 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        gridItems(filtered, key = { it.uri.toString() }) { item ->
                            Box(Modifier.aspectRatio(1f).clickable {
                                if (item.isVideo) openVideo(item) else selected = item
                            }) {
                                AsyncImage(item.uri, item.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                if (item.isVideo) Icon(Icons.Default.Movie, null, tint = Color.White, modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp))
                                if (item.uri.toString() in favourites) Icon(Icons.Default.Favorite, null, tint = Color(0xFFFF6B83), modifier = Modifier.align(Alignment.TopEnd).padding(5.dp).size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        selected?.let { item ->
            val photoItems = filtered.filter { !it.isVideo }
            val startIndex = photoItems.indexOfFirst { it.uri == item.uri }.coerceAtLeast(0)
            val pagerState = rememberPagerState(initialPage = startIndex, pageCount = { photoItems.size })
            Dialog(
                onDismissRequest = { selected = null },
                properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
            ) {
                Surface(color = Color.Black, modifier = Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize()) {
                        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                            val photo = photoItems[page]
                            var scale by remember(photo.uri) { mutableFloatStateOf(1f) }
                            var offsetX by remember(photo.uri) { mutableFloatStateOf(0f) }
                            var offsetY by remember(photo.uri) { mutableFloatStateOf(0f) }
                            val transformState = rememberTransformableState { zoom, pan, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 5f)
                                if (nextScale <= 1.001f) {
                                    scale = 1f
                                    offsetX = 0f
                                    offsetY = 0f
                                } else {
                                    scale = nextScale
                                    offsetX += pan.x
                                    offsetY += pan.y
                                }
                            }
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                AsyncImage(
                                    model = photo.uri,
                                    contentDescription = photo.name,
                                    modifier = Modifier.fillMaxSize().graphicsLayer {
                                        scaleX = scale; scaleY = scale
                                        translationX = offsetX; translationY = offsetY
                                    }.transformable(transformState),
                                    contentScale = ContentScale.Fit
                                )
                            }
                        }
                        Row(
                            Modifier.fillMaxWidth().align(Alignment.TopCenter).padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { selected = null }) { Icon(Icons.Default.Collections, "Close viewer", tint = Color.White) }
                            Text("${pagerState.currentPage + 1} / ${photoItems.size}", color = Color.White)
                            val current = photoItems.getOrNull(pagerState.currentPage) ?: item
                            Row {
                                IconButton(onClick = { toggleFavourite(current) }) {
                                    Icon(if (current.uri.toString() in favourites) Icons.Default.Favorite else Icons.Default.FavoriteBorder, "Favourite", tint = if (current.uri.toString() in favourites) Color(0xFFFF6B83) else Color.White)
                                }
                                IconButton(onClick = { shareItem(current) }) { Icon(Icons.Default.Share, "Share", tint = Color.White) }
                                IconButton(onClick = { editImage(current) }) { Icon(Icons.Default.Edit, "Edit", tint = Color.White) }
                            }
                        }
                        Text(
                            photoItems.getOrNull(pagerState.currentPage)?.name ?: item.name,
                            color = Color.White,
                            modifier = Modifier.align(Alignment.BottomCenter).padding(20.dp)
                        )
                    }
                }
            }
        }
    }
}
