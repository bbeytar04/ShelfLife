
package com.berra.shelflife.network

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.berra.shelflife.BuildConfig
import com.berra.shelflife.config.SupabaseConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object SupabaseImageService {

    private const val MAX_IMAGE_SIZE = 2 * 1024 * 1024

    private suspend fun sendRequest(
        action: String,
        parameters: JSONObject
    ): JSONObject = withContext(Dispatchers.IO) {

        val firebaseToken = SupabaseConfig.getFirebaseIdToken()

        val endpoint =
            "${BuildConfig.SUPABASE_URL.trimEnd('/')}/functions/v1/product-image-service"

        val connection =
            URL(endpoint).openConnection() as HttpURLConnection

        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 15000
            connection.readTimeout = 30000
            connection.doOutput = true

            connection.setRequestProperty(
                "Content-Type",
                "application/json"
            )

            connection.setRequestProperty(
                "Authorization",
                "Bearer $firebaseToken"
            )

            connection.setRequestProperty(
                "apikey",
                BuildConfig.SUPABASE_PUBLISHABLE_KEY
            )

            parameters.put("action", action)

            connection.outputStream.use { stream ->
                stream.write(
                    parameters.toString()
                        .toByteArray(Charsets.UTF_8)
                )
            }

            val statusCode = connection.responseCode

            val responseText = (
                    if (statusCode in 200..299) {
                        connection.inputStream
                    } else {
                        connection.errorStream
                    }
                    )?.bufferedReader()?.use {
                    it.readText()
                } ?: ""

            val response = try {
                JSONObject(responseText)
            } catch (_: Exception) {
                JSONObject()
            }

            if (statusCode !in 200..299) {
                throw IllegalStateException(
                    response.optString(
                        "error",
                        "Sunucu hatası: HTTP $statusCode"
                    )
                )
            }

            response
        } finally {
            connection.disconnect()
        }
    }

    suspend fun uploadImage(
        context: Context,
        productId: String,
        imageUri: Uri
    ): String = withContext(Dispatchers.IO) {

        val mimeType = when (
            context.contentResolver.getType(imageUri)
        ) {
            "image/jpeg" -> "image/jpeg"
            "image/png" -> "image/png"
            "image/webp" -> "image/webp"
            else -> throw IllegalArgumentException(
                "Yalnızca JPG, PNG ve WEBP fotoğraflar destekleniyor"
            )
        }

        val imageBytes =
            context.contentResolver.openInputStream(imageUri)
                ?.use { input ->
                    val bytes = input.readBytes()

                    if (bytes.size > MAX_IMAGE_SIZE) {
                        throw IllegalArgumentException(
                            "Fotoğraf en fazla 2 MB olabilir"
                        )
                    }

                    if (bytes.size > MAX_IMAGE_SIZE) {
                        throw IllegalArgumentException(
                            "Fotoğraf en fazla 2 MB olabilir"
                        )
                    }

                    bytes
                }
                ?: throw IllegalStateException(
                    "Fotoğraf okunamadı"
                )

        if (imageBytes.isEmpty()) {
            throw IllegalArgumentException(
                "Boş fotoğraf yüklenemez"
            )
        }

        val base64Image = Base64.encodeToString(
            imageBytes,
            Base64.NO_WRAP
        )

        val parameters = JSONObject().apply {
            put("productId", productId)
            put("imageBase64", base64Image)
            put("mimeType", mimeType)
        }

        val response = sendRequest(
            action = "upload",
            parameters = parameters
        )

        response.getString("path")
    }

    suspend fun getImageUrl(
        imagePath: String
    ): String {

        val parameters = JSONObject().apply {
            put("path", imagePath)
        }

        val response = sendRequest(
            action = "view",
            parameters = parameters
        )

        return response.getString("url")
    }

    suspend fun deleteImage(
        imagePath: String
    ) {
        val parameters = JSONObject().apply {
            put("path", imagePath)
        }

        sendRequest(
            action = "delete",
            parameters = parameters
        )
    }
}
