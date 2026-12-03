package cl.inacap.farmastock.data.session

import android.content.Context
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import cl.inacap.farmastock.domain.model.Role
import cl.inacap.farmastock.domain.model.Session
import cl.inacap.farmastock.domain.model.User
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Guarda la sesión cifrada (Android Keystore + AES-256). Se lee de forma síncrona al crearse,
 * por eso la app abre directo en Home si ya hubo login, incluso sin internet (HU-13).
 * Nota: security-crypto está marcada como deprecada por Google pero sigue funcionando;
 * puede migrarse a DataStore + Tink más adelante.
 */
@Singleton
class SessionStore @Inject constructor(@ApplicationContext context: Context) {

    private val prefs by lazy {
        val masterKey = MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
        EncryptedSharedPreferences.create(
            context,
            FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    private val _session = MutableStateFlow(read())
    val session: StateFlow<Session?> = _session.asStateFlow()

    val token: String? get() = _session.value?.token

    fun save(session: Session) {
        prefs.edit {
            putString(KEY_TOKEN, session.token)
            putLong(KEY_USER_ID, session.user.id)
            putString(KEY_USER_NAME, session.user.name)
            putString(KEY_USER_EMAIL, session.user.email)
            putString(KEY_USER_ROLE, session.user.role.name)
        }
        _session.value = session
    }

    fun clear() {
        prefs.edit { clear() }
        _session.value = null
    }

    private fun read(): Session? = try {
        val token = prefs.getString(KEY_TOKEN, null)
        val name = prefs.getString(KEY_USER_NAME, null)
        val email = prefs.getString(KEY_USER_EMAIL, null)
        val role = prefs.getString(KEY_USER_ROLE, null)?.let { runCatching { Role.valueOf(it) }.getOrNull() }
        if (token != null && name != null && email != null && role != null) {
            Session(token, User(prefs.getLong(KEY_USER_ID, -1), name, email, role))
        } else null
    } catch (e: Exception) {
        // Almacén corrupto (ej. clave del Keystore invalidada): se trata como sin sesión.
        null
    }

    private companion object {
        const val FILE_NAME = "farmastock_session"
        const val KEY_TOKEN = "token"
        const val KEY_USER_ID = "user_id"
        const val KEY_USER_NAME = "user_name"
        const val KEY_USER_EMAIL = "user_email"
        const val KEY_USER_ROLE = "user_role"
    }
}
