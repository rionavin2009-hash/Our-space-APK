package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.ReelAccentStyle
import com.example.ui.components.UsPhotoImage
import com.example.ui.theme.UsBrandGradient
import com.example.ui.theme.UsPurple
import com.example.util.ImageUtils
import kotlinx.coroutines.launch

enum class CreateContentType(val label: String) {
    POST("Feed Post"),
    STORY("Story"),
    REEL("Reel")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateMediaSheet(
    initialType: CreateContentType,
    onDismiss: () -> Unit,
    onCreatePost: (caption: String, location: String?, imageBase64: String?, preset: String?) -> Unit,
    onCreateStory: (caption: String, imageBase64: String?, preset: String?) -> Unit,
    onCreateReel: (caption: String, audioTitle: String, accent: ReelAccentStyle, imageBase64: String?, preset: String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedType by rememberSaveable { mutableStateOf(initialType) }
    var caption by rememberSaveable { mutableStateOf("") }
    var location by rememberSaveable { mutableStateOf("") }
    var audioTitle by rememberSaveable { mutableStateOf("Starlight Slowdance • Our Space") }
    var selectedPreset by rememberSaveable { mutableStateOf("sunset") }
    var pickedBase64 by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedAccent by rememberSaveable { mutableStateOf(ReelAccentStyle.VIOLET_PULSE) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = ImageUtils.encodeUriToBase64(context, uri)
                if (encoded != null) {
                    pickedBase64 = encoded
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Share to Our Space",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CreateContentType.entries.forEach { type ->
                    FilterChip(
                        selected = selectedType == type,
                        onClick = { selectedType = type },
                        label = { Text(type.label) },
                        modifier = Modifier.testTag("create_type_${type.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Photo Preview + Zero-Permission Photo Picker
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                    .testTag("pick_photo_box"),
                contentAlignment = Alignment.Center
            ) {
                UsPhotoImage(
                    imageBase64 = pickedBase64,
                    imagePreset = selectedPreset,
                    contentDescription = "Selected photo preview",
                    modifier = Modifier.fillMaxWidth().height(190.dp),
                    contentScale = ContentScale.Crop
                )
                Surface(
                    color = Color.Black.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddPhotoAlternate,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (pickedBase64 != null) "Change Photo" else "Pick from Gallery",
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Preset mood backdrops
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Or mood:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                listOf("sunset" to "Twilight", "coffee" to "Cafe").forEach { (presetKey, label) ->
                    val isSelected = pickedBase64 == null && selectedPreset == presetKey
                    OutlinedButton(
                        onClick = {
                            pickedBase64 = null
                            selectedPreset = presetKey
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) UsPurple else MaterialTheme.colorScheme.outline
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(label)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it },
                label = { Text("Write a caption...") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_caption_input")
            )

            if (selectedType == CreateContentType.POST) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Location (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (selectedType == CreateContentType.REEL) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = audioTitle,
                    onValueChange = { audioTitle = it },
                    label = { Text("Audio vibe") },
                    leadingIcon = { Icon(Icons.Filled.MusicNote, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReelAccentStyle.entries.forEach { style ->
                        FilterChip(
                            selected = selectedAccent == style,
                            onClick = { selectedAccent = style },
                            label = {
                                Text(
                                    when (style) {
                                        ReelAccentStyle.VIOLET_PULSE -> "Violet"
                                        ReelAccentStyle.BLUE_WAVE -> "Blue"
                                        ReelAccentStyle.ROSE_TWILIGHT -> "Rose"
                                    }
                                )
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = {
                    val cleanCaption = caption.ifBlank {
                        when (selectedType) {
                            CreateContentType.POST -> "Just us 💜"
                            CreateContentType.STORY -> "Right now ✨"
                            CreateContentType.REEL -> "Our vibe 💙"
                        }
                    }
                    when (selectedType) {
                        CreateContentType.POST -> onCreatePost(cleanCaption, location, pickedBase64, selectedPreset)
                        CreateContentType.STORY -> onCreateStory(cleanCaption, pickedBase64, selectedPreset)
                        CreateContentType.REEL -> onCreateReel(cleanCaption, audioTitle, selectedAccent, pickedBase64, selectedPreset)
                    }
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .background(UsBrandGradient, RoundedCornerShape(16.dp))
                    .testTag("publish_media_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Share ${selectedType.label}",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
