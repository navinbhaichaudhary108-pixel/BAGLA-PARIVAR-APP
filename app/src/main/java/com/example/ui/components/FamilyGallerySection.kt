package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.AppLanguage
import com.example.data.FamilyEvent
import com.example.data.GalleryItem
import com.example.domain.DigitalInvitationGenerator
import com.example.domain.GalleryMetadataCodec
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.RoyalMaroon
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Enhanced "પરિવાર ગેલેરી" section:
 * - Organizes photos by Event Album with filter chips & album headers
 * - Shows uploader name, ❤️ synced like counter, and tap-for-fullscreen view/download/share.
 */
@Composable
fun FamilyGallerySection(
    language: AppLanguage,
    galleryItems: List<GalleryItem>,
    currentUserKey: String,
    onToggleLike: (GalleryItem) -> Unit,
    onRequestDelete: (GalleryItem) -> Unit,
    onPickPhoto: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    var selectedAlbum by remember { mutableStateOf<String?>(null) }
    var fullScreenPhoto by remember { mutableStateOf<GalleryItem?>(null) }

    val albums = remember(galleryItems) {
        galleryItems
            .groupBy { it.albumName.ifBlank { if (isGu) "પરિવાર આલ્બમ" else "Family Album" } }
            .entries
            .sortedByDescending { it.value.size }
    }

    val filteredGroups = remember(albums, selectedAlbum) {
        if (selectedAlbum == null) albums else albums.filter { it.key == selectedAlbum }
    }

    // Keep fullScreenPhoto synced when likes change live
    val activeFullScreen = fullScreenPhoto?.let { current ->
        galleryItems.firstOrNull { it.id == current.id } ?: current
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (galleryItems.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = RoyalMaroon.copy(alpha = 0.1f),
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Filled.Collections,
                                    contentDescription = null,
                                    tint = RoyalMaroon,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                        Text(
                            text = if (isGu) "પરિવારની યાદગાર તસવીરો ઉમેરો" else "Add Memorable Family Photos",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isGu) "દરેક પ્રસંગ પ્રમાણે આલ્બમ બનાવો, પરિવાર સાથે યાદો સાચવો અને લાઇક કરો."
                            else "Organize photos by event album, preserve memories, and share with family.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onPickPhoto,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoyalMaroon,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.testTag("empty_gallery_add_photo_btn")
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isGu) "ફોટો ઉમેરો" else "Add Photo", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            // Event Album Filter Chips
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        FilterChip(
                            selected = selectedAlbum == null,
                            onClick = { selectedAlbum = null },
                            label = { Text(if (isGu) "બધા આલ્બમ (${galleryItems.size})" else "All Albums (${galleryItems.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalMaroon,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("gallery_album_all")
                        )
                    }
                    items(albums, key = { it.key }) { (albumName, list) ->
                        FilterChip(
                            selected = selectedAlbum == albumName,
                            onClick = { selectedAlbum = if (selectedAlbum == albumName) null else albumName },
                            label = { Text("📁 $albumName (${list.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalMaroon,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }

            filteredGroups.forEach { (albumName, photos) ->
                item(key = "album_hdr_$albumName") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Filled.Collections,
                                contentDescription = null,
                                tint = RoyalMaroon,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = albumName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = RoyalMaroon
                            )
                        }
                        Text(
                            text = if (isGu) "${photos.size} ફોટા" else "${photos.size} photos",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(photos, key = { it.id }) { photo ->
                    val meta = remember(photo.notes) { GalleryMetadataCodec.parse(photo.notes) }
                    val isLiked = remember(meta, currentUserKey) {
                        currentUserKey.take(10) in meta.likedByKeys
                    }
                    GalleryPhotoCard(
                        photo = photo,
                        uploaderName = meta.uploaderName,
                        captionNotes = meta.captionNotes,
                        likeCount = meta.likeCount,
                        isLiked = isLiked,
                        language = language,
                        onOpenFullScreen = { fullScreenPhoto = photo },
                        onToggleLike = { onToggleLike(photo) },
                        onDelete = { onRequestDelete(photo) }
                    )
                }
            }
        }
    }

    if (activeFullScreen != null) {
        val meta = GalleryMetadataCodec.parse(activeFullScreen.notes)
        val isLiked = currentUserKey.take(10) in meta.likedByKeys
        FullScreenGalleryViewerDialog(
            photo = activeFullScreen,
            uploaderName = meta.uploaderName,
            captionNotes = meta.captionNotes,
            likeCount = meta.likeCount,
            isLiked = isLiked,
            language = language,
            onToggleLike = { onToggleLike(activeFullScreen) },
            onDismiss = { fullScreenPhoto = null }
        )
    }
}

@Composable
private fun GalleryPhotoCard(
    photo: GalleryItem,
    uploaderName: String,
    captionNotes: String,
    likeCount: Int,
    isLiked: Boolean,
    language: AppLanguage,
    onOpenFullScreen: () -> Unit,
    onToggleLike: () -> Unit,
    onDelete: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenFullScreen)
            .testTag("gallery_card_${photo.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(205.dp)
            ) {
                AsyncImage(
                    model = photo.photoUri,
                    contentDescription = photo.title,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)),
                    contentScale = ContentScale.Crop
                )
                // Album tag badge over top-left
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Black.copy(alpha = 0.62f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = photo.albumName.ifBlank { if (isGu) "પરિવાર" else "Family" },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                // Subtle bottom gradient hint
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f))
                            )
                        )
                )
                Text(
                    text = if (isGu) "પૂર્ણ સ્ક્રીનમાં જુઓ" else "Tap for full screen",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = photo.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Icon(
                                Icons.Filled.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = buildString {
                                    append(uploaderName.ifBlank { if (isGu) "પરિવાર સભ્ય" else "Family Member" })
                                    if (photo.capturedDate.isNotBlank()) append(" • ${photo.capturedDate}")
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // ❤️ Like Button & Counter
                        Surface(
                            onClick = onToggleLike,
                            shape = RoundedCornerShape(20.dp),
                            color = if (isLiked) Color(0xFFFEE2E2) else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.testTag("gallery_like_${photo.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = "Like Photo",
                                    tint = if (isLiked) Color(0xFFDC2626) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "$likeCount",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isLiked) Color(0xFFDC2626) else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        IconButton(onClick = onDelete) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Delete Photo",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                if (captionNotes.isNotBlank()) {
                    Text(
                        text = captionNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Full-screen lightbox viewer for family gallery photos with Like, Download (MediaStore), and Share buttons.
 */
@Composable
fun FullScreenGalleryViewerDialog(
    photo: GalleryItem,
    uploaderName: String,
    captionNotes: String,
    likeCount: Int,
    isLiked: Boolean,
    language: AppLanguage,
    onToggleLike: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0E0A0B))
        ) {
            // Centered full-resolution image
            AsyncImage(
                model = photo.photoUri,
                contentDescription = photo.title,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 76.dp),
                contentScale = ContentScale.Fit
            )

            // Top bar: Title + Close
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = photo.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "📁 ${photo.albumName} • ${uploaderName.ifBlank { if (isGu) "પરિવાર સભ્ય" else "Family" }}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                }
            }

            // Bottom action bar: Like, Download, WhatsApp, Share
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(Color.Black.copy(alpha = 0.78f))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (captionNotes.isNotBlank()) {
                    Text(
                        text = captionNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onToggleLike,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isLiked) Color(0xFFDC2626) else Color(0xFF33292C),
                            contentColor = Color.White
                        ),
                        modifier = Modifier.testTag("fullscreen_like_btn")
                    ) {
                        Icon(
                            if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Like",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("$likeCount", color = Color.White, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            DigitalInvitationGenerator.savePhotoUriToGallery(
                                context = context,
                                uriString = photo.photoUri,
                                title = photo.title
                            ).onSuccess {
                                Toast.makeText(
                                    context,
                                    if (isGu) "ફોટો ગેલેરીમાં ડાઉનલોડ થયો!" else "Photo downloaded to Gallery!",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }.onFailure {
                                Toast.makeText(
                                    context,
                                    if (isGu) "ફોટો સેવ થઈ શક્યો નથી." else "Unable to save this photo.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalMaroon,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fullscreen_download_btn")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isGu) "ડાઉનલોડ" else "Save", color = Color.White, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            DigitalInvitationGenerator.sharePhotoUri(
                                context = context,
                                uriString = photo.photoUri,
                                caption = "${photo.title} • ${photo.albumName} (BAGLA PARIVAR)",
                                preferWhatsApp = true
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1B8A4B),
                            contentColor = Color.White
                        ),
                        modifier = Modifier.testTag("fullscreen_whatsapp_btn")
                    ) {
                        Icon(Icons.Filled.Chat, contentDescription = "WhatsApp Share", modifier = Modifier.size(18.dp))
                    }

                    IconButton(
                        onClick = {
                            DigitalInvitationGenerator.sharePhotoUri(
                                context = context,
                                uriString = photo.photoUri,
                                caption = "${photo.title} • ${photo.albumName} (BAGLA PARIVAR)",
                                preferWhatsApp = false
                            )
                        },
                        modifier = Modifier.background(Color(0xFF33292C), CircleShape)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = "Share", tint = Color.White)
                    }
                }
            }
        }
    }
}

/**
 * Enhanced Add Photo Details dialog with quick Event Album suggestion chips, automatic uploader name,
 * and crisp white-on-maroon "ઉમેરો" button.
 */
@Composable
fun AddGalleryPhotoDialog(
    photoUri: String,
    language: AppLanguage,
    events: List<FamilyEvent>,
    uploaderName: String,
    onDismiss: () -> Unit,
    onSave: (GalleryItem) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var title by remember { mutableStateOf("") }
    var album by remember {
        mutableStateOf(
            events.firstOrNull()?.displayTitle(language)
                ?: if (isGu) "પરિવાર સ્નેહમિલન" else "Family Gathering"
        )
    }
    var date by remember { mutableStateOf(today) }
    var notes by remember { mutableStateOf("") }

    val eventAlbumSuggestions = remember(events, language) {
        events.map { it.displayTitle(language) }.distinct().take(6)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isGu) "ફોટો વિગત ઉમેરો" else "Add Photo Details",
                fontWeight = FontWeight.Bold,
                color = RoyalMaroon
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AsyncImage(
                    model = photoUri,
                    contentDescription = "Selected preview",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isGu) "ફોટો શીર્ષક *" else "Photo Caption *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (eventAlbumSuggestions.isNotEmpty()) {
                    Text(
                        text = if (isGu) "પ્રસંગ આલ્બમ પસંદ કરો:" else "Pick Event Album:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(eventAlbumSuggestions) { evTitle ->
                            FilterChip(
                                selected = album == evTitle,
                                onClick = { album = evTitle },
                                label = { Text(evTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = album,
                    onValueChange = { album = it },
                    label = { Text(if (isGu) "આલ્બમ / પ્રસંગનું નામ *" else "Event Album Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text(if (isGu) "તારીખ" else "Date") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(if (isGu) "નોંધ (વૈકલ્પિક)" else "Notes (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val caption = title.trim().ifBlank { album.trim() }
                    if (caption.isNotBlank()) {
                        val encodedNotes = GalleryMetadataCodec.encode(
                            uploaderName = uploaderName,
                            likeCount = 0,
                            likedByKeys = emptySet(),
                            captionNotes = notes.trim()
                        )
                        onSave(
                            GalleryItem(
                                title = caption,
                                albumName = album.trim().ifBlank { if (isGu) "પરિવાર" else "Family" },
                                photoUri = photoUri,
                                capturedDate = date.trim(),
                                notes = encodedNotes
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoyalMaroon,
                    contentColor = Color.White
                )
            ) {
                Text(if (isGu) "ઉમેરો" else "Add Photo", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isGu) "રદ કરો" else "Cancel")
            }
        }
    )
}
