package cl.inacap.farmastock.data.remote.dto

import cl.inacap.farmastock.domain.model.Role
import cl.inacap.farmastock.domain.model.User
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class LoginRequestDto(
    @SerialName("correo") val email: String,
    @SerialName("clave") val password: String
)

@Serializable
data class LoginResponseDto(
    @SerialName("token") val token: String,
    @SerialName("usuario") val user: UserDto
)

/** `rol` viaja como el nombre del enum: ADMINISTRADOR | QUIMICO_FARMACEUTICO | BODEGUERO. */
@Serializable
data class UserDto(
    @SerialName("id") val id: Long,
    @SerialName("nombre") val name: String,
    @SerialName("correo") val email: String,
    @SerialName("rol") val role: Role,
    @SerialName("activo") val active: Boolean = true
)

@Serializable
data class CreateUserRequestDto(
    @SerialName("nombre") val name: String,
    @SerialName("correo") val email: String,
    @SerialName("clave") val password: String,
    @SerialName("rol") val role: Role
)

@Serializable
data class SetActiveRequestDto(@SerialName("activo") val active: Boolean)

fun UserDto.toDomain() = User(id = id, name = name, email = email, role = role, active = active)
