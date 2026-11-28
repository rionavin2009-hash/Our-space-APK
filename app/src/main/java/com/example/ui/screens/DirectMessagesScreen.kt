package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CoupleUser
import com.example.model.DirectMessage
import com.example.model.MessageType
import com.example.model.UserProfile
import com.example.ui.components.UsAvatar
import com.example.ui.components.UsPhotoImage
import com.example.ui.components.formatChatTime
import com.example.ui.theme.UsBrandGradient
import com.example.ui.theme.UsPurple
import com.example.ui.theme.UsReceivedBubbleDark
import com.example.ui.theme.UsReceivedBubbleLight
import com.example.ui.theme.UsRoseAccent
import com.example.ui.theme.UsSentBubbleGradient
import com.example.viewmodel.UiState

@Composable
fun DirectMessagesScreen(
    activeUser: CoupleUser,
    isDarkTheme: Boolean,
    profiles: List<UserProfile>,
    messagesState: UiState<List<DirectMessage>>,
    onSendMessage: (String) -> Unit,
    onSendHeartBurst: () -> Unit,
    onMarkRead: (List<DirectMessage>) -> Unit,
    onOpenPartnerProfile: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val partner = activeUser.partner
    val profileByKey = remember(profiles) { profiles.associateBy { it.profileKey } }
    val partnerProfile = profileByKey[partner.key]
    var draftText by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()

    // Automatically mark incoming messages as read for real-time read receipts
    LaunchedEffect(messages) {
        if (messages.any { activeUser.key !in it.readBy }) {
            onMarkRead(messages)
        }
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val lastSentIndex = remember(messages, activeUser.key) {
        messages.indexOfLast { it.senderKey == activeUser.key }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Polished Gradient Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("dm_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back"
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenPartnerProfile)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UsAvatar(
                        profile = partnerProfile,
                        userKey = partner.key,
                        size = 42.dp,
                        showStoryRing = true,
                        hasUnviewedStory = true
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = partner.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF34D399))
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Private Chat • ${partner.handle}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onSendHeartBurst,
                    modifier = Modifier.testTag("dm_heart_burst_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = "Send purple heart",
                        tint = UsRoseAccent
                    )
                }
            }
        }

        // Message stream
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (messagesState) {
                is UiState.Loading -> {
                    CircularProgressIndicator(
                        color = UsPurple,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                is UiState.Error -> {
                    Text(
                        text = messagesState.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.Center).padding(24.dp)
                    )
                }

                is UiState.Success -> {
                    if (messages.isEmpty()) {
                        Column(
                            modifier = Modifier.align(Alignment.Center).padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = null,
                                tint = UsPurple,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Say hi to ${partner.displayName} 💜",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Every message here syncs instantly between you two.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(
                                items = messages,
                                key = { _, msg -> msg.id.ifBlank { msg.hashCode().toString() } }
                            ) { index, message ->
                                val isMine = message.senderKey == activeUser.key
                                val isReadByPartner = partner.key in message.readBy
                                val showReceipt = isMine && index == lastSentIndex

                                ChatBubbleRow(
                                    message = message,
                                    isMine = isMine,
                                    isDarkTheme = isDarkTheme,
                                    partnerName = partner.displayName,
                                    isReadByPartner = isReadByPartner,
                                    showReadReceipt = showReceipt
                                )
                            }
                        }
                    }
                }
            }
        }

        // Input Composer
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    placeholder = { Text("Message ${partner.displayName}...") },
                    maxLines = 4,
                    shape = RoundedCornerShape(26.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (draftText.isNotBlank()) {
                                onSendMessage(draftText)
                                draftText = ""
                            }
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = UsPurple,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dm_message_input")
                )

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = {
                        if (draftText.isNotBlank()) {
                            onSendMessage(draftText)
                            draftText = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(UsBrandGradient)
                        .testTag("dm_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send message",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleRow(
    message: DirectMessage,
    isMine: Boolean,
    isDarkTheme: Boolean,
    partnerName: String,
    isReadByPartner: Boolean,
    showReadReceipt: Boolean
) {
    val msgType = MessageType.fromRaw(message.messageType)
    val receivedBrush = if (isDarkTheme || isSystemInDarkTheme()) {
        UsReceivedBubbleDark
    } else {
        UsReceivedBubbleLight
    }
    val bubbleBrush: Brush = if (isMine) UsSentBubbleGradient else receivedBrush
    val bubbleShape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = if (isMine) 20.dp else 6.dp,
        bottomEnd = if (isMine) 6.dp else 20.dp
    )
    val textColor = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        when (msgType) {
            MessageType.HEART_BURST -> {
                Column(horizontalAlignment = if (isMine) Alignment.End else Alignment.Start) {
                    Text(text = "💜", fontSize = 38.sp)
                    Text(
                        text = formatChatTime(message.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            MessageType.SHARED_POST -> {
                Box(
                    modifier = Modifier
                        .widthIn(max = 270.dp)
                        .clip(bubbleShape)
                        .background(bubbleBrush)
                        .padding(10.dp)
                ) {
                    Column {
                        Text(
                            text = "Shared post by ${message.sharedPostAuthor ?: "Us"}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = textColor.copy(alpha = 0.9f)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        UsPhotoImage(
                            imageBase64 = message.sharedPostImageBase64,
                            imagePreset = message.sharedPostPreset,
                            contentDescription = message.sharedPostCaption ?: "Shared post",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(155.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        if (!message.sharedPostCaption.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = message.sharedPostCaption,
                                style = MaterialTheme.typography.bodyMedium,
                                color = textColor,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatChatTime(message.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = textColor.copy(alpha = 0.72f),
                            modifier = Modifier.align(Alignment.End)
                        )
                    }
                }
            }

            MessageType.TEXT -> {
                Box(
                    modifier = Modifier
                        .widthIn(max = 285.dp)
                        .clip(bubbleShape)
                        .background(bubbleBrush)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Column {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = textColor
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = formatChatTime(message.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = textColor.copy(alpha = 0.74f),
                            modifier = Modifier.align(Alignment.End)
                        )
                    }
                }
            }
        }

        if (showReadReceipt) {
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.DoneAll,
                    contentDescription = null,
                    tint = if (isReadByPartner) UsPurple else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (isReadByPartner) "Seen by $partnerName 💜" else "Delivered",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isReadByPartner) UsPurple else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
