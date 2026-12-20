package ccgardens.nucleo

/**
 * O "tempo de jardim": o relogio do sistema menos o tempo em que o servidor ficou desligado, para uma noite com o
 * servidor fora do ar nao secar nem amadurecer nada. Jogador offline continua contando (so o servidor desligado nao).
 *
 * [visto] e o ultimo instante em que o servidor foi visto vivo (gravado a cada minuto e ao parar); na partida, a
 * diferenca ate agora e somada em [desligadoAcumulado]. Relogio do sistema que volta nunca cria tempo negativo.
 */
class Relogio(
    private val fonteMs: () -> Long,
    desligadoAcumulado: Long = 0,
    visto: Long = 0,
    private val descontarDesligado: Boolean = true,
) {
    var desligadoAcumulado: Long = desligadoAcumulado
        private set
    var visto: Long = visto
        private set

    /** Tempo de jardim de agora. */
    fun agora(): Long = fonteMs() - desligadoAcumulado

    /** Chamar uma vez na partida do servidor, antes de qualquer planta ser avancada. */
    fun aoIniciarServidor() {
        val delta = fonteMs() - visto
        if (descontarDesligado && visto > 0 && delta > 0) desligadoAcumulado += delta
        visto = fonteMs()
    }

    /** O servidor esta vivo agora: guarda o instante (chamar a cada minuto e ao parar). */
    fun batida() { visto = fonteMs() }
}
