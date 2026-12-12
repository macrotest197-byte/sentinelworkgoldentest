package com.sentinel.recaudacion.csv

import android.content.Context
import com.sentinel.recaudacion.data.db.BlacklistDao
import com.sentinel.recaudacion.data.model.RuleType
import com.sentinel.recaudacion.detection.TextNormalizer

/**
 * Corrige un alias cargado con error de tipeo ("asume" por "asuma").
 *
 * La siembra corre una sola vez por instalación, así que corregir el asset no alcanza para los
 * equipos ya instalados. Esto renombra el valor en la base, en el lugar: no agrega un duplicado ni
 * obliga a reinstalar. Idempotente y con marca para no repetirse en cada arranque.
 */
object AliasFix {

    private const val PREF = "sentinel_alias_fix"
    private const val KEY = "asume_a_asuma_v1"
    private const val VIEJO = "asume.film.ruta.mp"
    private const val NUEVO = "asuma.film.ruta.mp"

    /** true si corrigió alguna fila en esta llamada. */
    suspend fun applyIfNeeded(context: Context, dao: BlacklistDao): Boolean {
        val prefs = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY, false)) return false
        val viejo = TextNormalizer.normalizeForType(RuleType.ALIAS, VIEJO)
        val nuevo = TextNormalizer.normalizeForType(RuleType.ALIAS, NUEVO)
        val cambiadas = dao.renombrarAlias(viejo, NUEVO, nuevo, System.currentTimeMillis())
        // Si el correcto ya está y el viejo no, no hay nada que corregir: se marca y no se reintenta.
        if (cambiadas > 0 || dao.existsByTypeAndValue(RuleType.ALIAS.name, nuevo) > 0) {
            prefs.edit().putBoolean(KEY, true).apply()
        }
        return cambiadas > 0
    }
}