package com.daniebeler.pfpixelix.domain.service.platform

expect object PlatformFeatures {
    val notificationWidgets: Boolean
    val inAppBrowser: Boolean
    val downloadToGallery: Boolean
    val customAppIcon: Boolean
    val addCollection: Boolean
    val supportsDynamicColors: Boolean
    val supportsSponsorship: Boolean
    val supportsTipJar: Boolean
    val supportsPullToRefresh: Boolean
    val pushDistributorSelector: Boolean
    val supportsPushNotifications: Boolean
}