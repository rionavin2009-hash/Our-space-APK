package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CoupleUser
import com.example.model.FeedPost
import com.example.model.ReelAccentStyle
import com.example.model.ReelItem
import com.example.model.UserProfile
import com.example.ui.components.DoubleTapHeartOverlay
import com.example.ui.components.UsAvatar
import com.example.ui.components.UsPhotoImage
import com.example.ui.theme.UsBlue
import com.example.ui.theme.UsBrandGradient
import com.example.ui.theme.UsPurple
import com.example.ui.theme.UsRoseAccent
import com.example.viewmodel.UiState
import kotlinx.coroutines.delay

@Composable
fun ReelsScreen(
    activeUser: CoupleUser,
    profiles: List<UserProfile>,
    reelsState: UiState<List<ReelItem>>,
    onToggleLike: (ReelItem, Boolean) -> Unit,
    onCreateReel: () -> Unit,
    onShareReelToDm: (FeedPost) -> Unit
) {
    val profileByKey = remember(profiles) { profiles.associateBy { it.profileKey } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070914))
    ) {
        when (reelsState) {
            is UiState.Loading -> {
                CircularProgressIndicator(
                    color = UsPurple,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            is UiState.Error -> {
                Text(
                    text = reelsState.message,
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center).padding(24.dp)
                )
            }

            is UiState.Success -> {
                val reels = reelsState.data
                if (reels.isEmpty()) {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No Reels yet ✨",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onCreateReel,
                            colors = ButtonDefaults.buttonColors(containerColor = UsPurple)
                        ) {
                            Text("Create First Reel")
                        }
                    }
                } else {
                    val pagerState = rememberPagerState(pageCount = { reels.size })
                    VerticalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("reels_vertical_pager")
                    ) { page ->
                        val reel = reels[page]
                        ReelPage(
                            reel = reel,
                            authorProfile = profileByKey[reel.authorKey],
                            activeUserKey = activeUser.key,
                            onToggleLike = { forceLike -> onToggleLike(reel, forceLike) },
                            onShareToDm = {
                                onShareReelToDm(
                                    FeedPost(
                                        id = reel.id,
                                        authorKey = reel.authorKey,
                                        authorName = reel.authorName,
                                        authorUid = reel.authorUid,
                                        caption = "Reel: ${reel.caption}",
                                        imagePreset = reel.imagePreset,
                                        imageBase64 = reel.imageBase64
                                    )
                                )
                            }
                        )
                    }
                }
            }
        }

        // Top Reels Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Reels",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )
            IconButton(
                onClick = onCreateReel,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.35f))
                    .testTag("create_reel_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Create reel",
                    tint = Color.White
                )
            }
        }
    }
}

@Composable
private fun ReelPage(
    reel: ReelItem,
    authorProfile: UserProfile?,
    activeUserKey: String,
    onToggleLike: (Boolean) -> Unit,
    onShareToDm: () -> Unit
) {
    val isLiked = activeUserKey in reel.likedBy
    var showDoubleTapHeart by remember { mutableStateOf(false) }

    LaunchedEffect(showDoubleTapHeart) {
        if (showDoubleTapHeart) {
            delay(750L)
            showDoubleTapHeart = false
        }
    }

    // Gentle Ken Burns motion for vertical photo-reels
    val motion = rememberInfiniteTransition(label = "reel_motion")
    val zoomScale by motion.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(6500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "reel_zoom"
    )

    val accentTint = when (ReelAccentStyle.fromRaw(reel.accentStyle)) {
        ReelAccentStyle.VIOLET_PULSE -> UsPurple
        ReelAccentStyle.BLUE_WAVE -> UsBlue
        ReelAccentStyle.ROSE_TWILIGHT -> UsRoseAccent
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(reel.id) {
                detectTapGestures(
                    onDoubleTap = {
                        showDoubleTapHeart = true
                        onToggleLike(true)
                    }
                )
            }
    ) {
        UsPhotoImage(
            imageBase64 = reel.imageBase64,
            imagePreset = reel.imagePreset,
            contentDescription = reel.caption,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .scale(zoomScale)
        )

        // Atmospheric gradient vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.35f),
                            accentTint.copy(alpha = 0.14f),
                            Color.Black.copy(alpha = 0.82f)
                        )
                    )
                )
        )

        DoubleTapHeartOverlay(
            visible = showDoubleTapHeart,
            modifier = Modifier.fillMaxSize()
        )

        // Bottom metadata + right action rail
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UsAvatar(
                        profile = authorProfile,
                        userKey = reel.authorKey,
                        size = 40.dp,
                        showStoryRing = true,
                        hasUnviewedStory = true
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = reel.authorName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = reel.caption,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MusicNote,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = reel.audioTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = { onToggleLike(false) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Like reel",
                            tint = if (isLiked) UsRoseAccent else Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Text(
                        text = reel.likedBy.size.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }

                IconButton(
                    onClick = onShareToDm,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Share reel to DM",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(UsBrandGradient)
                        .border(2.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
