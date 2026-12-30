package com.br1ansouza.chromix

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject

private const val REPO = "br1ansouza/Chromix"
private const val RELEASES = "https://github.com/$REPO/releases"

internal fun newerVersion(installed: String, tag: String): Boolean {
    fun parts(version: String): List<Int> {
        val numbers = version.removePrefix("v").split('.')
        require(numbers.size in 2..3 && numbers.all { it.matches(Regex("[0-9]+")) })
        return numbers.map { it.toInt() } + 0
    }
    val local = parts(installed)
    val remote = parts(tag)
    val first = (0..2).firstOrNull { local[it] != remote[it] } ?: return false
    return remote[first] > local[first]
}

private data class Update(val message: String, val url: String? = null, val action: String = "Ver versões")

private fun checkRelease(): Update {
    val connection = URL("https://api.github.com/repos/$REPO/releases/latest")
        .openConnection() as HttpURLConnection
    val release = try {
        connection.connectTimeout = 5000
        connection.readTimeout = 5000
        connection.setRequestProperty("User-Agent", "Chromix/${BuildConfig.VERSION_NAME}")
        connection.useCaches = false
        JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
    } finally {
        connection.disconnect()
    }
    val tag = release.getString("tag_name")
    if (!newerVersion(BuildConfig.VERSION_NAME, tag)) {
        return Update("Seu Chromix já está atualizado.")
    }

    // Só oferecemos o APK oficial desta versão. Demais formatos abrem a página da release.
    val apk = "$RELEASES/download/$tag/Chromix-$tag.apk"
    val assets = release.getJSONArray("assets")
    return if ((0 until assets.length()).any { assets.getJSONObject(it).optString("browser_download_url") == apk }) {
        Update("Versão $tag disponível. Após o download, abra o APK para confirmar a instalação no Android.", apk, "Baixar APK")
    } else {
        Update("Versão $tag disponível no GitHub.", "$RELEASES/tag/$tag")
    }
}

@Composable
internal fun UpdateDialog(onClose: () -> Unit) {
    val context = LocalContext.current
    val result by produceState<Update?>(null) {
        val unavailable = Update("Não foi possível verificar a atualização. Confira sua conexão ou veja as versões no GitHub.", RELEASES)
        value = withContext(Dispatchers.IO) {
            try {
                checkRelease()
            } catch (_: IOException) {
                unavailable
            } catch (_: JSONException) {
                unavailable
            } catch (_: IllegalArgumentException) {
                unavailable
            }
        }
    }
    val update = result
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Chromix ${BuildConfig.VERSION_NAME}") },
        text = { Text(update?.message ?: "Verificando atualizações no GitHub…") },
        confirmButton = {
            if (update?.url != null) {
                TextButton(onClick = {
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, update.url.toUri()))
                        onClose()
                    } catch (_: ActivityNotFoundException) {
                        Toast.makeText(context, "Nenhum navegador disponível.", Toast.LENGTH_LONG).show()
                    }
                }) { Text(update.action) }
            } else {
                TextButton(onClick = onClose) { Text(if (update == null) "Cancelar" else "Fechar") }
            }
        },
        dismissButton = {
            if (update?.url != null) TextButton(onClick = onClose) { Text("Agora não") }
        },
    )
}
