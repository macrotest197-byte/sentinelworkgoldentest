package com.sentinel.recaudacion

import com.sentinel.recaudacion.data.model.RuleType
import com.sentinel.recaudacion.detection.TextNormalizer
import com.sentinel.recaudacion.detection.TextNormalizer.MatchScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Dirección del match y reglas de pantalla. La lista guarda el nombre legal completo. */
class TextNormalizerScreenTest {

    private val legal = "Santiago Nicolas Gutierrez"

    @Test
    fun pantallaMasCortaQueLaLista_direccionQueFaltaba() {
        // El caso que hoy fallaba: la billetera muestra una versión parcial del documento.
        assertTrue(TextNormalizer.matches(RuleType.NOMBRE, legal, "Santiago Gutierrez", MatchScope.PANTALLA))
        assertTrue(TextNormalizer.matches(RuleType.NOMBRE, legal, "Santiago Gutierrez", MatchScope.CAMPO))
    }

    @Test
    fun pantallaConInicialesYNombreAbreviado() {
        assertTrue(TextNormalizer.matches(RuleType.NOMBRE, legal, "Santiago N. Gutierrez", MatchScope.PANTALLA))
        assertTrue(TextNormalizer.matches(RuleType.NOMBRE, legal, "Santi Gutierrez", MatchScope.PANTALLA))
        assertTrue(TextNormalizer.matches(RuleType.NOMBRE, legal, "Santi Gutierrez", MatchScope.CAMPO))
    }

    @Test
    fun ordenInvertidoComoMuestranVariosBancos() {
        assertTrue(TextNormalizer.matches(RuleType.NOMBRE, legal, "GUTIERREZ SANTIAGO", MatchScope.PANTALLA))
    }

    @Test
    fun nombreRodeadoDePalabrasQueNoEstanEnLaListaDeVecinos() {
        // Antes se descartaba por "nombre" adelante y "alias" atrás.
        assertTrue(TextNormalizer.matches(RuleType.NOMBRE, legal, "celular o nombre Santiago Gutierrez", MatchScope.PANTALLA))
        assertTrue(TextNormalizer.matches(RuleType.NOMBRE, legal, "Santiago Gutierrez Alias patocdm.mp", MatchScope.PANTALLA))
    }

    @Test
    fun unTokenSueltoYaNoAlcanzaEnPantalla() {
        // Un token solo es demasiado común: "Soledad" está en varias personas y en filas ajenas.
        assertFalse(TextNormalizer.matches(RuleType.NOMBRE, legal, "Santiago", MatchScope.PANTALLA))
        assertFalse(TextNormalizer.matches(RuleType.NOMBRE, legal, "Gutierrez", MatchScope.PANTALLA))
        // Nombre de pila propio con apellido ajeno: una sola coincidencia de tres.
        assertFalse(TextNormalizer.matches(RuleType.NOMBRE, legal, "Santiago Gonzalez", MatchScope.PANTALLA))
        assertFalse(TextNormalizer.matches(RuleType.NOMBRE, legal, "Santiago Gonzalez", MatchScope.CAMPO))
        // Dos tokens consecutivos del nombre guardado sí alcanzan, en cualquiera de los dos tramos.
        assertTrue(TextNormalizer.matches(RuleType.NOMBRE, legal, "Santiago Nicolas", MatchScope.PANTALLA))
        assertTrue(TextNormalizer.matches(RuleType.NOMBRE, legal, "Nicolas Gutierrez", MatchScope.PANTALLA))
        assertTrue(TextNormalizer.matches(RuleType.NOMBRE, legal, "Santiago Gutierrez", MatchScope.PANTALLA))
    }

    @Test
    fun laConfianzaBajaCuandoElTramoEsAnchoYNoCuandoEsExacto() {
        assertEquals(1.0, TextNormalizer.match(RuleType.NOMBRE, legal, legal, MatchScope.PANTALLA)!!.confidence, 0.0)
        assertEquals(
            0.96,
            TextNormalizer.match(RuleType.NOMBRE, legal, "Transferir a Santiago Gutierrez ahora", MatchScope.PANTALLA)!!.confidence,
            0.0,
        )
        val ancho = TextNormalizer.match(
            RuleType.NOMBRE, legal, "Santiago uno dos tres Gutierrez", MatchScope.PANTALLA,
        )
        assertTrue(ancho != null && ancho.confidence in 0.95..0.96)
    }

    @Test
    fun sigueRechazandoLoQueNoCorresponde() {
        assertNull(TextNormalizer.match(RuleType.NOMBRE, legal, "Myriam Zapata", MatchScope.PANTALLA))
        assertFalse(TextNormalizer.matches(RuleType.NOMBRE, legal, "Lucas Vila", MatchScope.PANTALLA))
    }

    @Test
    fun apellidoTruncadoPorAnchoDePantallaMatchea() {
        val m = TextNormalizer.match(
            RuleType.NOMBRE, "Patricio Hugo Diaz Madrid", "PATRICIO HUGO DIAZ MAD", MatchScope.PANTALLA,
        )
        assertEquals(0.96, m!!.confidence, 0.001)
    }

    @Test
    fun apellidoTruncadoDemasiadoCortoIgualMatcheaPorElPar() {
        // "Gu" no llega al mínimo de tres letras del apellido truncado, pero el par del nombre sí.
        assertEquals(0.96, TextNormalizer.match(RuleType.NOMBRE, legal, "Santiago Nicolas Gu", MatchScope.PANTALLA)!!.confidence, 0.001)
    }

    @Test
    fun filaAjenaConUnTokenCompartidoNoAlerta() {
        // Caso real: "Jessica Soledad Gonzalez" disparaba contra "Veronica Soledad Arbonies".
        val lista = listOf("Veronica Soledad Arbonies", "Myriam Soledad Zapata")
        val fila = "Jessica Soledad Gonzalez"
        assertTrue(lista.none { TextNormalizer.matches(RuleType.NOMBRE, it, fila, MatchScope.PANTALLA) })
        // La misma persona mostrada sin el primer nombre sí alerta.
        assertTrue(
            TextNormalizer.matches(RuleType.NOMBRE, "Veronica Soledad Arbonies", "Soledad Arbonies", MatchScope.PANTALLA),
        )
    }
}
