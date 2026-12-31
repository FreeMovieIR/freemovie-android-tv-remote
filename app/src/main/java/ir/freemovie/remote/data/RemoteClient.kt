package ir.freemovie.remote.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Failure(val code: Int, val message: String) : ApiResult<Nothing>()
}

class RemoteClient {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    // Fast probe client so a disconnected/closed TV is detected quickly instead of hanging 12s.
    private val probeClient = client.newBuilder()
        .connectTimeout(2500, TimeUnit.MILLISECONDS)
        .readTimeout(3500, TimeUnit.MILLISECONDS)
        .writeTimeout(2500, TimeUnit.MILLISECONDS)
        .retryOnConnectionFailure(false)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun pair(host: String, port: Int, pin: String, deviceName: String): ApiResult<RemotePairResponse> =
        post(
            baseUrl = "http://$host:$port",
            path = "/api/v1/pair",
            token = null,
            bodyJson = json.encodeToString(RemotePairRequest(pin = pin.trim(), deviceName = deviceName)),
        ) { json.decodeFromString(it) }

    suspend fun fetchState(conn: SavedTvConnection): ApiResult<RemoteStateResponse> =
        get(conn.baseUrl, "/api/v1/state", conn.token, httpClient = probeClient) { json.decodeFromString(it) }

    suspend fun checkHealth(conn: SavedTvConnection): ApiResult<RemoteOkResponse> =
        get(conn.baseUrl, "/api/v1/health", conn.token, httpClient = probeClient) { json.decodeFromString(it) }

    suspend fun sendDpad(conn: SavedTvConnection, key: String): ApiResult<RemoteOkResponse> =
        post(conn.baseUrl, "/api/v1/dpad", conn.token, json.encodeToString(RemoteDpadRequest(key))) {
            json.decodeFromString(it)
        }

    suspend fun navigate(conn: SavedTvConnection, route: String): ApiResult<RemoteOkResponse> =
        post(conn.baseUrl, "/api/v1/navigate", conn.token, json.encodeToString(RemoteNavigateRequest(route))) {
            json.decodeFromString(it)
        }

    suspend fun sendText(
        conn: SavedTvConnection,
        text: String,
        submit: Boolean = true,
        keyAction: String? = null,
    ): ApiResult<RemoteOkResponse> =
        post(conn.baseUrl, "/api/v1/text", conn.token, json.encodeToString(RemoteTextRequest(text, submit, keyAction))) {
            json.decodeFromString(it)
        }

    suspend fun uploadSubtitle(
        conn: SavedTvConnection,
        name: String,
        content: String,
        slot: String = "primary",
    ): ApiResult<RemoteOkResponse> =
        post(conn.baseUrl, "/api/v1/subtitle", conn.token, json.encodeToString(RemoteSubtitleUploadRequest(name, content, slot))) {
            json.decodeFromString(it)
        }

    suspend fun sendPlayback(conn: SavedTvConnection, req: RemotePlaybackRequest): ApiResult<RemoteOkResponse> =
        post(conn.baseUrl, "/api/v1/playback", conn.token, json.encodeToString(req)) {
            json.decodeFromString(it)
        }

    suspend fun cast(conn: SavedTvConnection, req: RemoteCastRequest): ApiResult<RemoteOkResponse> =
        post(conn.baseUrl, "/api/v1/cast", conn.token, json.encodeToString(req)) {
            json.decodeFromString(it)
        }

    suspend fun modifyQueue(conn: SavedTvConnection, req: RemoteQueueModifyRequest): ApiResult<RemoteQueueResponse> =
        post(conn.baseUrl, "/api/v1/queue", conn.token, json.encodeToString(req)) {
            json.decodeFromString(it)
        }

    suspend fun fetchTrending(conn: SavedTvConnection): ApiResult<RemoteCatalogResponse> =
        get(conn.baseUrl, "/api/v1/catalog/trending", conn.token) { json.decodeFromString(it) }

    suspend fun searchCatalog(conn: SavedTvConnection, query: String): ApiResult<RemoteCatalogResponse> {
        val enc = URLEncoder.encode(query.trim(), "UTF-8")
        return get(conn.baseUrl, "/api/v1/catalog/search?q=$enc", conn.token) { json.decodeFromString(it) }
    }

    suspend fun fetchLinks(conn: SavedTvConnection, type: String, tmdbId: Int): ApiResult<RemoteLinksResponse> =
        get(conn.baseUrl, "/api/v1/catalog/links?type=$type&tmdbId=$tmdbId", conn.token) { json.decodeFromString(it) }

    suspend fun fetchApps(conn: SavedTvConnection): ApiResult<RemoteAppsResponse> =
        get(conn.baseUrl, "/api/v1/apps", conn.token) { json.decodeFromString(it) }

    suspend fun launchApp(conn: SavedTvConnection, packageName: String = "", deepLink: String = ""): ApiResult<RemoteOkResponse> =
        post(conn.baseUrl, "/api/v1/apps/launch", conn.token, json.encodeToString(RemoteAppLaunchRequest(packageName, deepLink))) {
            json.decodeFromString(it)
        }

    suspend fun fetchRawUrl(url: String): ApiResult<String> = withContext(Dispatchers.IO) {
        val req = Request.Builder().url(url).get().build()
        execute(req) { it }
    }

    private suspend fun <T> get(
        baseUrl: String,
        path: String,
        token: String?,
        httpClient: OkHttpClient = client,
        parser: (String) -> T,
    ): ApiResult<T> = withContext(Dispatchers.IO) {
        val reqBuilder = Request.Builder().url("$baseUrl$path").get()
        if (!token.isNullOrBlank()) reqBuilder.header("X-FM-Token", token)
        execute(reqBuilder.build(), httpClient, parser)
    }

    private suspend fun <T> post(
        baseUrl: String,
        path: String,
        token: String?,
        bodyJson: String,
        httpClient: OkHttpClient = client,
        parser: (String) -> T,
    ): ApiResult<T> = withContext(Dispatchers.IO) {
        val reqBuilder = Request.Builder()
            .url("$baseUrl$path")
            .post(bodyJson.toRequestBody(jsonMediaType))
        if (!token.isNullOrBlank()) reqBuilder.header("X-FM-Token", token)
        execute(reqBuilder.build(), httpClient, parser)
    }

    private fun <T> execute(
        request: Request,
        httpClient: OkHttpClient = client,
        parser: (String) -> T,
    ): ApiResult<T> {
        return try {
            httpClient.newCall(request).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    ApiResult.Failure(resp.code, text.ifBlank { "HTTP ${resp.code}" })
                } else {
                    ApiResult.Success(parser(text))
                }
            }
        } catch (t: Throwable) {
            ApiResult.Failure(-1, t.message ?: "network_error")
        }
    }
}
