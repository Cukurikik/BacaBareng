package bacabareng.data.provider

import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody

/** Counts calls and records paths, then answers from [handler]. No real network. */
internal class CannedInterceptor(private val handler: (Request) -> Response) : Interceptor {
    var calls = 0
        private set

    val requests = mutableListOf<Request>()

    override fun intercept(chain: Interceptor.Chain): Response {
        calls++
        requests += chain.request()
        return handler(chain.request())
    }
}

/** A canned HTTP response for [request]. */
internal fun Request.testResponse(
    code: Int,
    body: String,
    headers: Map<String, String> = emptyMap(),
): Response {
    val builder = Response.Builder()
        .request(this)
        .protocol(Protocol.HTTP_1_1)
        .code(code)
        .message("test")
    headers.forEach { (name, value) -> builder.header(name, value) }
    return builder.body(body.toResponseBody("application/json".toMediaType())).build()
}
