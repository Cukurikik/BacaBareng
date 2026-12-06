package com.bacabareng.app.data.track.hikka.dto

import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class HKOAuth(
    @SerialName("secret")
    val accessToken: String,
    val expiration: Long,
    val created: Long,
) {
    fun isExpired() = Clock.System.now().plus(5.minutes).epochSeconds >= expiration
}
