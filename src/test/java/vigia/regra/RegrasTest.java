package vigia.regra;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;

import vigia.alerta.Alerta;
import vigia.alerta.Gravidade;
import vigia.log.Historico;
import vigia.log.TentativaDeLogin;

/** Os limites dos testes são os padrões: 5 erros ou 4 contas em 10 minutos. */
class RegrasTest {

    private static final LocalDateTime INICIO = LocalDateTime.of(2026, 12, 31, 3, 0);
    private static final String IP = "203.0.113.45";
    private static final int UM_MINUTO = 60;

    private final List<TentativaDeLogin> tentativas = new ArrayList<>();

    private final Regra cadeia = Regra.encadear(
            new IpConfiavel(Set.of("192.168.0.10")),
            new EntradaAposFalhas(Limites.PADRAO),
            new ForcaBruta(Limites.PADRAO),
            new PasswordSpraying(Limites.PADRAO),
            new Sondagem());

    private void erra(String usuario, int segundo) {
        tentativas.add(new TentativaDeLogin(INICIO.plusSeconds(segundo), IP, usuario, true, false));
    }

    private void erraVarias(int vezes, String usuario, int intervalo) {
        for (int i = 0; i < vezes; i++) {
            erra(usuario, i * intervalo);
        }
    }

    private void entra(String usuario, int segundo) {
        tentativas.add(new TentativaDeLogin(INICIO.plusSeconds(segundo), IP, usuario, true, true));
    }

    private Optional<Alerta> avaliar() {
        return cadeia.avaliar(new Historico(IP, tentativas));
    }

    @Test
    void cincoErrosNaMesmaContaSaoForcaBruta() {
        erraVarias(5, "root", 10);

        Alerta alerta = avaliar().orElseThrow();

        assertEquals("Força bruta", alerta.titulo());
        assertEquals(Gravidade.ALTA, alerta.gravidade());
        assertEquals(INICIO.plusSeconds(40), alerta.momento());
        assertEquals("5 senhas erradas para 'root'.", alerta.motivo());
    }

    @Test
    void quatroErrosAindaPodemSerEngano() {
        erraVarias(4, "root", 10);

        assertTrue(avaliar().isEmpty());
    }

    @Test
    void oUltimoSegundoDaJanelaAindaConta() {
        erraVarias(4, "root", 1);
        erra("root", 10 * UM_MINUTO);

        assertEquals("Força bruta", avaliar().orElseThrow().titulo());
    }

    @Test
    void errosEspalhadosNoTempoNaoSaoForcaBruta() {
        erraVarias(20, "root", 3 * UM_MINUTO);

        assertTrue(avaliar().isEmpty());
    }

    @Test
    void forcaBrutaDestacaAContaMaisAtacada() {
        erraVarias(6, "admin", 5);
        erraVarias(30, "root", 5);

        assertEquals("30 senhas erradas para 'root'.", avaliar().orElseThrow().motivo());
    }

    @Test
    void umErroEmCadaUmaDeQuatroContasEPasswordSpraying() {
        erra("ana", 0);
        erra("bia", 20);
        erra("caio", 40);
        erra("davi", 60);

        Alerta alerta = avaliar().orElseThrow();

        assertEquals("Password spraying", alerta.titulo());
        assertEquals("Testou 4 contas: ana, bia, caio, davi.", alerta.motivo());
    }

    @Test
    void contasTestadasLongeUmaDaOutraNaoSaoPasswordSpraying() {
        erra("ana", 0);
        erra("bia", 4 * UM_MINUTO);
        erra("caio", 8 * UM_MINUTO);
        erra("davi", 12 * UM_MINUTO);

        assertTrue(avaliar().isEmpty());
    }

    @Test
    void entrarDepoisDeCincoErrosECritico() {
        erraVarias(5, "root", 10);
        entra("root", 50);

        Alerta alerta = avaliar().orElseThrow();

        assertEquals(Gravidade.CRITICA, alerta.gravidade());
        assertEquals(
                "Entrou como 'root' depois de 5 senhas erradas. Encerre a sessão e troque a senha.",
                alerta.motivo());
    }

    @Test
    void entrarMuitoDepoisDosErrosNaoECritico() {
        erraVarias(5, "root", 10);
        entra("root", 15 * UM_MINUTO);

        assertEquals("Força bruta", avaliar().orElseThrow().titulo());
    }

    @Test
    void aOrdemDasLinhasNaoImporta() {
        entra("root", 50);
        erraVarias(5, "root", 10);

        assertEquals(Gravidade.CRITICA, avaliar().orElseThrow().gravidade());
    }

    @Test
    void acertarASenhaNoFimDeUmPasswordSprayingTambemECritico() {
        List.of("ana", "bia", "caio", "davi", "eva").forEach(conta -> erra(conta, 10));
        entra("fabio", 20);

        assertEquals(Gravidade.CRITICA, avaliar().orElseThrow().gravidade());
    }

    @Test
    void errarUmaVezEDepoisEntrarENormal() {
        erra("ana", 0);
        entra("ana", 5);

        assertTrue(avaliar().isEmpty());
    }

    @Test
    void contaInexistenteSemInsistenciaTemGravidadeBaixa() {
        tentativas.add(new TentativaDeLogin(INICIO, IP, "pi", false, false));

        Alerta alerta = avaliar().orElseThrow();

        assertEquals("Sondagem de conta", alerta.titulo());
        assertEquals(Gravidade.BAIXA, alerta.gravidade());
    }

    @Test
    void ipConfiavelEncerraACadeiaSemAlerta() {
        erraVarias(50, "root", 1);

        assertTrue(cadeia.avaliar(new Historico("192.168.0.10", tentativas)).isEmpty());
    }

    @Test
    void aOrdemDaCadeiaDefineAPrioridade() {
        erraVarias(5, "root", 10);
        entra("root", 50);
        Regra invertida = Regra.encadear(new ForcaBruta(Limites.PADRAO), new EntradaAposFalhas(Limites.PADRAO));

        assertEquals("Entrada após várias falhas", avaliar().orElseThrow().titulo());
        assertEquals("Força bruta", invertida.avaliar(new Historico(IP, tentativas)).orElseThrow().titulo());
    }

    @Test
    void regraNovaEntraNaCadeiaSemMexerNasOutras() {
        class LoginDeMadrugada extends Regra {
            @Override
            public Optional<Alerta> avaliar(Historico historico) {
                return historico.tentativas().stream()
                        .filter(tentativa -> tentativa.entrou() && tentativa.momento().getHour() < 5)
                        .findFirst()
                        .map(t -> Alerta.abrir(t, Gravidade.BAIXA, "Login de madrugada", "T1078", "Entrou às 3h."))
                        .or(() -> passarAdiante(historico));
            }
        }
        entra("ana", 0);
        Regra comRegraNova = Regra.encadear(new ForcaBruta(Limites.PADRAO), new LoginDeMadrugada(), new Sondagem());

        assertEquals("Login de madrugada", comRegraNova.avaliar(new Historico(IP, tentativas)).orElseThrow().titulo());
    }
}
