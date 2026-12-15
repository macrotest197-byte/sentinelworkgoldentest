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
    fun brubankSinPalabrasDescartaPorElSigno() {
        // Brubank no escribe "recibida": el ingreso es solo el "+" verde, y la salida el "-".
        assertTrue(TransferRowFilter.esEntrante("MONICA GRACIELA PHOYU 09/12/2026 21:19 +20.000,00"))
        assertFalse(TransferRowFilter.esEntrante("FACUNDO MAXIMILIANO M 09/12/2026 21:46 -109.451,00"))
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
    fun arqUsaPrefijoDeYA() {
        // En ARQ el importe va después de la fecha, así que el "+" de la fila anterior queda a un
        // nodo. El prefijo "A "/"De " del renglón resuelve antes que ese signo.
        assertTrue(TransferRowFilter.esEntrante("De Graciela Noemi Ojeda 10 dic 2026 + 3,500 ARS"))
        assertFalse(TransferRowFilter.esEntrante("A Cecilia Soledad Garcia 10 dic 2026 - 82,032 ARS", "+ 2,600 ARS"))
        assertTrue(TransferRowFilter.esEntrante("De Gabriela Aylen Man 10 dic 2026 + 2,600 ARS"))
    }

    @Test
    fun astroPayDescartaPorElSignoPegado() {
        // AstroPay rotula todo "Transferencia CVU": el renglón tiene que atravesar esa etiqueta
        // hasta el importe, donde está el signo.
        assertTrue(TransferRowFilter.esEntrante("Liliana Vanesa Moron Transferencia CVU +1,900.00 ARS"))
        assertFalse(TransferRowFilter.esEntrante("Alejandra cristina Reinaldi Transferencia CVU -12,713.00 ARS"))
    }

    @Test
    fun elRenglonAtraviesaLaEtiquetaTransferencia() {
        val nodos = listOf("Liliana Vanesa Moron", "Transferencia CVU", "+1,900.00 ARS", "10 dic 2026")
        assertTrue(TransferRowFilter.esEntrante(TransferRowFilter.renglonDesde(nodos, 0)))
    }

    @Test
    fun personalPayHeredaLaEtiquetaDelNodoAnterior() {
        // "Te enviaron dinero" y el nombre abajo: el nombre suelto también tiene que quedar mudo.
        assertTrue(TransferRowFilter.esEntrante("Te enviaron dinero +$ 20.000", "-$ 100.000"))
        assertTrue(TransferRowFilter.esEntrante("De Gustavo Ricardo Romero", "Te enviaron dinero"))
        // Y una salida debajo de un ingreso sigue evaluándose.
        assertFalse(TransferRowFilter.esEntrante("A Celeste Castiglioni", "Transferencia enviada"))
    }

    @Test
    fun lemonUsaDepositoYRetiro() {
        // Lemon nombra el ingreso "Depósito" y la salida "Retiro"; el "+"/"-" va con espacio.
        assertTrue(TransferRowFilter.esEntrante("Depósito de ARS 27 de noviembre + 30,000.00 ARS", "27 de noviembre - 245,265.00 ARS"))
        assertFalse(TransferRowFilter.esEntrante("Retiro de ARS 27 de noviembre - 245,265.00 ARS", "27 de noviembre + 20,000.00 ARS"))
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