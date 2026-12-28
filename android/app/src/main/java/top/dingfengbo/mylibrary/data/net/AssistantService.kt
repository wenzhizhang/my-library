package top.dingfengbo.mylibrary.data.net

import retrofit2.http.Body
import retrofit2.http.POST
import top.dingfengbo.mylibrary.data.model.AssistantActionsRequestDto
import top.dingfengbo.mylibrary.data.model.AssistantActionsResponseDto
import top.dingfengbo.mylibrary.data.model.AssistantCommitRequestDto
import top.dingfengbo.mylibrary.data.model.AssistantCommitResponseDto
import top.dingfengbo.mylibrary.data.model.RagAnswerRequestDto
import top.dingfengbo.mylibrary.data.model.RagAnswerResponseDto

/**
 * Hand-written because the generated assistant models type `draft`, `candidates`, `stats` and
 * `book` as `Any`, which kotlinx.serialization cannot encode or decode.
 */
interface AssistantService {
    @POST("api/rag/answer")
    suspend fun answer(@Body request: RagAnswerRequestDto): RagAnswerResponseDto

    @POST("api/assistant/actions")
    suspend fun actions(@Body request: AssistantActionsRequestDto): AssistantActionsResponseDto

    @POST("api/assistant/commit")
    suspend fun commit(@Body request: AssistantCommitRequestDto): AssistantCommitResponseDto
}
