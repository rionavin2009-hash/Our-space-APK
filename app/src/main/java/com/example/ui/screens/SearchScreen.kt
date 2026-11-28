package com.example.ui.screens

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.CoupleUser
import com.example.model.FeedPost
import com.example.model.UserProfile
import com.example.ui.components.UsPhotoImage
import com.example.viewmodel.UiState

@Composable
fun SearchScreen(
    activeUser: CoupleUser,
    profiles: List<UserProfile>,
    postsState: UiState<List<FeedPost>>,
    onToggleLike: (FeedPost, Boolean) -> Unit,
    onOpenComments: (FeedPost) -> Unit,
    onSharePostToDm: (FeedPost) -> Unit,
    onOpenProfile: (CoupleUser) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var authorFilter by rememberSaveable { mutableStateOf("all") }
    var selectedPost by remember { mutableStateOf<FeedPost?>(null) }
    val profileByKey = remember(profiles) { profiles.associateBy { it.profileKey } }

    val posts = (postsState as? UiState.Success)?.data.orEmpty()
    val filteredPosts = remember(posts, query, authorFilter) {
        posts.filter { post ->
            val matchesAuthor = authorFilter == "all" || post.authorKey == authorFilter
            val q = query.trim()
            val matchesQuery = q.isEmpty() ||
                post.caption.contains(q, ignoreCase = true) ||
                post.authorName.contains(q, ignoreCase = true) ||
                (post.location?.contains(q, ignoreCase = true) == true)
            matchesAuthor && matchesQuery
        }
    }

    // Keep selected post synced with live Firestore updates
    val liveSelectedPost = remember(selectedPost, posts) {
        selectedPost?.let { sel -> posts.firstOrNull { it.id == sel.id } ?: sel }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = "Explore Our Space",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search captions, places, moments...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("all" to "Both", "rion" to "Rion", "sylvita" to "Sylvita").forEach { (key, label) ->
                    FilterChip(
                        selected = authorFilter == key,
                        onClick = { authorFilter = key },
                        label = { Text(label) }
                    )
                }
            }
        }

        if (filteredPosts.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "No matching memories found 💜",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredPosts, key = { it.id.ifBlank { it.hashCode().toString() } }) { post ->
                    UsPhotoImage(
                        imageBase64 = post.imageBase64,
                        imagePreset = post.imagePreset,
                        contentDescription = post.caption,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { selectedPost = post }
                            .testTag("explore_tile_${post.id}")
                    )
                }
            }
        }
    }

    if (liveSelectedPost != null) {
        Dialog(
            onDismissRequest = { selectedPost = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(onClick = { selectedPost = null }) {
                            Icon(Icons.Filled.Close, contentDescription = "Close post")
                        }
                    }
                    FeedPostCard(
                        post = liveSelectedPost,
                        authorProfile = profileByKey[liveSelectedPost.authorKey],
                        activeUserKey = activeUser.key,
                        onToggleLike = { force -> onToggleLike(liveSelectedPost, force) },
                        onOpenComments = {
                            selectedPost = null
                            onOpenComments(liveSelectedPost)
                        },
                        onShareToDm = {
                            onSharePostToDm(liveSelectedPost)
                            selectedPost = null
                        },
                        onAuthorClick = {
                            selectedPost = null
                            CoupleUser.fromKey(liveSelectedPost.authorKey)?.let(onOpenProfile)
                        }
                    )
                }
            }
        }
    }
}
