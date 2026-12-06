package com.bacabareng.app.data.track.shikimori

import com.bacabareng.app.BuildConfig
import com.bacabareng.app.data.track.shikimori.dto.SMOAuth
import com.bacabareng.app.network.parseAs
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.Response

class ShikimoriInterceptor(
    private val shikimori: Shikimori,
    private val json: Json,
) : Interceptor {

    /**
     * OAuth object used for authenticated requests.
     */
    @Volatile
    private var oauth: SMOAuth? = shikimori.restoreToken()

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        var currAuth = oauth ?: throw Exception("Not authenticated with Shikimori")

        // Refresh access token if expired, once for all the requests that found it expired.
        if (currAuth.isExpired()) {
            currAuth = synchronized(this) {
                val latest = oauth ?: throw Exception("Not authenticated with Shikimori")
                if (!latest.isExpired()) return@synchronized latest

                val response = chain.proceed(ShikimoriApi.refreshTokenRequest(latest.refreshToken!!))
                if (response.isSuccessful) {
                    with(json) { response.parseAs<SMOAuth>() }.also(::newAuth)
                } else {
                    response.close()
                    latest
                }
            }
        }
        // Add the authorization header to the original request.
        val authRequest = originalRequest.newBuilder()
            .addHeader("Authorization", "Bearer ${currAuth.accessToken}")
            .header("User-Agent", "Bacabareng v${BuildConfig.VERSION_NAME} (${BuildConfig.APPLICATION_ID})")
            .build()

        return chain.proceed(authRequest)
    }

    fun newAuth(oauth: SMOAuth?) {
        this.oauth = oauth
        shikimori.saveToken(oauth)
    }
}
