package ccgardens.nucleo

/** O texto do holograma de uma planta (o que o jogador ve ao olhar para ela). Puro: quem chama monta os dados. */
object Holograma {
    private const val MAX_LINHAS = 12
    private const val MAX_CHARS = 100

    fun linhas(
        nomeCrop: String, dono: String, estagio: Int, nivelAgua: Int, exigeAgua: Boolean,
        faltaMs: Long?, mutacoes: List<String>, mulch: String?, extras: List<String> = emptyList(),
    ): List<String> {
        val out = ArrayList<String>()
        out += nomeCrop
        out += "Dono: $dono"
        out += when (estagio) { 0 -> "Broto"; 1 -> "Crescendo"; else -> "Madura: pronta para colher" }
        if (estagio < 2) {
            if (exigeAgua) out += if (nivelAgua <= 0) "Sem água: não cresce" else "Água: $nivelAgua/5"
            if (faltaMs != null) out += "Maduro em: " + tempo(faltaMs)
        }
        if (mutacoes.isNotEmpty()) out += "Mutações: " + mutacoes.joinToString(", ")
        if (mulch != null) out += "Mulch: $mulch"
        out += extras
        return out.take(MAX_LINHAS).map { it.take(MAX_CHARS) }
    }

    private fun tempo(ms: Long): String {
        val s = (ms.coerceAtLeast(0) + 999) / 1000
        return if (s >= 60) "${s / 60} min ${s % 60} s" else "$s s"
    }
}
