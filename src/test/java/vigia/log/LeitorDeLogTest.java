package vigia.log;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class LeitorDeLogTest {

    private final LeitorDeLog leitor = new LeitorDeLog(LocalDate.of(2026, 12, 31));

    private List<TentativaDeLogin> ler(String linha) {
        return leitor.ler(linha).toList();
    }

    @Test
    void leSenhaErradaDeContaQueNaoExiste() {
        TentativaDeLogin tentativa = ler("2026-12-31T02:14:07.358351-03:00 servidor sshd[1912]: "
                + "Failed password for invalid user admin from 203.0.113.45 port 51234 ssh2").get(0);

        assertEquals(LocalDateTime.of(2026, 12, 31, 2, 14, 7), tentativa.momento());
        assertEquals("203.0.113.45", tentativa.ip());
        assertEquals("admin", tentativa.usuario());
        assertFalse(tentativa.usuarioExiste());
        assertFalse(tentativa.entrou());
    }

    @Test
    void leEntradaComSenhaVindaDeIpv6() {
        TentativaDeLogin tentativa = ler("Dec 31 02:14:07 servidor sshd-session[1912]: "
                + "Accepted password for ana from 2001:db8::17 port 51234 ssh2").get(0);

        assertEquals(LocalDateTime.of(2026, 12, 31, 2, 14, 7), tentativa.momento());
        assertEquals("2001:db8::17", tentativa.ip());
        assertTrue(tentativa.usuarioExiste());
        assertTrue(tentativa.entrou());
    }

    @Test
    void descartaONomeDaInterfaceNoIpv6DaRedeLocal() {
        TentativaDeLogin tentativa = ler("Dec 31 02:14:07 servidor sshd[1912]: "
                + "Failed password for ana from fe80::1c2d%eth0 port 51234 ssh2").get(0);

        assertEquals("fe80::1c2d", tentativa.ip());
    }

    @ParameterizedTest(name = "lido em {0}, \"{1}\" é de {2}")
    @CsvSource({
        "2026-12-31, Dec 31, 2026-12-31",
        "2027-01-01, Dec 31, 2026-12-31",
        "2027-01-01, Jan  1, 2027-01-01",
        "2026-12-31, Jan  1, 2027-01-01", // Servidor em outro fuso, onde já é dia 1º.
        "2027-03-01, Feb 29, 2024-02-29",
    })
    void descobreOAnoQueOLogNaoTraz(LocalDate hoje, String diaNoLog, LocalDate esperado) {
        String linha = diaNoLog + " 00:30:00 servidor sshd[1]: Failed password for root from 203.0.113.45 port 1 ssh2";

        LocalDateTime momento = new LeitorDeLog(hoje).ler(linha).toList().get(0).momento();

        assertEquals(esperado, momento.toLocalDate());
    }

    @Test
    void contaAsRepeticoesQueOServidorResumiu() {
        assertEquals(3, ler("Dec 31 02:14:13 servidor sshd[1912]: message repeated 3 times: "
                + "[ Failed password for root from 203.0.113.45 port 51234 ssh2]").size());
    }

    @Test
    void nomeDeUsuarioMaliciosoNaoIncriminaOutroIp() {
        TentativaDeLogin tentativa = ler("Dec 31 02:14:07 servidor sshd[1912]: Failed password for invalid user "
                + "x from 8.8.8.8 port 22 ssh2 from 203.0.113.45 port 51234 ssh2").get(0);

        assertEquals("203.0.113.45", tentativa.ip());
        assertEquals("x from 8.8.8.8 port 22 ssh2", tentativa.usuario());
    }

    @Test
    void codigoDeCorNoNomeDeUsuarioNaoChegaAoTerminal() {
        TentativaDeLogin tentativa = ler("Dec 31 02:14:07 servidor sshd[1912]: Failed password for invalid user "
                + "\u001b[31mroot from 203.0.113.45 port 51234 ssh2").get(0);

        assertEquals("?[31mroot", tentativa.usuario());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "",
        "Dec 31 02:17:01 servidor CRON[2025]: pam_unix(cron:session): session opened for user root(uid=0)",
        "Dec 31 02:14:07 servidor sshd[1912]: Invalid user admin from 203.0.113.45 port 51234",
        "Dec 31 02:14:07 servidor sshd[1912]: Accepted publickey for ana from 192.168.0.10 port 51234 ssh2: ED25519 x",
        "Dec 31 02:14:07 servidor app[7]: sshd[1912]: Failed password for root from 203.0.113.45 port 51234 ssh2",
        "Dec 31 02:14:07 servidor sshd[1912]: Failed password for root from 1.2.3.4;reboot port 51234 ssh2",
        "Dec 99 02:14:07 servidor sshd[1912]: Failed password for root from 203.0.113.45 port 51234 ssh2",
        "2026-13-45T02:14:07-03:00 servidor sshd[1912]: Failed password for root from 203.0.113.45 port 51234 ssh2",
    })
    void ignoraOQueNaoELoginComSenha(String linha) {
        assertTrue(ler(linha).isEmpty());
    }
}
