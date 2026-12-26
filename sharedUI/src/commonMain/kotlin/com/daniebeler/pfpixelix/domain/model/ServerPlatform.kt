package com.daniebeler.pfpixelix.domain.model

/** Software a fediverse server runs on. The [key] identifies it in `files/servers.json`. */
enum class ServerPlatform(val key: String) {
    MASTODON("mastodon"),
    PIXELFED("pixelfed"),
    VERNISSAGE("vernissage"),
    LEMMY("lemmy"),
    LOOPS("loops"),
    MISSKEY("misskey"),
    PEERTUBE("peertube")
}
