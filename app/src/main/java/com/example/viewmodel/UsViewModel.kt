package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.UsRepository
import com.example.model.CoupleUser
import com.example.model.DirectMessage
import com.example.model.FeedPost
import com.example.model.MessageType
import com.example.model.PostComment
import com.example.model.ReelAccentStyle
import com.example.model.ReelItem
import com.example.model.SpaceDoc
import com.example.model.StoryItem
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class UsViewModel(
    private val repository: UsRepository,
    private val firebaseUid: String,
    val activeUser: CoupleUser
) : ViewModel() {

    private val _spaceReady = MutableStateFlow(false)
    private val _memberUids = MutableStateFlow(listOf(firebaseUid))
    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _selectedPostIdForComments = MutableStateFlow<String?>(null)
    val selectedPostIdForComments: StateFlow<String?> = _selectedPostIdForComments.asStateFlow()

    val spaceState: StateFlow<UiState<SpaceDoc?>> = repository.observeSpace(firebaseUid)
        .toUiStateFlow("Failed to sync Us space")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val profilesState: StateFlow<UiState<List<UserProfile>>> = repository.observeProfiles(firebaseUid)
        .toUiStateFlow("Failed to load profiles")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val postsState: StateFlow<UiState<List<FeedPost>>> = repository.observePosts(firebaseUid)
        .toUiStateFlow("Failed to load posts")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val storiesState: StateFlow<UiState<List<StoryItem>>> = repository.observeStories(firebaseUid)
        .toUiStateFlow("Failed to load stories")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val reelsState: StateFlow<UiState<List<ReelItem>>> = repository.observeReels(firebaseUid)
        .toUiStateFlow("Failed to load reels")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val messagesState: StateFlow<UiState<List<DirectMessage>>> = repository.observeMessages(firebaseUid)
        .toUiStateFlow("Failed to load messages")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    @OptIn(ExperimentalCoroutinesApi::class)
    val commentsState: StateFlow<UiState<List<PostComment>>> = _selectedPostIdForComments
        .flatMapLatest { postId ->
            if (postId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeComments(firebaseUid, postId)
                    .toUiStateFlow("Failed to load comments")
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    init {
        viewModelScope.launch {
            val joinResult = repository.ensureSpaceJoinedAndSeeded(activeUser)
            joinResult.onSuccess { members ->
                _memberUids.value = members
                _spaceReady.value = true
                if (members.size > 1) {
                    repository.syncMemberUidsAcrossExistingDocs(members)
                }
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Unable to connect to shared space"
            }
        }

        // Keep memberUids synced if the partner joins on another device while this session is open
        viewModelScope.launch {
            spaceState.collect { state ->
                if (state is UiState.Success) {
                    val members = state.data?.memberUids.orEmpty()
                    if (members.isNotEmpty() && members != _memberUids.value) {
                        _memberUids.value = members
                        if (members.size > 1) {
                            repository.syncMemberUidsAcrossExistingDocs(members)
                        }
                    }
                }
            }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(fallbackError: String): Flow<UiState<T>> {
        return this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, fallbackError, rootError)
                emit(UiState.Error(rootError.message ?: fallbackError))
            }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun openComments(postId: String?) {
        _selectedPostIdForComments.value = postId
    }

    fun createPost(caption: String, location: String?, imageBase64: String?, imagePreset: String?) {
        viewModelScope.launch {
            val result = repository.createPost(
                author = activeUser,
                caption = caption,
                location = location,
                imageBase64 = imageBase64,
                imagePreset = imagePreset,
                memberUids = _memberUids.value
            )
            result.onSuccess {
                _statusMessage.value = "Posted to Our Space 💜"
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to share post"
            }
        }
    }

    fun togglePostLike(post: FeedPost, forceLike: Boolean = false) {
        val currentlyLiked = activeUser.key in post.likedBy
        val targetLike = if (forceLike) true else !currentlyLiked
        if (targetLike == currentlyLiked) return
        viewModelScope.launch {
            repository.setPostLiked(post, activeUser.key, targetLike)
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Couldn't update like" }
        }
    }

    fun addComment(postId: String, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            repository.addComment(postId, activeUser, text, _memberUids.value)
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Couldn't post comment" }
        }
    }

    fun createStory(caption: String, imageBase64: String?, imagePreset: String?) {
        viewModelScope.launch {
            repository.createStory(
                author = activeUser,
                caption = caption,
                imageBase64 = imageBase64,
                imagePreset = imagePreset,
                memberUids = _memberUids.value
            ).onSuccess {
                _statusMessage.value = "Added to your story ✨"
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to add story"
            }
        }
    }

    fun markStoryViewed(story: StoryItem) {
        viewModelScope.launch {
            repository.markStoryViewed(story, activeUser.key)
        }
    }

    fun createReel(
        caption: String,
        audioTitle: String,
        accentStyle: ReelAccentStyle,
        imageBase64: String?,
        imagePreset: String?
    ) {
        viewModelScope.launch {
            repository.createReel(
                author = activeUser,
                caption = caption,
                audioTitle = audioTitle,
                accentStyle = accentStyle,
                imageBase64 = imageBase64,
                imagePreset = imagePreset,
                memberUids = _memberUids.value
            ).onSuccess {
                _statusMessage.value = "Reel shared 💜"
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to share reel"
            }
        }
    }

    fun toggleReelLike(reel: ReelItem, forceLike: Boolean = false) {
        val currentlyLiked = activeUser.key in reel.likedBy
        val targetLike = if (forceLike) true else !currentlyLiked
        if (targetLike == currentlyLiked) return
        viewModelScope.launch {
            repository.setReelLiked(reel, activeUser.key, targetLike)
        }
    }

    fun sendMessage(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            repository.sendMessage(activeUser, text, MessageType.TEXT, _memberUids.value)
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Couldn't send message" }
        }
    }

    fun sendHeartBurst() {
        viewModelScope.launch {
            repository.sendMessage(activeUser, "💜", MessageType.HEART_BURST, _memberUids.value)
        }
    }

    fun sharePostToDm(post: FeedPost, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.sharePostToDm(activeUser, post, _memberUids.value)
                .onSuccess {
                    _statusMessage.value = "Shared to chat with ${activeUser.partner.displayName} 💬"
                    onSuccess()
                }
                .onFailure {
                    _statusMessage.value = it.localizedMessage ?: "Failed to share post"
                }
        }
    }

    fun markMessagesAsRead(messages: List<DirectMessage>) {
        viewModelScope.launch {
            repository.markMessagesRead(messages, activeUser.key)
        }
    }

    fun updateProfile(bio: String, avatarBase64: String?) {
        viewModelScope.launch {
            repository.updateProfile(activeUser.key, bio, avatarBase64)
                .onSuccess { _statusMessage.value = "Profile updated ✨" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to update profile" }
        }
    }

    private companion object {
        const val TAG = "UsViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
