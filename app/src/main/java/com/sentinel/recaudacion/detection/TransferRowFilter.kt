package com.sentinel.recaudacion.detection

/**
 * Descarta los renglones de transferencias ENTRANTES en las listas de movimientos.
 *
 * En las billeteras el ingreso viene con signo "+" junto al importe ("+$7.300,00", "+ $7.300,00") o
 * con la leyenda "Transferencia recibida". La detección apunta al destinatario de una salida, así
 * que el ingreso es ruido: "Camila Belen Nievas" no debe alertar por "Camila Belen Lopez".
 *
 * Solo se aplica al escaneo de pantalla. La vía del campo (alias, CBU, nombre) no tiene signos y
 * queda intacta, que es donde importa: se evalúa mientras el operador está por transferir.
 */
object TransferRowFilter {

    /** Vocabulario de ingreso y de egreso: cada billetera lo escribe a su manera. */
    private val RECIBIDA = Regex("recibida|recibido|recibiste|recibis|enviaron|te transfirio|ingreso|acreditad|acreditacion|entrante|deposito")
    private val ENVIADA = Regex("enviada|enviado|enviaste|envias|realizada|transferiste|saliente|debito|retiro|retiros|extraccion")

    /** ARQ marca el sentido al principio del renglón: "De ..." ingresa, "A ..." sale. */
    private val PREFIJO_INGRESO = Regex("^de ")
    private val PREFIJO_EGRESO = Regex("^a ")

    /** Sirve para reconocer una etiqueta al armar el renglón, venga de ingreso o de egreso. */
    private val ETIQUETA = Regex(RECIBIDA.pattern + "|" + ENVIADA.pattern + "|transferencia|transferencias")

    /**
     * Importe con signo de ingreso. Alcanza con "+" seguido de un número o de "$": Brubank escribe
     * "+20.000,00" sin símbolo de moneda y sin ninguna palabra, así que el signo es lo único que hay.
     */
    private val SIGNO_IMPORTE = Regex("\\+\\s*[\\d$]|[\\d$]\\s*\\+")

    private fun tieneImporteConSigno(texto: String): Boolean = SIGNO_IMPORTE.containsMatchIn(texto)

    /**
     * ¿El renglón corresponde a un ingreso? [anterior] es el nodo previo, porque algunas billeteras
     * ponen la leyenda arriba del nombre y no debajo.
     */
    fun esEntrante(renglon: String, anterior: String? = null): Boolean {
        val propio = TextNormalizer.normalizeText(renglon)
        if (RECIBIDA.containsMatchIn(propio)) return true
        // La etiqueta de la propia fila manda sobre los signos y sobre las filas vecinas: si dice
        // "enviada" es una salida, aunque arriba haya un ingreso con "+".
        if (ENVIADA.containsMatchIn(propio)) return false
        // El prefijo propio manda sobre el signo de la fila vecina, que en ARQ queda a un nodo.
        if (PREFIJO_INGRESO.containsMatchIn(propio)) return true
        if (PREFIJO_EGRESO.containsMatchIn(propio)) return false
        val previo = anterior?.let { TextNormalizer.normalizeText(it) }.orEmpty()
        if (previo.isNotEmpty()) {
            // Hay billeteras que ponen la etiqueta en un nodo y el nombre en el siguiente
            // (Personal Pay: "Te enviaron dinero" y abajo "De Gustavo"). La etiqueta se hereda.
            if (RECIBIDA.containsMatchIn(previo)) return true
            // Y el importe con "+" puede venir arriba del nombre, como en el detalle de Ualá.
            if (tieneImporteConSigno(previo)) return true
        }
        return tieneImporteConSigno(propio)
    }

    /** ¿La pantalla es el detalle de un único movimiento recibido? Ualá lo titula con "Recibiste". */
    fun esPantallaDeIngreso(nodes: List<String>): Boolean =
        nodes.any { TextNormalizer.normalizeText(it) == "recibiste" }

    /**
     * Arma el renglón desde [idx] sumando los nodos que parecen importe, fecha o etiqueta. Corta en
     * el primer nodo que parece un nombre, para no comerse la fila siguiente.
     */
    fun renglonDesde(nodes: List<String>, idx: Int): String {
        val sb = StringBuilder(nodes.getOrNull(idx).orEmpty())
        var agregados = 0
        for (k in idx + 1 until nodes.size) {
            if (agregados >= 3) break
            val n = nodes[k]
            if (!pareceDatoSuelto(n)) break
            sb.append(' ').append(n)
            agregados++
        }
        return sb.toString()
    }

    /** Nodos que no pertenecen a un ingreso: es lo único que se evalúa, también en el respaldo. */
    fun vigentes(nodes: List<String>): List<String> {
        // Detalle de un único movimiento recibido: no hay nada que evaluar en la pantalla.
        if (esPantallaDeIngreso(nodes)) return emptyList()
        val out = ArrayList<String>(nodes.size)
        for (idx in nodes.indices) {
            val n = nodes[idx]
            if (n.trim().length < 4) continue
            // El importe puede estar partido en dos nodos: se miran los dos anteriores juntos.
            val previos = listOfNotNull(nodes.getOrNull(idx - 1), nodes.getOrNull(idx - 2)).joinToString(" ")
            if (esEntrante(renglonDesde(nodes, idx), previos)) continue
            out += n
        }
        return out
    }

    /** Importe, fecha o etiqueta: datos que acompañan al nombre dentro de la misma fila. */
    fun pareceDatoSuelto(nodo: String): Boolean {
        val t = nodo.trim()
        if (t.isEmpty()) return false
        if (t.contains('$')) return true
        if (ETIQUETA.containsMatchIn(TextNormalizer.normalizeText(t))) return true
        return t.any { it.isDigit() } && t.count { it.isLetter() } <= 3
    }
}