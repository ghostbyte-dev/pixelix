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

    suspend fun markRead(conversationId: String) {
        _readConversations.emit(conversationId)
    }

    suspend fun markAccepted(conversationId: String) {
        _acceptedConversations.emit(conversationId)
    }
}
