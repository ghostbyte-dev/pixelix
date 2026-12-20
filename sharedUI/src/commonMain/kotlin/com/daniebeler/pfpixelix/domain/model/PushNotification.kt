package com.daniebeler.pfpixelix.domain.model

data class PushNotification(
    val title: String,
    val body: String,
    val icon: String? = null
)
