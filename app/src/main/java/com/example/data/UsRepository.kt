package com.example.data

import android.content.Context
import com.example.R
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
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class UsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val SPACE_ID = "us_couple_space"
    }

    private fun spaceDoc() = db.collection("spaces").document(SPACE_ID)
    private fun profilesCol() = spaceDoc().collection("profiles")
    private fun postsCol() = spaceDoc().collection("posts")
    private fun storiesCol() = spaceDoc().collection("stories")
    private fun reelsCol() = spaceDoc().collection("reels")
    private fun messagesCol() = spaceDoc().collection("messages")

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeSpace(uid: String): Flow<SpaceDoc?> {
        val path = "spaces/$SPACE_ID"
        return spaceDoc()
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(SpaceDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else {
                    null
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val toLog = firestoreError ?: (error as? Exception)
                if (toLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(toLog, OperationType.GET, path)
                }
                throw error
            }
    }

    fun observeProfiles(uid: String): Flow<List<UserProfile>> {
        val path = "spaces/$SPACE_ID/profiles"
        return profilesCol()
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logStreamError(error, uid, OperationType.LIST, path)
                throw error
            }
    }

    fun observePosts(uid: String): Flow<List<FeedPost>> {
        val path = "spaces/$SPACE_ID/posts"
        return postsCol()
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(FeedPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logStreamError(error, uid, OperationType.LIST, path)
                throw error
            }
    }

    fun observeComments(uid: String, postId: String): Flow<List<PostComment>> {
        val path = "spaces/$SPACE_ID/posts/$postId/comments"
        return postsCol().document(postId).collection("comments")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(PostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logStreamError(error, uid, OperationType.LIST, path)
                throw error
            }
    }

    fun observeStories(uid: String): Flow<List<StoryItem>> {
        val path = "spaces/$SPACE_ID/stories"
        return storiesCol()
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(StoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logStreamError(error, uid, OperationType.LIST, path)
                throw error
            }
    }

    fun observeReels(uid: String): Flow<List<ReelItem>> {
        val path = "spaces/$SPACE_ID/reels"
        return reelsCol()
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ReelItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logStreamError(error, uid, OperationType.LIST, path)
                throw error
            }
    }

    fun observeMessages(uid: String): Flow<List<DirectMessage>> {
        val path = "spaces/$SPACE_ID/messages"
        return messagesCol()
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(DirectMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logStreamError(error, uid, OperationType.LIST, path)
                throw error
            }
    }

    private fun logStreamError(error: Throwable, uid: String, op: OperationType, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, op, path)
        }
    }

    suspend fun ensureSpaceJoinedAndSeeded(coupleUser: CoupleUser): Result<List<String>> {
        val path = "spaces/$SPACE_ID"
        return try {
            val uid = requireUserId()
            var needsSeed = false

            val existingSnap = try {
                spaceDoc().get().await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    null
                } else {
                    throw e
                }
            }

            if (existingSnap == null) {
                // Space exists but current device UID is not yet in memberUids -> join it atomically
                spaceDoc().update(
                    mapOf(
                        "memberUids" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else if (!existingSnap.exists()) {
                // Brand new space: create it and seed starter couple memories
                spaceDoc().set(
                    mapOf(
                        "ownerId" to uid,
                        "name" to "Our Space",
                        "memberUids" to listOf(uid),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                needsSeed = true
            } else {
                val currentMembers = (existingSnap.get("memberUids") as? List<*>)
                    ?.filterIsInstance<String>()
                    .orEmpty()
                if (uid !in currentMembers) {
                    spaceDoc().update(
                        mapOf(
                            "memberUids" to FieldValue.arrayUnion(uid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            val updatedSnap = spaceDoc().get().await()
            val memberUids = (updatedSnap.get("memberUids") as? List<*>)
                ?.filterIsInstance<String>()
                ?.takeIf { it.isNotEmpty() }
                ?: listOf(uid)

            ensureDefaultProfiles(uid, memberUids)
            if (needsSeed) {
                seedInitialMemories(uid, coupleUser, memberUids)
            }
            Result.success(memberUids)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun ensureDefaultProfiles(uid: String, memberUids: List<String>) {
        for (account in CoupleUser.entries) {
            val ref = profilesCol().document(account.key)
            val doc = try {
                ref.get().await()
            } catch (_: Exception) {
                null
            }
            if (doc != null && !doc.exists()) {
                val profile = UserProfile(
                    profileKey = account.key,
                    displayName = account.displayName,
                    username = account.username,
                    bio = account.defaultBio,
                    avatarPreset = account.key,
                    ownerUid = uid,
                    memberUids = memberUids
                )
                ref.set(profile.toCreateMap()).await()
            }
        }
    }

    private suspend fun seedInitialMemories(
        uid: String,
        activeUser: CoupleUser,
        memberUids: List<String>
    ) {
        val batch = db.batch()

        val post1 = FeedPost(
            authorKey = CoupleUser.SYLVITA.key,
            authorName = CoupleUser.SYLVITA.displayName,
            authorUid = uid,
            caption = "Twilight above the city lights with you. Every evening feels softer when we're together 💜",
            location = "Rooftop Lounge",
            imagePreset = "sunset",
            likedBy = listOf(CoupleUser.RION.key),
            commentCount = 0L,
            memberUids = memberUids
        )
        val post2 = FeedPost(
            authorKey = CoupleUser.RION.key,
            authorName = CoupleUser.RION.displayName,
            authorUid = uid,
            caption = "Rainy night lattes & our favorite corner table ☕💙",
            location = "Midnight Cafe",
            imagePreset = "coffee",
            likedBy = listOf(CoupleUser.SYLVITA.key),
            commentCount = 0L,
            memberUids = memberUids
        )
        batch.set(postsCol().document(), post1.toCreateMap())
        batch.set(postsCol().document(), post2.toCreateMap())

        val story1 = StoryItem(
            authorKey = CoupleUser.RION.key,
            authorName = CoupleUser.RION.displayName,
            authorUid = uid,
            caption = "Late night coffee run for us ☕",
            imagePreset = "coffee",
            viewedBy = listOf(activeUser.key),
            memberUids = memberUids
        )
        val story2 = StoryItem(
            authorKey = CoupleUser.SYLVITA.key,
            authorName = CoupleUser.SYLVITA.displayName,
            authorUid = uid,
            caption = "Purple sky tonight ✨",
            imagePreset = "sunset",
            viewedBy = listOf(activeUser.key),
            memberUids = memberUids
        )
        batch.set(storiesCol().document(), story1.toCreateMap())
        batch.set(storiesCol().document(), story2.toCreateMap())

        val reel1 = ReelItem(
            authorKey = CoupleUser.SYLVITA.key,
            authorName = CoupleUser.SYLVITA.displayName,
            authorUid = uid,
            caption = "City lights + purple skies = our favorite kind of night 💜",
            audioTitle = "Starlight Slowdance • Us",
            imagePreset = "sunset",
            accentStyle = ReelAccentStyle.VIOLET_PULSE.raw,
            likedBy = listOf(CoupleUser.RION.key),
            memberUids = memberUids
        )
        val reel2 = ReelItem(
            authorKey = CoupleUser.RION.key,
            authorName = CoupleUser.RION.displayName,
            authorUid = uid,
            caption = "Two coffees while it pours outside 💙",
            audioTitle = "Rainy Window Lo-Fi • Us",
            imagePreset = "coffee",
            accentStyle = ReelAccentStyle.BLUE_WAVE.raw,
            likedBy = listOf(CoupleUser.SYLVITA.key),
            memberUids = memberUids
        )
        batch.set(reelsCol().document(), reel1.toCreateMap())
        batch.set(reelsCol().document(), reel2.toCreateMap())

        val welcomeMsg = DirectMessage(
            senderKey = activeUser.partner.key,
            senderName = activeUser.partner.displayName,
            senderUid = uid,
            text = "Welcome to Our Space 💜 Only the two of us here.",
            messageType = MessageType.TEXT.raw,
            readBy = listOf(activeUser.partner.key),
            memberUids = memberUids
        )
        batch.set(messagesCol().document(), welcomeMsg.toCreateMap())

        batch.commit().await()
    }

    suspend fun syncMemberUidsAcrossExistingDocs(memberUids: List<String>) {
        if (memberUids.size <= 1) return
        val uid = auth.currentUser?.uid ?: return
        try {
            val collections = listOf(profilesCol(), postsCol(), storiesCol(), reelsCol(), messagesCol())
            for (col in collections) {
                val docs = col.whereArrayContains("memberUids", uid).get().await()
                for (doc in docs.documents) {
                    val existing = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
                    val missing = memberUids.filter { it !in existing }
                    if (missing.isNotEmpty()) {
                        doc.reference.update(
                            mapOf(
                                "memberUids" to FieldValue.arrayUnion(*missing.toTypedArray()),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
            // Also sync comments on existing posts
            val postDocs = postsCol().whereArrayContains("memberUids", uid).get().await()
            for (postDoc in postDocs.documents) {
                val comments = postDoc.reference.collection("comments")
                    .whereArrayContains("memberUids", uid).get().await()
                for (commentDoc in comments.documents) {
                    val existing = (commentDoc.get("memberUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
                    val missing = memberUids.filter { it !in existing }
                    if (missing.isNotEmpty()) {
                        commentDoc.reference.update(
                            mapOf("memberUids" to FieldValue.arrayUnion(*missing.toTypedArray()))
                        ).await()
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "spaces/$SPACE_ID")
        }
    }

    suspend fun createPost(
        author: CoupleUser,
        caption: String,
        location: String?,
        imageBase64: String?,
        imagePreset: String?,
        memberUids: List<String>
    ): Result<Unit> {
        val docRef = postsCol().document()
        return try {
            val uid = requireUserId()
            val cleanCaption = caption.trim().take(1000)
            val cleanLocation = location?.trim()?.take(100)?.takeIf { it.isNotBlank() }
            val effectiveMembers = (memberUids + uid).distinct().take(10)
            val post = FeedPost(
                authorKey = author.key,
                authorName = author.displayName,
                authorUid = uid,
                caption = cleanCaption,
                location = cleanLocation,
                imagePreset = if (imageBase64 == null) (imagePreset ?: "sunset") else null,
                imageBase64 = imageBase64,
                likedBy = emptyList(),
                commentCount = 0L,
                memberUids = effectiveMembers
            )
            docRef.set(post.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun setPostLiked(post: FeedPost, userKey: String, liked: Boolean): Result<Unit> {
        val docRef = postsCol().document(post.id)
        return try {
            requireUserId()
            require(post.id.isNotBlank()) { "Post ID cannot be blank" }
            val op = if (liked) FieldValue.arrayUnion(userKey) else FieldValue.arrayRemove(userKey)
            docRef.update(
                mapOf(
                    "likedBy" to op,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun addComment(
        postId: String,
        author: CoupleUser,
        text: String,
        memberUids: List<String>
    ): Result<Unit> {
        val postRef = postsCol().document(postId)
        val commentRef = postRef.collection("comments").document()
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(500)
            require(cleanText.isNotBlank()) { "Comment cannot be empty" }
            val effectiveMembers = (memberUids + uid).distinct().take(10)
            val comment = PostComment(
                postId = postId,
                authorKey = author.key,
                authorName = author.displayName,
                authorUid = uid,
                text = cleanText,
                memberUids = effectiveMembers
            )
            val batch = db.batch()
            batch.set(commentRef, comment.toCreateMap())
            batch.update(
                postRef,
                mapOf(
                    "commentCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, commentRef.path)
            Result.failure(e)
        }
    }

    suspend fun createStory(
        author: CoupleUser,
        caption: String,
        imageBase64: String?,
        imagePreset: String?,
        memberUids: List<String>
    ): Result<Unit> {
        val docRef = storiesCol().document()
        return try {
            val uid = requireUserId()
            val effectiveMembers = (memberUids + uid).distinct().take(10)
            val story = StoryItem(
                authorKey = author.key,
                authorName = author.displayName,
                authorUid = uid,
                caption = caption.trim().take(300),
                imagePreset = if (imageBase64 == null) (imagePreset ?: "sunset") else null,
                imageBase64 = imageBase64,
                viewedBy = listOf(author.key),
                memberUids = effectiveMembers
            )
            docRef.set(story.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun markStoryViewed(story: StoryItem, viewerKey: String): Result<Unit> {
        if (viewerKey in story.viewedBy || story.id.isBlank()) return Result.success(Unit)
        val docRef = storiesCol().document(story.id)
        return try {
            requireUserId()
            docRef.update(
                mapOf(
                    "viewedBy" to FieldValue.arrayUnion(viewerKey),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun createReel(
        author: CoupleUser,
        caption: String,
        audioTitle: String,
        accentStyle: ReelAccentStyle,
        imageBase64: String?,
        imagePreset: String?,
        memberUids: List<String>
    ): Result<Unit> {
        val docRef = reelsCol().document()
        return try {
            val uid = requireUserId()
            val effectiveMembers = (memberUids + uid).distinct().take(10)
            val reel = ReelItem(
                authorKey = author.key,
                authorName = author.displayName,
                authorUid = uid,
                caption = caption.trim().take(500),
                audioTitle = audioTitle.trim().ifBlank { "Late Night Vibes • Us" }.take(120),
                imagePreset = if (imageBase64 == null) (imagePreset ?: "sunset") else null,
                imageBase64 = imageBase64,
                accentStyle = accentStyle.raw,
                likedBy = emptyList(),
                memberUids = effectiveMembers
            )
            docRef.set(reel.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun setReelLiked(reel: ReelItem, userKey: String, liked: Boolean): Result<Unit> {
        val docRef = reelsCol().document(reel.id)
        return try {
            requireUserId()
            require(reel.id.isNotBlank()) { "Reel ID cannot be blank" }
            val op = if (liked) FieldValue.arrayUnion(userKey) else FieldValue.arrayRemove(userKey)
            docRef.update(
                mapOf(
                    "likedBy" to op,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        sender: CoupleUser,
        text: String,
        messageType: MessageType = MessageType.TEXT,
        memberUids: List<String>
    ): Result<Unit> {
        val docRef = messagesCol().document()
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(2000)
            require(cleanText.isNotBlank() || messageType == MessageType.HEART_BURST) {
                "Message text cannot be empty"
            }
            val effectiveMembers = (memberUids + uid).distinct().take(10)
            val msg = DirectMessage(
                senderKey = sender.key,
                senderName = sender.displayName,
                senderUid = uid,
                text = cleanText.ifBlank { "💜" },
                messageType = messageType.raw,
                readBy = listOf(sender.key),
                memberUids = effectiveMembers
            )
            docRef.set(msg.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun sharePostToDm(
        sender: CoupleUser,
        post: FeedPost,
        memberUids: List<String>
    ): Result<Unit> {
        val docRef = messagesCol().document()
        return try {
            val uid = requireUserId()
            val effectiveMembers = (memberUids + uid).distinct().take(10)
            val msg = DirectMessage(
                senderKey = sender.key,
                senderName = sender.displayName,
                senderUid = uid,
                text = "Shared a post by ${post.authorName}",
                messageType = MessageType.SHARED_POST.raw,
                sharedPostId = post.id,
                sharedPostAuthor = post.authorName,
                sharedPostCaption = post.caption.take(300),
                sharedPostPreset = post.imagePreset,
                sharedPostImageBase64 = post.imageBase64?.take(490000),
                readBy = listOf(sender.key),
                memberUids = effectiveMembers
            )
            docRef.set(msg.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun markMessagesRead(messages: List<DirectMessage>, readerKey: String): Result<Unit> {
        val unread = messages.filter { it.id.isNotBlank() && readerKey !in it.readBy }
        if (unread.isEmpty()) return Result.success(Unit)
        return try {
            requireUserId()
            val batch = db.batch()
            for (msg in unread) {
                batch.update(
                    messagesCol().document(msg.id),
                    mapOf(
                        "readBy" to FieldValue.arrayUnion(readerKey),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "spaces/$SPACE_ID/messages")
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        profileKey: String,
        bio: String,
        avatarBase64: String?
    ): Result<Unit> {
        val docRef = profilesCol().document(profileKey)
        return try {
            val uid = requireUserId()
            val updates = mutableMapOf<String, Any>(
                "bio" to bio.trim().take(240),
                "ownerUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (avatarBase64 != null) {
                updates["avatarBase64"] = avatarBase64
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }
}
