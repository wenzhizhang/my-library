package top.dingfengbo.mylibrary.api.apis

import top.dingfengbo.mylibrary.api.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import top.dingfengbo.mylibrary.api.models.ApiAssistantActionsPost200Response
import top.dingfengbo.mylibrary.api.models.ApiAssistantActionsPostRequest
import top.dingfengbo.mylibrary.api.models.ApiAssistantCommitPost200Response
import top.dingfengbo.mylibrary.api.models.ApiAssistantCommitPostRequest

interface AssistantApi {
    /**
     * POST api/assistant/actions
     * Build a book draft, revise it, or find an edit target
     * Does not write to the library. &#x60;action&#x60; may be &#x60;edit_book&#x60;, &#x60;refresh_draft&#x60; or &#x60;fill_missing&#x60;; otherwise &#x60;message&#x60; + &#x60;draft&#x60; are classified as create/edit/revise. 
     * Responses:
     *  - 200: Draft, candidates or intent dialog
     *
     * @param apiAssistantActionsPostRequest 
     * @return [ApiAssistantActionsPost200Response]
     */
    @POST("api/assistant/actions")
    suspend fun apiAssistantActionsPost(@Body apiAssistantActionsPostRequest: ApiAssistantActionsPostRequest): ApiAssistantActionsPost200Response

    /**
     * POST api/assistant/commit
     * Create or update a book after the user confirms the draft
     * 
     * Responses:
     *  - 200: Created/updated/abandoned book
     *
     * @param apiAssistantCommitPostRequest 
     * @return [ApiAssistantCommitPost200Response]
     */
    @POST("api/assistant/commit")
    suspend fun apiAssistantCommitPost(@Body apiAssistantCommitPostRequest: ApiAssistantCommitPostRequest): ApiAssistantCommitPost200Response

}
