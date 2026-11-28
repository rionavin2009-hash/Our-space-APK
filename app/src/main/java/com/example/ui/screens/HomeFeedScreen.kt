package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CoupleUser
import com.example.model.FeedPost
import com.example.model.PostComment
import com.example.model.StoryItem
import com.example.model.UserProfile
import com.example.ui.components.DoubleTapHeartOverlay
import com.example.ui.components.UsAvatar
import com.example.ui.components.UsPhotoImage
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.PacificoFontFamily
import com.example.ui.theme.UsBlue
import com.example.ui.theme.UsBrandGradient
import com.example.ui.theme.UsPurple
import com.example.ui.theme.UsRoseAccent
import com.example.viewmodel.UiState
import kotlinx.coroutines.delay

@Composable
fun HomeFeedScreen(
    activeUser: CoupleUser,
    profiles: List<UserProfile>,
    postsState: UiState<List<FeedPost>>,
    storiesState: UiState<List<StoryItem>>,
    unreadMessageCount: Int,
    onOpenDm: () -> Unit,
    onOpenCreate: (CreateContentType) -> Unit,
    onOpenStory: (CoupleUser) -> Unit,
    onToggleLike: (FeedPost, Boolean) -> Unit,
    onOpenComments: (FeedPost) -> Unit,
    onSharePostToDm: (FeedPost) -> Unit,
    onOpenProfile: (CoupleUser) -> Unit
) {
    val profileByKey = remember(profiles) { profiles.associateBy { it.profileKey } }
    val stories = (storiesState as? UiState.Success)?.data.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Instagram-style Top App Bar with gradient "Us" script logo
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(com.example.R.string.app_name),
                    style = TextStyle(
                        fontFamily = PacificoFontFamily,
                        fontSize = 26.sp,
                        brush = Brush.linearGradient(listOf(UsPurple, UsBlue))
                    ),
                    modifier = Modifier.testTag("home_brand_title")
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onOpenCreate(CreateContentType.POST) },
                        modifier = Modifier.testTag("home_create_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddCircleOutline,
                            contentDescription = "Create post",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    IconButton(
                        onClick = onOpenDm,
                        modifier = Modifier.testTag("home_dm_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadMessageCount > 0) {
                                    Badge(
                                        containerColor = UsPurple,
                                        contentColor = Color.White
                                    ) {
                                        Text(unreadMessageCount.coerceAtMost(9).toString())
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Chat,
                                contentDescription = "Direct messages",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
        }

        when (postsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = UsPurple)
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = postsState.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            is UiState.Success -> {
                val posts = postsState.data
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    item(key = "stories_row") {
                        StoriesBar(
                            activeUser = activeUser,
                            profileByKey = profileByKey,
                            stories = stories,
                            onAddStory = { onOpenCreate(CreateContentType.STORY) },
                            onOpenStory = onOpenStory
                        )
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        )
                    }

                    if (posts.isEmpty()) {
                        item(key = "empty_feed") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(40.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = null,
                                    tint = UsPurple,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "No moments posted yet",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Tap + above to share your first photo together.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(posts, key = { it.id.ifBlank { it.hashCode().toString() } }) { post ->
                            val authorProfile = profileByKey[post.authorKey]
                            FeedPostCard(
                                post = post,
                                authorProfile = authorProfile,
                                activeUserKey = activeUser.key,
                                onToggleLike = { forceLike -> onToggleLike(post, forceLike) },
                                onOpenComments = { onOpenComments(post) },
                                onShareToDm = { onSharePostToDm(post) },
                                onAuthorClick = {
                                    CoupleUser.fromKey(post.authorKey)?.let(onOpenProfile)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StoriesBar(
    activeUser: CoupleUser,
    profileByKey: Map<String, UserProfile>,
    stories: List<StoryItem>,
    onAddStory: () -> Unit,
    onOpenStory: (CoupleUser) -> Unit
) {
    val orderedUsers = remember(activeUser) { listOf(activeUser, activeUser.partner) }

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        items(orderedUsers, key = { it.key }) { user ->
            val userStories = stories.filter { it.authorKey == user.key }
            val hasStories = userStories.isNotEmpty()
            val hasUnviewed = userStories.any { activeUser.key !in it.viewedBy }
            val isSelf = user == activeUser

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(74.dp)
                    .clickable {
                        if (hasStories) onOpenStory(user) else onAddStory()
                    }
                    .testTag("story_avatar_${user.key}")
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    UsAvatar(
                        profile = profileByKey[user.key],
                        userKey = user.key,
                        size = 64.dp,
                        showStoryRing = hasStories,
                        hasUnviewedStory = hasUnviewed,
                        onClick = {
                            if (hasStories) onOpenStory(user) else onAddStory()
                        }
                    )
                    if (isSelf) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(UsBrandGradient)
                                .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                .clickable { onAddStory() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Add story",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isSelf) "Your Story" else user.displayName,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun FeedPostCard(
    post: FeedPost,
    authorProfile: UserProfile?,
    activeUserKey: String,
    onToggleLike: (forceLike: Boolean) -> Unit,
    onOpenComments: () -> Unit,
    onShareToDm: () -> Unit,
    onAuthorClick: () -> Unit
) {
    val isLiked = activeUserKey in post.likedBy
    var showDoubleTapHeart by remember { mutableStateOf(false) }

    LaunchedEffect(showDoubleTapHeart) {
        if (showDoubleTapHeart) {
            delay(750L)
            showDoubleTapHeart = false
        }
    }

    val likeScale by animateFloatAsState(
        targetValue = if (isLiked) 1.15f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "like_icon_scale"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp)
    ) {
        // Post header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UsAvatar(
                profile = authorProfile,
                userKey = post.authorKey,
                size = 38.dp,
                showStoryRing = true,
                hasUnviewedStory = true,
                onClick = onAuthorClick
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onAuthorClick)
            ) {
                Text(
                    text = post.authorName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val subtitle = listOfNotNull(
                    post.location?.takeIf { it.isNotBlank() },
                    formatRelativeTime(post.createdAt)
                ).joinToString(" • ")
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Photo with double-tap to like + heart burst animation
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3.4f)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .pointerInput(post.id) {
                    detectTapGestures(
                        onDoubleTap = {
                            showDoubleTapHeart = true
                            onToggleLike(true)
                        }
                    )
                }
                .testTag("post_photo_${post.id}")
        ) {
            UsPhotoImage(
                imageBase64 = post.imageBase64,
                imagePreset = post.imagePreset,
                contentDescription = post.caption.ifBlank { "Post by ${post.authorName}" },
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            DoubleTapHeartOverlay(
                visible = showDoubleTapHeart,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Action row (Heart, Comment, Share to DM)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onToggleLike(false) },
                modifier = Modifier.testTag("like_button_${post.id}")
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (isLiked) "Unlike post" else "Like post",
                    tint = if (isLiked) UsRoseAccent else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .size(26.dp)
                        .scale(likeScale)
                )
            }

            IconButton(
                onClick = onOpenComments,
                modifier = Modifier.testTag("comment_button_${post.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = "Comments",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp)
                )
            }

            IconButton(
                onClick = onShareToDm,
                modifier = Modifier.testTag("share_dm_button_${post.id}")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Share to DM chat",
                    tint = UsBlue,
                    modifier = Modifier.size(23.dp)
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            if (post.likedBy.isNotEmpty()) {
                val likedLabel = when {
                    post.likedBy.size >= 2 -> "Liked by Rion & Sylvita ❤️"
                    post.likedBy.firstOrNull() == "rion" -> "Liked by Rion ❤️"
                    else -> "Liked by Sylvita ❤️"
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Text(
                        text = likedLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Caption & Comment preview
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            if (post.caption.isNotBlank()) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(post.authorName)
                            append("  ")
                        }
                        append(post.caption)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (post.commentCount > 0L) {
                    "View all ${post.commentCount} comments"
                } else {
                    "Add a comment..."
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clickable(onClick = onOpenComments)
                    .padding(vertical = 4.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsBottomSheet(
    post: FeedPost,
    commentsState: UiState<List<PostComment>>,
    profiles: List<UserProfile>,
    onDismiss: () -> Unit,
    onSendComment: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var commentText by remember { mutableStateOf("") }
    val profileByKey = remember(profiles) { profiles.associateBy { it.profileKey } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = "Comments",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
            ) {
                when (commentsState) {
                    is UiState.Loading -> {
                        CircularProgressIndicator(
                            color = UsPurple,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    is UiState.Error -> {
                        Text(
                            text = commentsState.message,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    is UiState.Success -> {
                        if (commentsState.data.isEmpty()) {
                            Text(
                                text = "Leave a sweet note for ${post.authorName} 💜",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(commentsState.data, key = { it.id.ifBlank { it.hashCode().toString() } }) { comment ->
                                    Row(verticalAlignment = Alignment.Top) {
                                        UsAvatar(
                                            profile = profileByKey[comment.authorKey],
                                            userKey = comment.authorKey,
                                            size = 34.dp
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = comment.authorName,
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = formatRelativeTime(comment.createdAt),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = comment.text,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { commentText = it },
                    placeholder = { Text("Write a comment...") },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("comment_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (commentText.isNotBlank()) {
                            onSendComment(commentText)
                            commentText = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(UsBrandGradient)
                        .testTag("send_comment_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Post comment",
                        tint = Color.White
                    )
                }
            }
        }
    }
}
