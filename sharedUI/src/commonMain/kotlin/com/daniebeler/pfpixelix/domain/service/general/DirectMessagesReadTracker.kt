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

    suspend fun markRead(conversationId: String) {
        _readConversations.emit(conversationId)
    }
}
