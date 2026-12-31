package vigia.alerta;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Padrão <b>Singleton</b>: numera os alertas. Precisa ser um só porque dois numeradores dariam o mesmo protocolo a
 * alertas diferentes.
 *
 * <p>O laboratório da DIO mostra as formas <i>eager</i>, <i>lazy</i> e <i>lazy holder</i>. Esta é a quarta, com
 * {@code enum}: a própria JVM garante a instância única, mesmo com várias threads, reflexão ou serialização.
 */
public enum Protocolo {

    INSTANCIA;

    private final AtomicInteger ultimo = new AtomicInteger();

    public String proximo() {
        return "VIGIA-%04d".formatted(ultimo.incrementAndGet());
    }
}
