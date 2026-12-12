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
    fun elSignoArribaDelNombreTambienDescarta() {
        // Detalle de movimiento de Ualá: "+ $2.000,00" arriba y "de CAMILA BELEN NIEVAS" abajo.
        assertTrue(TransferRowFilter.esEntrante("de CAMILA BELEN NIEVAS", "+ $2.000,00"))
    }

    @Test
    fun laEtiquetaDeLaPropiaFilaMandaSobreElSignoVecino() {
        // Mercado Pago: una salida justo debajo de un ingreso no se descarta por el "+" de arriba.
        assertFalse(TransferRowFilter.esEntrante("Nora Nelida Saraceni Transferencia enviada - $ 56.340", "08:07 + $ 3.000"))
        assertTrue(TransferRowFilter.esEntrante("Maria Belen Vanesa Segovia Transferencia recibida + $ 3.000", "08:11 - $ 45.565"))
    }

    @Test
    fun elDetalleDeMercadoPagoSeDescartaPorLaEtiqueta() {
        // En el detalle de MP el importe no lleva signo: resuelve la etiqueta.
        assertTrue(TransferRowFilter.esEntrante("Maria Belen Vanesa Segovia Transferencia recibida"))
    }

    @Test
    fun elDetalleDeUnIngresoNoEvaluaNada() {
        val detalle = listOf(
            "Detalle de movimiento", "Recibiste", "+ $2.000,00", "de CAMILA BELEN NIEVAS",
            "Operación", "Transferencia", "Tipo", "Recibida",
        )
        assertTrue(TransferRowFilter.esPantallaDeIngreso(detalle))
        assertTrue(TransferRowFilter.vigentes(detalle).isEmpty())
    }

    @Test
    fun elImportePartidoEnDosNodosTambienDescarta() {
        assertTrue(TransferRowFilter.esEntrante("de CAMILA BELEN NIEVAS", "$2.000,00 +"))
    }

    @Test
    fun losVigentesSonSoloLasSalidas() {
        val vigentes = TransferRowFilter.vigentes(ingreso + egreso)
        assertTrue(vigentes.contains("Camila Belen Nievas"))
        assertFalse(vigentes.contains("Jimena Yanet Andrada"))
        assertFalse(vigentes.joinToString(" ").contains("+$"))
    }
}