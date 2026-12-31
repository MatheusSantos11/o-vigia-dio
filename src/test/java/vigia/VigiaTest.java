package vigia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import vigia.regra.Limites;

/** Usa o programa como quem está de fora usaria: só pela facade. */
class VigiaTest {

    private final Map<String, String> alertasPorIp = new LinkedHashMap<>();

    private Resumo analisar(String log, String... ipsConfiaveis) throws IOException {
        try (Stream<String> linhas = Files.lines(Path.of(log))) {
            return new Vigia(Limites.PADRAO, Set.of(ipsConfiaveis))
                    .avisar(alerta -> alertasPorIp.put(alerta.ip(), alerta.titulo()))
                    .analisar(linhas);
        }
    }

    @Test
    void encontraOsAtaquesDoLogDeExemplo() throws IOException {
        Resumo resumo = analisar("exemplos/auth.log");

        assertEquals(Map.of(
                "198.51.100.9", "Sondagem de conta",
                "203.0.113.45", "Força bruta",
                "2001:db8:bad::17", "Password spraying",
                "198.51.100.77", "Entrada após várias falhas"), alertasPorIp);
        assertEquals(new Resumo(63, 5, 4), resumo);
    }

    /** O arquivo foi gravado por um OpenSSH 9.6 em laboratório, com um IP de loopback para cada tipo de visitante. */
    @Test
    void encontraOsAtaquesNoLogDeUmServidorDeVerdade() throws IOException {
        analisar("src/test/resources/openssh-9.6.log");

        assertEquals(Map.of(
                "127.0.0.2", "Entrada após várias falhas",
                "127.0.0.3", "Password spraying",
                "127.0.0.4", "Força bruta", // Usou o nome "x from 192.168.0.10 port 22 ssh2" para culpar outro IP.
                "127.0.0.6", "Força bruta",
                "127.0.0.7", "Sondagem de conta"), alertasPorIp);
    }

    @Test
    void ipConfiavelFicaDeFora() throws IOException {
        Resumo resumo = analisar("exemplos/auth.log", "203.0.113.45");

        assertEquals(3, resumo.alertas());
        assertFalse(alertasPorIp.containsKey("203.0.113.45"));
    }

    @Test
    void logSemLoginNaoGeraNada() {
        Resumo resumo = new Vigia(Limites.PADRAO, Set.of()).analisar(Stream.of("qualquer outra coisa", ""));

        assertEquals(new Resumo(0, 0, 0), resumo);
    }
}
