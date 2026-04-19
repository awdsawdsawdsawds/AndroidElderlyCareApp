package com.example.myapplication.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

class ApiClient(
    private val baseUrl: String = ApiConfig.BASE_URL
) {
    suspend fun get(path: String, token: String? = null): Any? = request("GET", path, token, null)

    suspend fun post(path: String, token: String? = null, body: JSONObject? = null): Any? =
        request("POST", path, token, body)

    suspend fun put(path: String, token: String? = null, body: JSONObject? = null): Any? =
        request("PUT", path, token, body)

    private suspend fun request(
        method: String,
        path: String,
        token: String?,
        body: JSONObject?
    ): Any? = withContext(Dispatchers.IO) {
        val normalizedPath = if (path.startsWith("/")) path else "/$path"
        val connection = (URL(baseUrl + normalizedPath).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/json")
            if (token != null) {
                setRequestProperty("Authorization", "Bearer $token")
            }
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }

        try {
            if (body != null) {
                OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(body.toString())
                    writer.flush()
                }
            }

            val stream = if (connection.responseCode in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream ?: connection.inputStream
            }

            val responseText = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                buildString {
                    var line = reader.readLine()
                    while (line != null) {
                        append(line)
                        line = reader.readLine()
                    }
                }
            }

            val bodyJson = JSONObject(responseText)
            val code = bodyJson.optInt("code", -1)
            if (code != 0) {
                throw IllegalStateException(bodyJson.optString("message", "请求失败"))
            }

            val data = bodyJson.opt("data")
            if (data == JSONObject.NULL) null else data
        } finally {
            connection.disconnect()
        }
    }
}
