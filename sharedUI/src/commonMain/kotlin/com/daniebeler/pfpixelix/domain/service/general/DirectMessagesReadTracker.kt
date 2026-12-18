package com.daniebeler.pfpixelix.domain.service.general

import com.daniebeler.pfpixelix.di.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

@Inject
@SingleIn(AppScope::class)
class DirectMessagesReadTracker {
    private val _readConversations = MutableSharedFlow<String>(replay = 64, extraBufferCapacity = 64)
    val readConversations: Flow<String> = _readConversations.asSharedFlow()

    private val _acceptedConversations = MutableSharedFlow<String>(replay = 16, extraBufferCapacity = 64)
    val acceptedConversations: Flow<String> = _acceptedConversations.asSharedFlow()

    private val _hiddenConversations = MutableSharedFlow<String>(replay = 16, extraBufferCapacity = 64)
    val hiddenConversations: Flow<String> = _hiddenConversations.asSharedFlow()

    private val _unhiddenConversations = MutableSharedFlow<String>(replay = 16, extraBufferCapacity = 64)
    val unhiddenConversations: Flow<String> = _unhiddenConversations.asSharedFlow()

    private val _mutedConversations = MutableSharedFlow<Pair<String, Boolean>>(replay = 16, extraBufferCapacity = 64)
    val mutedConversations: Flow<Pair<String, Boolean>> = _mutedConversations.asSharedFlow()

    suspend fun markRead(conversationId: String) {
        _readConversations.emit(conversationId)
    }

    suspend fun markAccepted(conversationId: String) {
        _acceptedConversations.emit(conversationId)
    }

    suspend fun markHidden(conversationId: String) {
        _hiddenConversations.emit(conversationId)
    }

    suspend fun markUnhidden(conversationId: String) {
        _unhiddenConversations.emit(conversationId)
    }

    suspend fun markMuted(conversationId: String, isMuted: Boolean) {
        _mutedConversations.emit(Pair(conversationId, isMuted))
    }
}
