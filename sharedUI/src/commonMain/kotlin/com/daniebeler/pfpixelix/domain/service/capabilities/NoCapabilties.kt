package com.daniebeler.pfpixelix.domain.service.capabilities

val NoCapabilities = Capabilities(
    general = GeneralCapabilities(
        supportsDMs = false,
        supportsDMRequests = false,
        supportsPushNotifications = false
    ), post = PostCapabilities(
        showCameraMetadata = false, showLikedBy = false, supportsMediaInComments = false
    ), profile = ProfileCapabilities(
        showCollectionsOwnProfile = false,
        showAdvancedMuteOptions = false,
        showRepostSettings = false,
        blockReason = false
    ), notification = NotificationCapabilities(
        supportsFollowRequestActions = false
    ), editProfile = EditProfileCapabilities(
        privateAccountToggle = false,
        manuallyAcceptNewFollowersToggle = false,
        includePostsInSearchEngineToggle = false,
        includeProfileInSearchEngineToggle = false,
        websiteField = false,
        headerImage = false,
        includeFields = false
    ), trending = TrendingCapabilities(
        supportsMultipleProfileTimeRanges = false,
        supportsMultipleHashtagTimeRanges = false,
        supportsAdvancedCategories = false
    ), newPost = NewPostCapabilities(
        supportsAdvancedMediaMetadata = false,
        includeDirectVisibility = false,
        showCountryDropdown = false,
        showLocationInputInGeneral = false,
        showLocationInputInImageTab = false,
        showMetadata = false,
        showCategoriesDropdown = false,
        supportLicenses = false,
        supportVideos = false
    )
)