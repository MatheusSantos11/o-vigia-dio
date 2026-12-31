package vigia.alerta;

import java.time.LocalDateTime;

import vigia.log.TentativaDeLogin;

/**
 * O que uma regra descobriu sobre um IP.
 *
 * @param momento quando aconteceu a tentativa que disparou o alerta
 * @param tecnica código da técnica no catálogo MITRE ATT&amp;CK, como {@code T1110.003}
 */
public record Alerta(
        String protocolo,
        LocalDateTime momento,
        String ip,
        Gravidade gravidade,
        String titulo,
        String tecnica,
        String motivo) {

    /** Abre um alerta com um número de protocolo novo. */
    public static Alerta abrir(
            TentativaDeLogin gatilho, Gravidade gravidade, String titulo, String tecnica, String motivo) {
        return new Alerta(
                Protocolo.INSTANCIA.proximo(), gatilho.momento(), gatilho.ip(), gravidade, titulo, tecnica, motivo);
    }
}
