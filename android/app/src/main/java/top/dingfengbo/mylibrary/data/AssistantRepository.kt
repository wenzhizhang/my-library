package top.dingfengbo.mylibrary.data

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import retrofit2.HttpException
import top.dingfengbo.mylibrary.data.model.AssistantActionsRequestDto
import top.dingfengbo.mylibrary.data.model.AssistantActionsResponseDto
import top.dingfengbo.mylibrary.data.model.AssistantBookRef
import top.dingfengbo.mylibrary.data.model.AssistantCommitOutcome
import top.dingfengbo.mylibrary.data.model.AssistantCommitRequestDto
import top.dingfengbo.mylibrary.data.model.RagAnswerRequestDto
import top.dingfengbo.mylibrary.data.model.RagAnswerResponseDto
import top.dingfengbo.mylibrary.data.model.parseBookRef
import top.dingfengbo.mylibrary.data.net.ApiErrors
import top.dingfengbo.mylibrary.data.net.AssistantService

class AssistantRepository(private val service: AssistantService) {

    suspend fun answer(request: RagAnswerRequestDto): Result<RagAnswerResponseDto> =
        ApiErrors.call { service.answer(request) }

    suspend fun actions(request: AssistantActionsRequestDto): Result<AssistantActionsResponseDto> =
        ApiErrors.call { service.actions(request) }

    /**
     * Commit maps its two 409 shapes into results instead of failures: a stale update can be
     * rebuilt into a fresh draft, and a duplicate ISBN carries the existing book.
     */
    suspend fun commit(draft: JsonObject, duplicateChoice: String? = null): Result<AssistantCommitOutcome> =
        try {
            val response =
                service.commit(AssistantCommitRequestDto(draft = draft, duplicateChoice = duplicateChoice))
            val status = response.status.orEmpty().ifBlank { "created" }
            Result.success(AssistantCommitOutcome.Committed(status, response.bookId))
        } catch (throwable: Throwable) {
            if (throwable is CancellationException) throw throwable
            val conflict = (throwable as? HttpException)?.takeIf { it.code() == 409 }?.let { parseConflict(it) }
            when {
                conflict?.existing != null ->
                    Result.success(
                        AssistantCommitOutcome.DuplicateIsbn(conflict.message, conflict.existing)
                    )
                conflict != null ->
                    Result.success(AssistantCommitOutcome.Stale(conflict.message))
                else -> Result.failure(ApiErrors.map(throwable))
            }
        }

    private data class ConflictDetail(
        val message: String?,
        val existing: AssistantBookRef?,
    )

    private fun parseConflict(exception: HttpException): ConflictDetail {
        val body =
            runCatching { exception.response()?.errorBody()?.string() }.getOrNull().orEmpty()
        if (body.isBlank()) return ConflictDetail(null, null)
        return runCatching {
            val root = json.parseToJsonElement(body).jsonObject
            when (val detail = root["detail"]) {
                is JsonObject ->
                    ConflictDetail(
                        message = (detail["message"] as? JsonPrimitive)?.contentOrNull,
                        existing = (detail["existing"] as? JsonObject)?.let { parseBookRef(it) },
                    )
                is JsonPrimitive -> ConflictDetail(detail.contentOrNull, null)
                else -> ConflictDetail(null, null)
            }
        }.getOrDefault(ConflictDetail(null, null))
    }

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}
