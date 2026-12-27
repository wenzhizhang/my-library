package top.dingfengbo.mylibrary.api.apis

import top.dingfengbo.mylibrary.api.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import top.dingfengbo.mylibrary.api.models.ApiConfigPurchaseStoresGet200Response
import top.dingfengbo.mylibrary.api.models.BookFieldOptions

interface ConfigApi {
    /**
     * GET api/config/book-options
     * List book field options
     * Binding, paper, language and compose option lists. Hot-reloaded from runtime config.
     * Responses:
     *  - 200: Book field option lists
     *
     * @return [BookFieldOptions]
     */
    @GET("api/config/book-options")
    suspend fun apiConfigBookOptionsGet(): BookFieldOptions

    /**
     * GET api/config/purchase-stores
     * List purchase store options
     * 
     * Responses:
     *  - 200: Purchase store list
     *
     * @return [ApiConfigPurchaseStoresGet200Response]
     */
    @GET("api/config/purchase-stores")
    suspend fun apiConfigPurchaseStoresGet(): ApiConfigPurchaseStoresGet200Response

}
