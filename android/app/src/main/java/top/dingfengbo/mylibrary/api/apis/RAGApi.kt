package top.dingfengbo.mylibrary.api.apis

import top.dingfengbo.mylibrary.api.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import top.dingfengbo.mylibrary.api.models.RagAnswerRequest
import top.dingfengbo.mylibrary.api.models.RagAnswerResponse
import top.dingfengbo.mylibrary.api.models.RagReindexResponse
import top.dingfengbo.mylibrary.api.models.RagSearchRequest
import top.dingfengbo.mylibrary.api.models.RagSearchResponse
import top.dingfengbo.mylibrary.api.models.RagStatusResponse
import top.dingfengbo.mylibrary.api.models.RagSummarizeResponse

interface RAGApi {
    /**
     * POST api/rag/answer
     * Answer a question strictly from the caller&#39;s library
     * Narrows retrieval before generating: an exact title match answers from that work only, otherwise just the top score cluster (&gt;&#x3D; 70% of the best hit, at most 5 books) is kept. The model must cite &#x60;[book_id&#x3D;N]&#x60;; an answer without a citation inside the candidate set, or the model&#39;s &#x60;NONE&#x60;, returns &#x60;no_answer&#x3D;true&#x60; with an empty source list instead of a guess. Requires &#x60;DEEPSEEK_API_KEY&#x60;; otherwise 503. 
     * Responses:
     *  - 200: Grounded answer or a no-answer result
     *  - 503: Answer model not configured or unreachable
     *
     * @param ragAnswerRequest 
     * @return [RagAnswerResponse]
     */
    @POST("api/rag/answer")
    suspend fun apiRagAnswerPost(@Body ragAnswerRequest: RagAnswerRequest): RagAnswerResponse

    /**
     * POST api/rag/reindex
     * Trigger a background reindex of the caller&#39;s database
     * Reports index size, model availability and reindex progress, plus the embedding fingerprint the stored vectors were built with (&#x60;index_model&#x60;) and whether it matches the running model (&#x60;index_model_matches&#x60;).  Requires a Bearer token. The job reindexes the caller&#39;s own user database, not a shared hardcoded file.  By default this is a full rebuild. With &#x60;incremental&#x3D;true&#x60;, only books missing from the index, books whose summary was regenerated, and books whose summary is still pending are processed.  Returns immediately; poll GET /api/rag/status for progress. Always answers 200, even when a reindex for that database is already running. 
     * Responses:
     *  - 200: Reindex trigger result
     *
     * @param incremental Only process new or pending books (optional, default to false)
     * @return [RagReindexResponse]
     */
    @POST("api/rag/reindex")
    suspend fun apiRagReindexPost(@Query("incremental") incremental: kotlin.Boolean? = false): RagReindexResponse

    /**
     * POST api/rag/search
     * Semantic book search (RAG)
     * 
     * Responses:
     *  - 200: Search results
     *
     * @param ragSearchRequest 
     * @return [RagSearchResponse]
     */
    @POST("api/rag/search")
    suspend fun apiRagSearchPost(@Body ragSearchRequest: RagSearchRequest): RagSearchResponse

    /**
     * GET api/rag/status
     * Get RAG indexing status
     * 
     * Responses:
     *  - 200: RAG status
     *
     * @return [RagStatusResponse]
     */
    @GET("api/rag/status")
    suspend fun apiRagStatusGet(): RagStatusResponse

    /**
     * POST api/rag/summarize/{book_id}
     * Generate and persist one book&#39;s summary
     * Generates a summary outside the full reindex. Existing summaries are returned as-is unless &#x60;force&#x3D;true&#x60;. An introduction shorter than MIN_SUMMARY_INTRODUCTION_CHARS (400 characters) is embedded as-is and is not summarized unless &#x60;force&#x3D;true&#x60;; the summary itself is capped to what the 512-token window leaves after the title/author/tag header. Without &#x60;DEEPSEEK_API_KEY&#x60; the local extractive fallback is used. A configured key that fails returns 502 and leaves the stored summary unchanged. 
     * Responses:
     *  - 200: Generated or existing summary
     *  - 400: Book has no introduction, or it is shorter than 400 characters and force is not set
     *  - 404: Book not found
     *  - 502: DeepSeek failed; stored summary was left unchanged
     *
     * @param bookId 
     * @param force Regenerate even when the book already has a summary, or when the introduction is too short to summarize by default (optional, default to false)
     * @return [RagSummarizeResponse]
     */
    @POST("api/rag/summarize/{book_id}")
    suspend fun apiRagSummarizeBookIdPost(@Path("book_id") bookId: kotlin.Int, @Query("force") force: kotlin.Boolean? = false): RagSummarizeResponse

}
