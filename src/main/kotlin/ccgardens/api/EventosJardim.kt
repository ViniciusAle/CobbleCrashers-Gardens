package ccgardens.api

/** Os eventos do jardim ativos neste servidor, para outros mods (a pesca): ids de `eventos.json`. Thread do servidor. */
object EventosJardim {
    /** O ccgardens aponta para o jardim ligado; sem ele nao ha evento. */
    @Volatile var fonte: () -> Set<String> = { emptySet() }

    fun ativos(): Set<String> = fonte()
}
