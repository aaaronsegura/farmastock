package cl.inacap.farmastock.data.remote

import cl.inacap.farmastock.BuildConfig
import cl.inacap.farmastock.data.remote.dto.CreateUserRequestDto
import cl.inacap.farmastock.data.remote.dto.LoginRequestDto
import cl.inacap.farmastock.data.remote.dto.LoginResponseDto
import cl.inacap.farmastock.data.remote.dto.SetActiveRequestDto
import cl.inacap.farmastock.data.remote.dto.UserDto
import cl.inacap.farmastock.domain.error.InvalidCredentialsException
import cl.inacap.farmastock.domain.model.Role
import kotlinx.coroutines.delay
import retrofit2.HttpException
import java.io.IOException

/** Lanzado por [AuthRemoteDataSource.createUser] cuando el correo ya existe. */
class EmailTakenException : Exception("El correo ya está registrado")

/**
 * Autenticación y usuarios. Lanza [InvalidCredentialsException] si las credenciales son incorrectas,
 * [EmailTakenException] si el correo existe, IOException si no hay red y HttpException ante otros errores del servidor.
 */
interface AuthRemoteDataSource {
    suspend fun login(email: String, password: String): LoginResponseDto

    /** Todos los usuarios, activos o no (el campo `active` indica el estado). */
    suspend fun users(): List<UserDto>

    suspend fun createUser(request: CreateUserRequestDto): UserDto
    suspend fun setUserActive(id: Long, active: Boolean): UserDto
}

class RetrofitAuthRemoteDataSource(private val api: FarmaStockApi) : AuthRemoteDataSource {
    override suspend fun login(email: String, password: String): LoginResponseDto =
        try {
            api.login(LoginRequestDto(email, password))
        } catch (e: HttpException) {
            if (e.code() == 401 || e.code() == 403) throw InvalidCredentialsException() else throw e
        }

    override suspend fun users(): List<UserDto> = api.getUsers()

    override suspend fun createUser(request: CreateUserRequestDto): UserDto =
        try {
            api.createUser(request)
        } catch (e: HttpException) {
            if (e.code() == 409) throw EmailTakenException() else throw e
        }

    override suspend fun setUserActive(id: Long, active: Boolean): UserDto = api.setUserActive(id, SetActiveRequestDto(active))
}

/**
 * Backend simulado SOLO para desarrollo (BuildConfig.USE_FAKE_BACKEND = true en debug). Guarda los usuarios en memoria:
 * lo que crees se pierde al cerrar la app. Permite probar todo sin servidor.
 */
class FakeAuthRemoteDataSource : AuthRemoteDataSource {
    private class Entry(var password: String, var user: UserDto)

    private val directory = linkedMapOf(
        "admin@farmaciax.cl" to Entry("Admin123", UserDto(1, "Administrador Demo", "admin@farmaciax.cl", Role.ADMINISTRADOR)),
        "qf@farmaciax.cl" to Entry("Quimico123", UserDto(2, "Químico Demo", "qf@farmaciax.cl", Role.QUIMICO_FARMACEUTICO)),
        "bodega@farmaciax.cl" to Entry("Bodega123", UserDto(3, "Bodeguero Demo", "bodega@farmaciax.cl", Role.BODEGUERO))
    )
    private var nextId = 100L

    private fun guard() = check(BuildConfig.USE_FAKE_BACKEND) { "El backend simulado no debe usarse en release" }

    override suspend fun login(email: String, password: String): LoginResponseDto {
        guard()
        delay(400)
        val entry = directory[email.lowercase()]
        if (entry == null || entry.password != password || !entry.user.active) throw InvalidCredentialsException()
        return LoginResponseDto(token = "fake-token-${entry.user.id}", user = entry.user)
    }

    override suspend fun users(): List<UserDto> {
        guard()
        return directory.values.map { it.user }
    }

    override suspend fun createUser(request: CreateUserRequestDto): UserDto {
        guard()
        delay(300)
        val key = request.email.lowercase()
        if (directory.containsKey(key)) throw EmailTakenException()
        val user = UserDto(nextId++, request.name, request.email, request.role)
        directory[key] = Entry(request.password, user)
        return user
    }

    override suspend fun setUserActive(id: Long, active: Boolean): UserDto {
        guard()
        val entry = directory.values.firstOrNull { it.user.id == id } ?: throw IOException("Usuario no encontrado")
        entry.user = entry.user.copy(active = active)
        return entry.user
    }
}
