package vigia.bloqueio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import vigia.alerta.Alerta;
import vigia.alerta.Gravidade;

class BloqueioTest {

    private static final String IPV4 = "203.0.113.45";
    private static final String IPV6 = "2001:db8::17";

    private static Alerta alerta(String ip, Gravidade gravidade) {
        return new Alerta("VIGIA-0001", LocalDateTime.of(2026, 12, 31, 2, 14), ip, gravidade, "", "", "");
    }

    @Test
    void cadaFerramentaTemSuaSintaxe() {
        assertEquals("sudo ufw prepend deny from 203.0.113.45", new BloqueioUfw().comandoPara(IPV4));
        assertEquals("sudo iptables -I INPUT -s 203.0.113.45 -j DROP", new BloqueioIptables().comandoPara(IPV4));
        assertEquals("sudo fail2ban-client set sshd banip 203.0.113.45", new BloqueioFail2ban().comandoPara(IPV4));
    }

    @Test
    void iptablesUsaOutroProgramaParaIpv6() {
        assertEquals("sudo ip6tables -I INPUT -s 2001:db8::17 -j DROP", new BloqueioIptables().comandoPara(IPV6));
    }

    @Test
    void planoSoIncluiAlertasQuePedemBloqueio() {
        PlanoDeBloqueio plano = new PlanoDeBloqueio(ip -> "bloqueia " + ip);

        plano.aoReceber(alerta("198.51.100.9", Gravidade.BAIXA));
        plano.aoReceber(alerta(IPV4, Gravidade.ALTA));
        plano.aoReceber(alerta(IPV6, Gravidade.CRITICA));

        assertEquals(List.of("bloqueia " + IPV4, "bloqueia " + IPV6), plano.comandos());
    }
}
