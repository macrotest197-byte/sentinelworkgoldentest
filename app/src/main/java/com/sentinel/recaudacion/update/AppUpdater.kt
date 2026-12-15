package com.sentinel.recaudacion.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import com.sentinel.recaudacion.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Actualización desde el propio teléfono, sin cable.
 *
 * Compara el `versionCode` instalado contra `dist/version.txt` del repo y, si hay uno mayor, baja
 * el APK de `dist/Shazam.apk` y abre el instalador del sistema. No es silencioso: el operador
 * confirma con un toque. Publicar una versión es subir el APK y el número, nada más.
 */
object AppUpdater {

    private const val BASE = "https://raw.githubusercontent.com/macrotest197-byte/sentinelworkgoldentest/main/dist/"
    private const val VERSION_URL = BASE + "version.txt"
    private const val APK_URL = BASE + "Shazam.apk"

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .build()
    }

    /** Lanza la búsqueda en segundo plano; avisa por pantalla en cada paso. */
    fun instalar(context: Context) {
        val app = context.applicationContext
        Thread {
            runCatching { buscarEInstalar(app) }
                .onFailure { aviso(app, "No se pudo actualizar: ${it.message ?: "error"}") }
        }.start()
    }

    private fun buscarEInstalar(context: Context) {
        val disponible = client.newCall(Request.Builder().url(VERSION_URL).build()).execute().use { r ->
            if (!r.isSuccessful) error("no se pudo consultar la versión (${r.code})")
            r.body?.string()?.trim()?.toIntOrNull() ?: error("versión ilegible")
        }
        if (disponible <= BuildConfig.VERSION_CODE) {
            aviso(context, "Ya está la última versión instalada")
            return
        }
        val destino = File(context.cacheDir, "update.apk")
        aviso(context, "Descargando la versión nueva…")
        client.newCall(Request.Builder().url(APK_URL).build()).execute().use { r ->
            if (!r.isSuccessful) error("descarga fallida (${r.code})")
            val cuerpo = r.body ?: error("respuesta vacía")
            destino.outputStream().use { out -> cuerpo.byteStream().copyTo(out) }
        }
        abrirInstalador(context, destino)
    }

    private fun abrirInstalador(context: Context, apk: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            aviso(context, "Habilitá «Instalar apps desconocidas» para esta app")
            runCatching {
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}"),
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
            return
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    private fun aviso(context: Context, texto: String) {
        Handler(Looper.getMainLooper()).post { Toast.makeText(context, texto, Toast.LENGTH_LONG).show() }
    }
}