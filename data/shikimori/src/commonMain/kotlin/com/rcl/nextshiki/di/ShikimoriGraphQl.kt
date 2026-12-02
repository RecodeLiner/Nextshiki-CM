package com.rcl.nextshiki.di

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.SIMPLE
import io.ktor.client.request.accept
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject

internal class ShikimoriGraphQl(private val httpClient: HttpClient, baseUrl: String) {
    private val endpoint = "${baseUrl.trimEnd('/')}/api/graphql"
    val json = Json { ignoreUnknownKeys = true }
    private val logger = Logger.SIMPLE

    suspend fun <T> query(
        operation: String,
        document: String,
        variables: JsonObject = buildJsonObject {},
        locale: String? = null,
        read: (JsonObject) -> T?,
    ): T? = try {
        val response = withTimeoutOrNull(8_000) {
            val body = httpClient.post(endpoint) {
                if (locale != null) parameter("locale", locale)
                accept(ContentType.Application.Json)
                contentType(ContentType.Application.Json)
                setBody(Request(document, variables))
            }.bodyAsText()
            json.decodeFromString<Response>(body)
        }
        if (response == null) {
            logger.log("Shikimori GraphQL $operation: timed out")
        } else if (response.errors.isNotEmpty()) {
            logger.log("Shikimori GraphQL $operation: ${response.errors.size} GraphQL error(s)")
        }
        response?.data?.let(read)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: ResponseException) {
        logger.log("Shikimori GraphQL $operation: HTTP ${failure.response.status.value}")
        null
    } catch (failure: Exception) {
        logger.log("Shikimori GraphQL $operation: ${failure::class.simpleName}")
        null
    }

    @Serializable
    private data class Request(val query: String, val variables: JsonObject)

    @Serializable
    private data class Response(val data: JsonObject? = null, val errors: List<JsonObject> = emptyList())
}
