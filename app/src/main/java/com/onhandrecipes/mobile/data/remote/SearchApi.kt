package com.onhandrecipes.mobile.data.remote

import com.onhandrecipes.mobile.data.model.ApiRecipe
import com.onhandrecipes.mobile.data.model.PantryItem
import com.onhandrecipes.mobile.data.model.SearchResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * The documented public endpoint: POST /api/recipes
 *
 *   { "type": "food", "cuisine": "all",
 *     "ingredients": [ { "name": "chicken", "quantity": "1", "unit": "kg" } ] }
 *
 * Returns `{ recipes: [...], searched: true }` on success, or `{ error: "..." }`.
 * The endpoint can legitimately answer 4xx (e.g. validation), so failures come
 * back as a typed result rather than an exception.
 */
class SearchApi {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true; explicitNulls = false }

    sealed interface Result {
        data class Ok(val recipes: List<ApiRecipe>) : Result
        data class Validation(val message: String) : Result
        data class Failure(val message: String) : Result
    }

    suspend fun search(type: String, cuisine: String, pantry: List<PantryItem>): Result =
        withContext(Dispatchers.IO) {
            val payload = buildJsonObject {
                put("type", type)
                put("cuisine", cuisine.ifBlank { "all" })
                put("ingredients", buildJsonArray {
                    pantry.filter { it.name.isNotBlank() }.take(20).forEach { item ->
                        add(buildJsonObject {
                            put("name", item.name.trim().take(60))
                            put("quantity", item.quantity.trim().take(20))
                            put("unit", item.unit.trim().take(20))
                        })
                    }
                })
                put("requestId", "android-" + System.currentTimeMillis())
            }

            val request = Request.Builder()
                .url(OnHandConfig.BASE_URL + "/api/recipes")
                .post(payload.toString().toRequestBody(JSON_MEDIA))
                .header("Accept", "application/json")
                .build()

            try {
                OnHandHttp.client.newCall(request).execute().use { response ->
                    val body = response.body.string()
                    if (response.isSuccessful) {
                        val parsed = json.decodeFromString(SearchResponse.serializer(), body)
                        Result.Ok(parsed.recipes)
                    } else {
                        val message = runCatching { errorMessage(body) }.getOrNull()
                        if (response.code in 400..499) {
                            Result.Validation(message ?: "The finder rejected that search (${response.code}).")
                        } else {
                            Result.Failure(message ?: "Search failed (${response.code}).")
                        }
                    }
                }
            } catch (t: Throwable) {
                Result.Failure(t.message ?: "Network unavailable.")
            }
        }

    private fun errorMessage(body: String): String? = runCatching {
        val obj = json.parseToJsonElement(body) as JsonObject
        val error = obj["error"] ?: obj["message"]
        (error as? JsonPrimitive)?.content
    }.getOrNull()

    private companion object {
        val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    }
}

/** Small helper kept for readability in tests. */
internal fun JsonArray.isEmptyJson(): Boolean = this.isEmpty()
