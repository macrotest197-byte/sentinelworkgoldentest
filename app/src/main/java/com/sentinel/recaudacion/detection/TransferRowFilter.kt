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

    private val ENTRANTE = Regex("\\+\\s*\\$|recibida|recibiste|te transfirio|ingreso recibido")
    private val ETIQUETA = Regex("recibida|recibiste|te transfirio|ingreso")

    /**
     * ¿El renglón corresponde a un ingreso? [anterior] es el nodo previo, porque algunas billeteras
     * ponen la leyenda arriba del nombre y no debajo.
     */
    fun esEntrante(renglon: String, anterior: String? = null): Boolean {
        if (ENTRANTE.containsMatchIn(TextNormalizer.normalizeText(renglon))) return true
        val previo = anterior?.let { TextNormalizer.normalizeText(it) }.orEmpty()
        return previo.startsWith("transferencia recibida") || previo.contains("recibiste")
    }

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
        val out = ArrayList<String>(nodes.size)
        for (idx in nodes.indices) {
            val n = nodes[idx]
            if (n.trim().length < 4) continue
            if (esEntrante(renglonDesde(nodes, idx), nodes.getOrNull(idx - 1))) continue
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