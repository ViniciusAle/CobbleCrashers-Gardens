package ccgardens.flores

/**
 * As 7 especies de flor e as cores novas de cada uma (ids do ccclient, `ccclient.gardens.Flores`).
 * A primeira cor nova sai da [original] cruzada com a [parceira]; cada cor seguinte, da cor anterior cruzada com a [original].
 */
data class Especie(val original: String, val prefixo: String, val nome: String, val parceira: String, private val cores: String) {
    /** (id, nome) de cada cor nova, na ordem da cadeia. [cores] e "sufixo=palavra, sufixo=palavra". */
    val novas: List<Pair<String, String>> = cores.split(", ").map { c ->
        val (sufixo, palavra) = c.split("=")
        "${prefixo}_$sufixo" to "$nome $palavra"
    }

    /** (flor a, flor b, resultado) de cada cor nova. */
    val receitas: List<Triple<String, String, String>> = novas.mapIndexed { i, (id, _) ->
        if (i == 0) Triple(original, parceira, id) else Triple(novas[i - 1].first, original, id)
    }
}

object Especies {
    val TODAS = listOf(
        Especie("red_flower", "hibiscus", "Ibisco", "orange_flower", "pink=rosa, coral=coral, orange=laranja, yellow=amarelo, white=branco, lilac=lilás, blue=azul"),
        Especie("orange_flower", "pansy", "Pensamento", "yellow_flower", "yellow=amarelo, white=branco, pink=rosa, burgundy=vinho, purple=roxo, blue=azul, black=preto"),
        Especie("yellow_flower", "daffodil", "Narciso", "green_flower", "lemon=limão, white=branco, cream=creme, blush=rosado, coral=coral, green=verde, blue=azul"),
        Especie("green_flower", "anthurium", "Antúrio", "blue_flower", "red=vermelho, pink=rosa, coral=coral, white=branco, lilac=lilás, burgundy=vinho, black=preto"),
        Especie("blue_flower", "hydrangea", "Hortênsia", "purple_flower", "turquoise=turquesa, lilac=lilás, purple=roxa, pink=rosa, red=vermelha, green=verde, white=branca"),
        Especie("purple_flower", "iris", "Íris", "red_flower", "lilac=lilás, blue=azul, pink=rosa, burgundy=vinho, orange=laranja, yellow=amarela, white=branca"),
        Especie("rainbow_flower", "dahlia", "Dália", "red_flower", "pastel=pastel, fire=fogo, ocean=oceano, aurora=aurora, candy=doce, royal=realeza, night=noite"),
    )
}
