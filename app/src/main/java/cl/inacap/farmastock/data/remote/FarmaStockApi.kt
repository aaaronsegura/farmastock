package cl.inacap.farmastock.data.remote

import cl.inacap.farmastock.data.remote.dto.CreateUserRequestDto
import cl.inacap.farmastock.data.remote.dto.LoginRequestDto
import cl.inacap.farmastock.data.remote.dto.LoginResponseDto
import cl.inacap.farmastock.data.remote.dto.SetActiveRequestDto
import cl.inacap.farmastock.data.remote.dto.SyncRequestDto
import cl.inacap.farmastock.data.remote.dto.SyncResponseDto
import cl.inacap.farmastock.data.remote.dto.UserDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/** Contrato REST (ver docs/API_CONTRACT.md). */
interface FarmaStockApi {
    @POST("auth/login")
    suspend fun login(@Body body: LoginRequestDto): LoginResponseDto

    /** Sin parámetro devuelve todos los usuarios con su estado `activo`. */
    @GET("users")
    suspend fun getUsers(@Query("activo") active: Boolean? = null): List<UserDto>

    @POST("users")
    suspend fun createUser(@Body body: CreateUserRequestDto): UserDto

    @PATCH("users/{id}")
    suspend fun setUserActive(@Path("id") id: Long, @Body body: SetActiveRequestDto): UserDto

    @POST("movements/sync")
    suspend fun syncMovements(@Body body: SyncRequestDto): SyncResponseDto
}
