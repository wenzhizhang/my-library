package top.dingfengbo.mylibrary.api.apis

import top.dingfengbo.mylibrary.api.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import top.dingfengbo.mylibrary.api.models.AdminConfigEntry
import top.dingfengbo.mylibrary.api.models.AdminConfigListResponse
import top.dingfengbo.mylibrary.api.models.AdminOverviewResponse
import top.dingfengbo.mylibrary.api.models.AdminRoleUpdateRequest
import top.dingfengbo.mylibrary.api.models.AdminRoleUpdateResponse
import top.dingfengbo.mylibrary.api.models.AdminUsersResponse
import top.dingfengbo.mylibrary.api.models.HTTPError

interface AdminApi {
    /**
     * GET api/admin/config
     * List editable runtime configs
     * 
     * Responses:
     *  - 200: Effective configs with override status
     *  - 401: Authentication required
     *  - 403: Admin access required
     *
     * @return [AdminConfigListResponse]
     */
    @GET("api/admin/config")
    suspend fun apiAdminConfigGet(): AdminConfigListResponse

    /**
     * GET api/admin/config/{key}
     * Get one effective runtime config
     * 
     * Responses:
     *  - 200: Effective config entry
     *  - 401: Authentication required
     *  - 403: Admin access required
     *  - 404: Unknown config key
     *
     * @param key 
     * @return [AdminConfigEntry]
     */
    @GET("api/admin/config/{key}")
    suspend fun apiAdminConfigKeyGet(@Path("key") key: kotlin.String): AdminConfigEntry

    /**
     * PUT api/admin/config/{key}
     * Validate and persist a runtime config override
     * 
     * Responses:
     *  - 200: Updated effective config entry
     *  - 400: Invalid config payload
     *  - 401: Authentication required
     *  - 403: Admin access required
     *  - 404: Unknown config key
     *
     * @param key 
     * @param body 
     * @return [AdminConfigEntry]
     */
    @PUT("api/admin/config/{key}")
    suspend fun apiAdminConfigKeyPut(@Path("key") key: kotlin.String, @Body body: kotlin.Any): AdminConfigEntry

    /**
     * POST api/admin/config/{key}/reset
     * Remove a runtime config override and fall back to built-in defaults
     * 
     * Responses:
     *  - 200: Effective config entry after reset
     *  - 401: Authentication required
     *  - 403: Admin access required
     *  - 404: Unknown config key
     *
     * @param key 
     * @return [AdminConfigEntry]
     */
    @POST("api/admin/config/{key}/reset")
    suspend fun apiAdminConfigKeyResetPost(@Path("key") key: kotlin.String): AdminConfigEntry

    /**
     * GET api/admin/overview
     * Monitoring snapshot for traffic, library, storage and system
     * 
     * Responses:
     *  - 200: Monitoring overview
     *  - 401: Authentication required
     *  - 403: Admin access required
     *
     * @return [AdminOverviewResponse]
     */
    @GET("api/admin/overview")
    suspend fun apiAdminOverviewGet(): AdminOverviewResponse

    /**
     * GET api/admin/users
     * List users with role, database size and book count
     * 
     * Responses:
     *  - 200: User list
     *  - 401: Authentication required
     *  - 403: Admin access required
     *
     * @return [AdminUsersResponse]
     */
    @GET("api/admin/users")
    suspend fun apiAdminUsersGet(): AdminUsersResponse

    /**
     * PUT api/admin/users/{user_id}/role
     * Promote or demote a user (site owner only)
     * 
     * Responses:
     *  - 200: Updated user role
     *  - 400: Invalid role or protected owner role
     *  - 401: Authentication required
     *  - 403: Owner access required
     *  - 404: User not found
     *
     * @param userId 
     * @param adminRoleUpdateRequest 
     * @return [AdminRoleUpdateResponse]
     */
    @PUT("api/admin/users/{user_id}/role")
    suspend fun apiAdminUsersUserIdRolePut(@Path("user_id") userId: kotlin.Int, @Body adminRoleUpdateRequest: AdminRoleUpdateRequest): AdminRoleUpdateResponse

}
