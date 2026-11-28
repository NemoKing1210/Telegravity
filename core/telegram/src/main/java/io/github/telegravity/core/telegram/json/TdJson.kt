package io.github.telegravity.core.telegram.json

import io.github.telegravity.core.model.AppError
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/** Helpers for TDLib's untyped JSON protocol. Unknown fields and types are ignored. */
object TdJson {
    val format: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
    }

    fun parseObject(raw: String): JsonObject? =
        runCatching { format.parseToJsonElement(raw) as? JsonObject }.getOrNull()

    fun request(
        type: String,
        extra: String? = null,
        block: kotlinx.serialization.json.JsonObjectBuilder.() -> Unit = {}
    ): JsonObject = buildJsonObject {
        put("@type", type)
        if (extra != null) {
            put("@extra", extra)
        }
        block()
    }

    fun JsonObject.type(): String? = string("@type")
    fun JsonObject.extra(): String? = string("@extra")

    fun JsonObject.string(name: String): String? =
        this[name]?.let { runCatching { it.jsonPrimitive.contentOrNull }.getOrNull() }

    fun JsonObject.int(name: String): Int? = this[name]?.let { runCatching { it.jsonPrimitive.intOrNull }.getOrNull() }

    fun JsonObject.long(name: String): Long? =
        this[name]?.let { runCatching { it.jsonPrimitive.longOrNull }.getOrNull() }

    fun JsonObject.double(name: String): Double? =
        this[name]?.let { runCatching { it.jsonPrimitive.doubleOrNull }.getOrNull() }

    fun JsonObject.boolean(name: String): Boolean? =
        this[name]?.let { runCatching { it.jsonPrimitive.booleanOrNull }.getOrNull() }

    fun JsonObject.obj(name: String): JsonObject? = this[name]?.let { runCatching { it as? JsonObject }.getOrNull() }

    fun JsonObject.array(name: String): List<JsonElement>? =
        this[name]?.let { runCatching { it.jsonArray.toList() }.getOrNull() }

    fun JsonObject.objects(name: String): List<JsonObject> =
        array(name).orEmpty().mapNotNull { runCatching { it as? JsonObject }.getOrNull() }

    fun JsonObject.toAppErrorOrNull(): AppError? {
        if (type() != "error") {
            return null
        }
        val code = int("code") ?: UNKNOWN_CODE
        val message = string("message") ?: "Unknown TDLib error"
        return code.toAppError(message)
    }

    fun errorObject(code: Int, message: String): JsonObject = buildJsonObject {
        put("@type", "error")
        put("code", code)
        put("message", message)
    }

    fun extraPrimitive(extra: String): JsonElement = JsonPrimitive(extra)

    private fun Int.toAppError(message: String): AppError = when {
        this == FLOOD_WAIT -> AppError.RateLimit(
            retryAfterSeconds = retryAfterSeconds(message),
            message = message
        )
        this == BAD_REQUEST -> AppError.InvalidInput(message)
        this == UNAUTHORIZED -> AppError.Authentication(this, message)
        this == NOT_FOUND -> AppError.NotFound(message)
        this == NOT_ACCEPTABLE -> AppError.Unsupported(message)
        this in 500..599 -> AppError.Network(message)
        else -> AppError.Unknown(this, message)
    }

    private fun retryAfterSeconds(message: String): Int =
        RETRY_AFTER.find(message)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: DEFAULT_RETRY_SECONDS

    private const val FLOOD_WAIT = 420
    private const val BAD_REQUEST = 400
    private const val UNAUTHORIZED = 401
    private const val NOT_FOUND = 404
    private const val NOT_ACCEPTABLE = 406
    private const val UNKNOWN_CODE = -1
    private const val DEFAULT_RETRY_SECONDS = 5
    private val RETRY_AFTER = Regex("retry after (\\d+)", RegexOption.IGNORE_CASE)
}
