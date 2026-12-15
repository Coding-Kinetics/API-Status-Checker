package com.codingkinetics.apistatuschecker

import android.util.Log
import android.webkit.URLUtil.isValidUrl
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.net.URL

sealed interface PingState {
    data object Idle : PingState
    data object Loading : PingState
    data class Success(val code: Int, val timeMs: Long, val body: String) : PingState
    data class Failure(val message: String): PingState
}

private const val MAX_DISPLAY_CHARS = 15_000

class MainViewModel(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    private val _uiState = MutableStateFlow<PingState>(PingState.Idle)
    val uiState = _uiState.asStateFlow()

    fun ping(url: String) {
        viewModelScope.launch {
            Log.d("MainViewModel", "ping called with url: $url")
            _uiState.value = PingState.Loading
            try {
                if (url.isEmpty()) {
                    _uiState.value = PingState.Failure("Empty url. Try again.")
                    return@launch
                }

                val formattedUrl = normalizeAndValidateUrl(url)

                if (formattedUrl == null) {
                    _uiState.value = PingState.Failure("Invalid url: $url")
                    return@launch
                }

                connect(formattedUrl)
            } catch (e: Exception) {
                Log.e("MainViewModel", "Ping failed with exception", e)
                _uiState.value = PingState.Failure(e.localizedMessage ?: e.message ?: "Unknown Error")
            }
        }
    }

    suspend fun connect(url: String) {
        val start = System.currentTimeMillis()

        val (statusCode, body) = withContext(ioDispatcher) {
            Log.d("MainViewModel", "Opening connection to: $url")
            val connection = (URL(url).openConnection() as java.net.HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
                )
                setRequestProperty("Accept", "text/html, application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                setRequestProperty("Accept-Language", "en-US,en;q=0.9")
            }

            try {
                Log.d("MainViewModel", "Getting response code...")
                val code = connection.responseCode
                Log.d("MainViewModel", "Response code: $code")
                val stream = if (code in 200..299) connection.getInputStream() else connection.errorStream
                val text = stream?.bufferedReader()?.use { reader ->
                    CharArray(MAX_DISPLAY_CHARS).let { buf ->
                        val n = reader.read(buf)
                        if (n > 0) String(buf, 0, n) else ""
                    }
                } ?: "No response"
                code to text
            } finally {
                connection.disconnect()
            }
        }
        Log.d("MainViewModel", "Success! statusCode: $statusCode")
        _uiState.value = PingState.Success(
            statusCode,
            System.currentTimeMillis() - start,
            formatResponseBody(body),
        )
    }

    fun normalizeAndValidateUrl(rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null

        val formattedUrl = if (
            !trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
        ) {
            "https://$trimmed"
        } else {
            trimmed
        }

        return formattedUrl.takeIf { isValidUrl(it) }
    }

    private fun formatResponseBody(rawBody: String, indentSpaces: Int = 2): String {
        val trimmed = rawBody.trim()
        val formatted = try {
            when {
                trimmed.startsWith("{") -> JSONObject(trimmed).toString(indentSpaces)
                trimmed.startsWith("[") -> JSONArray(trimmed).toString(indentSpaces)
                else -> rawBody
            }
        } catch (e: JSONException) {
            Log.e("MainViewModel", "JSONException: ${e.localizedMessage}")
            rawBody
        }

        return if (formatted.length > MAX_DISPLAY_CHARS) {
            formatted.take(MAX_DISPLAY_CHARS) + "\n\n... [Truncated: showing first $MAX_DISPLAY_CHARS of ${formatted.length} chars] "
        } else {
            formatted
        }
    }
}
