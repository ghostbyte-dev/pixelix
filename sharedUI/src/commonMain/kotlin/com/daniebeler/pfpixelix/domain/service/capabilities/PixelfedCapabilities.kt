package com.daniebeler.pfpixelix.domain.service.capabilities

val PixelfedCapabilities = Capabilities(
    general = GeneralCapabilities(
        supportsDMs = true,
        supportsDMRequests = true,
        supportsPushNotifications = false
    ),
    post = PostCapabilities(
        showCameraMetadata = false,
        showLikedBy = true,
        supportsMediaInComments = true
    ),
    profile = ProfileCapabilities(
        showCollectionsOwnProfile = true,
        showAdvancedMuteOptions = false,
        showRepostSettings = true,
        blockReason = false
    ),
    notification = NotificationCapabilities(
        supportsFollowRequestActions = true
    ),
    editProfile = EditProfileCapabilities(
        privateAccountToggle = true,
        manuallyAcceptNewFollowersToggle = false,
        includePostsInSearchEngineToggle = false,
        includeProfileInSearchEngineToggle = false,
        websiteField = true,
        headerImage = false,
        includeFields = false
    ),
    trending = TrendingCapabilities(
        supportsMultipleProfileTimeRanges = false,
        supportsMultipleHashtagTimeRanges = false,
        supportsAdvancedCategories = false
    ),
    newPost = NewPostCapabilities(
        supportsAdvancedMediaMetadata = false,
        includeDirectVisibility = false,
        showCountryDropdown = false,
        showLocationInputInGeneral = true,
        showLocationInputInImageTab = false,
        showMetadata = false,
        showCategoriesDropdown = false,
        supportLicenses = false,
        supportVideos = true
    )
)