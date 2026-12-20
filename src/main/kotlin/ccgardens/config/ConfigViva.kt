package ccgardens.config

/**
 * Recarregar sem derrubar: [recarregar] le tudo de novo e so aplica se NAO houver nenhum erro, em nenhum arquivo; com erro,
 * a config que ja esta valendo continua e os erros voltam juntos. [validar] le e confere sem aplicar nada.
 */
class ConfigViva(private val carregar: () -> CropsCarregados, private val aplicar: (CropsCarregados) -> Unit) {
    fun validar(): List<String> = carregar().erros

    fun recarregar(): List<String> {
        val lidos = carregar()
        if (lidos.erros.isNotEmpty()) return lidos.erros
        aplicar(lidos)
        return emptyList()
    }
}
