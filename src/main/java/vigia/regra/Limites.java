package vigia.regra;

import java.time.Duration;

/**
 * A partir de quando os erros de senha deixam de parecer engano.
 *
 * @param falhas   erros que caracterizam força bruta
 * @param usuarios contas diferentes que caracterizam password spraying
 * @param janela   intervalo em que eles precisam acontecer
 */
public record Limites(int falhas, int usuarios, Duration janela) {

    /** Cinco erros em dez minutos é também o padrão do fail2ban. */
    public static final Limites PADRAO = new Limites(5, 4, Duration.ofMinutes(10));
}
