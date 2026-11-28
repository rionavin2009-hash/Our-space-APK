package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.UserProfile
import com.example.ui.theme.UsPurple
import com.example.ui.theme.UsRoseAccent
import com.example.ui.theme.UsStoryRingGradient
import com.example.util.ImageUtils
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
fun UsPhotoImage(
    imageBase64: String?,
    imagePreset: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val decodedBitmap = remember(imageBase64) {
        ImageUtils.decodeBase64ToImageBitmap(imageBase64)
    }
    if (decodedBitmap != null) {
        Image(
            bitmap = decodedBitmap,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    } else {
        Image(
            painter = painterResource(id = ImageUtils.presetDrawableRes(imagePreset)),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    }
}

@Composable
fun UsAvatar(
    profile: UserProfile?,
    userKey: String,
    size: Dp = 44.dp,
    showStoryRing: Boolean = false,
    hasUnviewedStory: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val ringModifier = if (showStoryRing) {
        val borderBrush = if (hasUnviewedStory) {
            UsStoryRingGradient
        } else {
            Brush.linearGradient(
                listOf(
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                )
            )
        }
        Modifier
            .size(size + 6.dp)
            .clip(CircleShape)
            .border(width = 2.5.dp, brush = borderBrush, shape = CircleShape)
            .padding(3.5.dp)
    } else {
        Modifier.size(size)
    }

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = ringModifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .then(clickableModifier),
        contentAlignment = Alignment.Center
    ) {
        UsPhotoImage(
            imageBase64 = profile?.avatarBase64,
            imagePreset = profile?.avatarPreset ?: userKey,
            contentDescription = "${profile?.displayName ?: userKey} avatar",
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape),
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
fun DoubleTapHeartOverlay(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (visible) 1.15f else 0.4f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "double_tap_heart_scale"
    )
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = "Liked",
                tint = Color.White.copy(alpha = 0.94f),
                modifier = Modifier
                    .size(104.dp)
                    .scale(scale)
            )
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                tint = UsRoseAccent.copy(alpha = 0.55f),
                modifier = Modifier
                    .size(86.dp)
                    .scale(scale)
            )
        }
    }
}

fun formatRelativeTime(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "Just now"
    val diffMs = (System.currentTimeMillis() - date.time).coerceAtLeast(0L)
    val mins = TimeUnit.MILLISECONDS.toMinutes(diffMs)
    val hours = TimeUnit.MILLISECONDS.toHours(diffMs)
    val days = TimeUnit.MILLISECONDS.toDays(diffMs)
    return when {
        mins < 1 -> "Just now"
        mins < 60 -> "${mins}m ago"
        hours < 24 -> "${hours}h ago"
        days < 7 -> "${days}d ago"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(date)
    }
}

fun formatChatTime(timestamp: Timestamp?): String {
    val date: Date = timestamp?.toDate() ?: Date()
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(date)
}
