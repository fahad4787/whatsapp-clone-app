package com.aivora.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MediaUploadResultDto(
    @SerialName("key") val key: String? = null,
    @SerialName("url") val url: String? = null,
    @SerialName("mime") val mime: String? = null,
    @SerialName("size") val size: Int = 0,
)
