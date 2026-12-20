package ccgardens.venda

import com.google.gson.Gson
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption

/** Diario so de acrescentar. Escrever ANTES de agir. */
interface DiarioVenda {
    fun gravar(tx: TxVenda)
    /** Ultimo estado de cada venda, na ordem em que apareceram. */
    fun ultimos(): List<TxVenda>
}

class DiarioVendaArquivo(private val arquivo: Path) : DiarioVenda {
    private val gson = Gson()

    @Synchronized override fun gravar(tx: TxVenda) {
        Files.createDirectories(arquivo.parent)
        Files.writeString(arquivo, gson.toJson(tx) + "\n", Charsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND, StandardOpenOption.SYNC)
    }

    @Synchronized override fun ultimos(): List<TxVenda> {
        if (!Files.exists(arquivo)) return emptyList()
        val mapa = LinkedHashMap<String, TxVenda>()
        for (linha in Files.readAllLines(arquivo, Charsets.UTF_8)) {
            if (linha.isBlank()) continue
            val tx = try { gson.fromJson(linha, TxVenda::class.java) } catch (_: Exception) { null }
            if (tx?.id != null && tx.estado != null) mapa[tx.id] = tx   // linha corrompida (queda no meio da escrita) e ignorada
        }
        return mapa.values.toList()
    }
}
