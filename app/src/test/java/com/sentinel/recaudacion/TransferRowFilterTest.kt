package com.sentinel.recaudacion

import com.sentinel.recaudacion.detection.TransferRowFilter
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferRowFilterTest {

    private val ingreso = listOf("Jimena Yanet Andrada", "+$7.300,00", "Transferencia recibida", "12/12")
    private val egreso = listOf("Camila Belen Nievas", "-$7.300,00", "Transferencia realizada", "12/12")

    @Test
    fun elIngresoSeDescartaPorElSigno() {
        assertTrue(TransferRowFilter.esEntrante(TransferRowFilter.renglonDesde(ingreso, 0)))
    }

    @Test
    fun elEgresoNoSeDescarta() {
        assertFalse(TransferRowFilter.esEntrante(TransferRowFilter.renglonDesde(egreso, 0)))
    }

    @Test
    fun tambienSeDescartaPorLaLeyendaRecibida() {
        assertTrue(TransferRowFilter.esEntrante("Transferencia recibida"))
        assertTrue(TransferRowFilter.esEntrante("Camila Belen Nievas", "Transferencia recibida"))
    }

    @Test
    fun elRenglonNoSeComeElNombreDeLaFilaSiguiente() {
        val renglon = TransferRowFilter.renglonDesde(ingreso, 0)
        assertTrue(renglon.contains("+$7.300,00"))
        assertFalse(renglon.contains("Camila"))
    }

    @Test
    fun unImporteSinSignoNoAlcanzaParaDescartar() {
        // Hay filas que muestran el importe pelado: ahí el nombre tiene que seguir contando.
        assertFalse(TransferRowFilter.esEntrante("Camila Belen Nievas $7.300,00"))
    }

    @Test
    fun losVigentesSonSoloLasSalidas() {
        val vigentes = TransferRowFilter.vigentes(ingreso + egreso)
        assertTrue(vigentes.contains("Camila Belen Nievas"))
        assertFalse(vigentes.contains("Jimena Yanet Andrada"))
        assertFalse(vigentes.joinToString(" ").contains("+$"))
    }
}