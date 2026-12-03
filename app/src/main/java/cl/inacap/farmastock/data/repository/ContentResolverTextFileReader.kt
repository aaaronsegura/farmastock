package cl.inacap.farmastock.data.repository

import android.content.Context
import android.net.Uri
import cl.inacap.farmastock.domain.repository.TextFileReader
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject

class ContentResolverTextFileReader @Inject constructor(
    @ApplicationContext private val context: Context
) : TextFileReader {
    override suspend fun read(source: String): String? = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openInputStream(Uri.parse(source))?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        } catch (e: IOException) {
            null
        } catch (e: SecurityException) {
            null
        }
    }
}
