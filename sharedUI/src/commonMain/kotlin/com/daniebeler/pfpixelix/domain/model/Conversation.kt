package com.daniebeler.pfpixelix.domain.model

data class Conversation(
    val id: String,
    val unread: Boolean,
    val accounts: List<Account>,
    val lastPost: Post?
)