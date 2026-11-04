package com.sentinel.recaudacion.admin

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import com.sentinel.recaudacion.SentinelApp
import com.sentinel.recaudacion.data.settings.DeviceIdentityStore
import com.sentinel.recaudacion.telegram.AuthorizedDestinations
import com.sentinel.recaudacion.telegram.TelegramClient
import kotlinx.coroutines.runBlocking
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Administrador del dispositivo. Su única función es frenar la desinstalación silenciosa: para
 * quitar la app hay que desactivar este administrador primero, y en ese momento todavía corremos.
 *
 * El aviso se envía en el momento, esperando la respuesta, y no por la cola: cuando el operador
 * confirme la desinstalación se borra la base y lo encolado se perdería.
 */
class SentinelDeviceAdmin : DeviceAdminReceiver() {

    override fun onDisabled(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext as? SentinelApp
        if (app == null) {
            pending.finish()
            return
        }
        Thread {
            runCatching {
                runBlocking {
                    val identity = DeviceIdentityStore(context)
                    val fecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
                    val texto = "🔧 SENTINEL — DESINSTALACIÓN\n" +
                        "📱 Dispositivo: ${identity.friendlyName}\n" +
                        "🕒 Fecha y hora: $fecha\n" +
                        "Desactivaron la protección y están desinstalando la app. Este equipo queda sin monitoreo."

                    val settings = app.telegramRepository.settings()
                    if (settings.isConfigured) {
                        val client = TelegramClient()
                        for (target in AuthorizedDestinations.resolve(settings)) {
                            runCatching { client.sendMessage(settings.token, target.chatId, texto) }
                        }
                    }
                }
            }
            pending.finish()
        }.start()
    }
}