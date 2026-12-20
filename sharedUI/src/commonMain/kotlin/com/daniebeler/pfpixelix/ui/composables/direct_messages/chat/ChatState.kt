package com.daniebeler.pfpixelix.ui.composables.direct_messages.chat

import com.daniebeler.pfpixelix.domain.model.Chat

data class ChatState(
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasLoadedMessages: Boolean = false,
    val conversationId: String? = null,
    val chat: Chat? = null,
    val participantAccountId: String? = null,
    val page: Int = 1,
    val endReached: Boolean = false,
    val isRefreshing: Boolean = false,
    val error: String = "",
    val isHidden: Boolean = false,
    val isMuted: Boolean = false,
    val isHidingOrUnhiding: Boolean = false,
    val isMutingOrUnmuting: Boolean = false
)
