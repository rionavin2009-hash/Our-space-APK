package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class SpaceDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "Us",
    val memberUids: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val profileKey: String = "",
    val displayName: String = "",
    val username: String = "",
    val bio: String = "",
    val avatarPreset: String = "rion",
    val avatarBase64: String? = null,
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "profileKey" to profileKey,
        "displayName" to displayName,
        "username" to username,
        "bio" to bio,
        "avatarPreset" to avatarPreset,
        "avatarBase64" to avatarBase64,
        "ownerUid" to ownerUid,
        "memberUids" to memberUids,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class FeedPost(
    @DocumentId val id: String = "",
    val authorKey: String = "",
    val authorName: String = "",
    val authorUid: String = "",
    val caption: String = "",
    val location: String? = null,
    val imagePreset: String? = null,
    val imageBase64: String? = null,
    val likedBy: List<String> = emptyList(),
    val commentCount: Long = 0L,
    val memberUids: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "authorKey" to authorKey,
        "authorName" to authorName,
        "authorUid" to authorUid,
        "caption" to caption,
        "location" to location,
        "imagePreset" to imagePreset,
        "imageBase64" to imageBase64,
        "likedBy" to likedBy,
        "commentCount" to commentCount,
        "memberUids" to memberUids,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorKey: String = "",
    val authorName: String = "",
    val authorUid: String = "",
    val text: String = "",
    val memberUids: List<String> = emptyList(),
    val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "postId" to postId,
        "authorKey" to authorKey,
        "authorName" to authorName,
        "authorUid" to authorUid,
        "text" to text,
        "memberUids" to memberUids,
        "createdAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class StoryItem(
    @DocumentId val id: String = "",
    val authorKey: String = "",
    val authorName: String = "",
    val authorUid: String = "",
    val caption: String = "",
    val imagePreset: String? = null,
    val imageBase64: String? = null,
    val viewedBy: List<String> = emptyList(),
    val memberUids: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "authorKey" to authorKey,
        "authorName" to authorName,
        "authorUid" to authorUid,
        "caption" to caption,
        "imagePreset" to imagePreset,
        "imageBase64" to imageBase64,
        "viewedBy" to viewedBy,
        "memberUids" to memberUids,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

enum class ReelAccentStyle(val raw: String) {
    VIOLET_PULSE("violet_pulse"),
    BLUE_WAVE("blue_wave"),
    ROSE_TWILIGHT("rose_twilight");

    companion object {
        fun fromRaw(raw: String?): ReelAccentStyle =
            entries.firstOrNull { it.raw == raw } ?: VIOLET_PULSE
    }
}

@Keep
@IgnoreExtraProperties
data class ReelItem(
    @DocumentId val id: String = "",
    val authorKey: String = "",
    val authorName: String = "",
    val authorUid: String = "",
    val caption: String = "",
    val audioTitle: String = "Late Night Vibes • Us",
    val imagePreset: String? = null,
    val imageBase64: String? = null,
    val accentStyle: String = ReelAccentStyle.VIOLET_PULSE.raw,
    val likedBy: List<String> = emptyList(),
    val memberUids: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "authorKey" to authorKey,
        "authorName" to authorName,
        "authorUid" to authorUid,
        "caption" to caption,
        "audioTitle" to audioTitle,
        "imagePreset" to imagePreset,
        "imageBase64" to imageBase64,
        "accentStyle" to accentStyle,
        "likedBy" to likedBy,
        "memberUids" to memberUids,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

enum class MessageType(val raw: String) {
    TEXT("text"),
    SHARED_POST("shared_post"),
    HEART_BURST("heart_burst");

    companion object {
        fun fromRaw(raw: String?): MessageType =
            entries.firstOrNull { it.raw == raw } ?: TEXT
    }
}

@Keep
@IgnoreExtraProperties
data class DirectMessage(
    @DocumentId val id: String = "",
    val senderKey: String = "",
    val senderName: String = "",
    val senderUid: String = "",
    val text: String = "",
    val messageType: String = MessageType.TEXT.raw,
    val sharedPostId: String? = null,
    val sharedPostAuthor: String? = null,
    val sharedPostCaption: String? = null,
    val sharedPostPreset: String? = null,
    val sharedPostImageBase64: String? = null,
    val readBy: List<String> = emptyList(),
    val memberUids: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "senderKey" to senderKey,
        "senderName" to senderName,
        "senderUid" to senderUid,
        "text" to text,
        "messageType" to messageType,
        "sharedPostId" to sharedPostId,
        "sharedPostAuthor" to sharedPostAuthor,
        "sharedPostCaption" to sharedPostCaption,
        "sharedPostPreset" to sharedPostPreset,
        "sharedPostImageBase64" to sharedPostImageBase64,
        "readBy" to readBy,
        "memberUids" to memberUids,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}
