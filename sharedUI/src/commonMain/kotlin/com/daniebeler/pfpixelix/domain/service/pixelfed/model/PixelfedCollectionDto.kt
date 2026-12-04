package com.daniebeler.pfpixelix.domain.service.pixelfed.model

import com.daniebeler.pfpixelix.domain.model.Collection
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PixelfedCollectionDto(
    @SerialName("id") val id: String,
    @SerialName("visibility") val visibility: String = "public",
    @SerialName("title") val title: String = "",
    @SerialName("description") val description: String = "",
    @SerialName("thumb") val thumb: String? = null,
    @SerialName("thumbnail") val thumbnailObject: PixelfedCollectionThumbnailDto? = null,
    @SerialName("post_count") val postCount: Int = 0,
    @SerialName("username") val username: String? = null,
    @SerialName("account") val account: PixelfedAccountDto? = null,
    @SerialName("url") val url: String = "",
    @SerialName("sort") val sort: String? = null,
    @SerialName("sensitive") val sensitive: Boolean? = null,
    @SerialName("rejected") val rejected: List<PixelfedCollectionRejectedItemDto>? = null
)

@Serializable
data class PixelfedCollectionThumbnailDto(
    @SerialName("status_id") val statusId: String? = null,
    @SerialName("type") val type: String? = null,
    @SerialName("url") val url: String? = null,
    @SerialName("preview_url") val previewUrl: String? = null,
    @SerialName("blurhash") val blurhash: String? = null
)

@Serializable
data class PixelfedCollectionRejectedItemDto(
    @SerialName("status_id") val statusId: String? = null,
    @SerialName("error") val error: String? = null
)

@Serializable
data class PixelfedDeleteCollectionResponseDto(
    @SerialName("id") val id: String,
    @SerialName("deleted") val deleted: Boolean
)

fun PixelfedCollectionDto.toDomain(): Collection {
    return Collection(
        id = this.id,
        visibility = this.visibility,
        title = this.title,
        description = this.description,
        thumbnail = this.thumb ?: this.thumbnailObject?.previewUrl ?: this.thumbnailObject?.url ?: "",
        postCount = this.postCount,
        username = this.username ?: this.account?.username ?: "",
        url = this.url
    )
}
