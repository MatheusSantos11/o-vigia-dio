package vigia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import vigia.bloqueio.BloqueioFail2ban;
import vigia.bloqueio.BloqueioUfw;
import vigia.regra.Limites;

class OpcoesTest {

    @Test
    void soOLogJaBasta() {
        Opcoes opcoes = Opcoes.ler("auth.log");

        assertEquals(List.of("auth.log"), opcoes.logs());
        assertEquals(Limites.PADRAO, opcoes.limites());
        assertEquals(Set.of(), opcoes.ipsConfiaveis());
        assertInstanceOf(BloqueioUfw.class, opcoes.bloqueio());
        assertEquals(Optional.empty(), opcoes.json());
    }

    @Test
    void leTodasAsOpcoes() {
        Opcoes opcoes = Opcoes.ler(
                "--confiar", "192.168.0.10", "--confiar", "2001:db8::1", "--bloqueio", "fail2ban",
                "--json", "alertas.jsonl", "--falhas", "8", "--usuarios", "3", "--janela", "30",
                "auth.log.1", "auth.log");

        assertEquals(List.of("auth.log.1", "auth.log"), opcoes.logs());
        assertEquals(new Limites(8, 3, Duration.ofMinutes(30)), opcoes.limites());
        assertEquals(Set.of("192.168.0.10", "2001:db8::1"), opcoes.ipsConfiaveis());
        assertInstanceOf(BloqueioFail2ban.class, opcoes.bloqueio());
        assertEquals(Optional.of(Path.of("alertas.jsonl")), opcoes.json());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "",
        "--falhas 5",
        "auth.log --falhas",
        "auth.log --falhas zero",
        "auth.log --falhas 0",
        "auth.log --janela -5",
        "auth.log --bloqueio windows",
        "auth.log --confiar servidor-da-ana",
        "auth.log --inexistente",
    })
    void recusaPedidoIncompletoOuInvalido(String argumentos) {
        String[] separados = argumentos.isEmpty() ? new String[0] : argumentos.split(" ");

        assertThrows(IllegalArgumentException.class, () -> Opcoes.ler(separados));
    }
}
