package ccgardens.nucleo

/** O texto dos buffs por nivel que a aba Perfil mostra (limite de plantas e chance de estrelas). Puro. */
object Buffs {
    private const val PROXIMOS = 3

    fun linhas(nivel: Int, n: Niveis): List<String> {
        val ultimo = n.tabela.last().nivel
        val atual = nivel.coerceIn(n.tabela.first().nivel, ultimo)
        val out = ArrayList<String>()
        out += "Buffs do nível $atual"
        out += "Limite de plantas: ${n.limite(atual)}"
        val (c2, c3) = Estrelas.chances(atual, n.estrelas)
        out += "Estrelas: 1★ ${pct(1.0 - c2 - c3)} · 2★ ${pct(c2)} · 3★ ${pct(c3)}"
        if (atual >= ultimo) { out += "Você está no nível máximo."; return out }
        out += "Próximos níveis (limite e chance de estrelas):"
        for (lv in atual..minOf(ultimo, atual + PROXIMOS)) {
            val (d2, d3) = Estrelas.chances(lv, n.estrelas)
            out += "Nv $lv" + (if (lv == atual) " (você)" else "") + ": ${n.limite(lv)} plantas · 2★ ${pct(d2)} · 3★ ${pct(d3)}"
        }
        return out
    }

    /** 0,135 -> "13,5%"; inteiro sem casa decimal ("13%"). */
    fun pct(x: Double): String {
        val v = Math.round(x * 1000.0) / 10.0
        return (if (v == Math.floor(v)) v.toLong().toString() else v.toString().replace('.', ',')) + "%"
    }
}
