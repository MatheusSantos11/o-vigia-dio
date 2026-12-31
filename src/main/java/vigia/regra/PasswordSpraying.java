package vigia.regra;

import static java.util.stream.Collectors.joining;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import vigia.alerta.Alerta;
import vigia.alerta.Gravidade;
import vigia.log.Historico;
import vigia.log.TentativaDeLogin;

/**
 * Poucas senhas contra muitas contas. Cada conta recebe tão poucos erros que a regra de força bruta não percebe; o que
 * denuncia o ataque é a quantidade de contas.
 */
public final class PasswordSpraying extends Regra {

    private static final int CONTAS_NO_RESUMO = 5;

    private final Limites limites;

    public PasswordSpraying(Limites limites) {
        this.limites = limites;
    }

    @Override
    public Optional<Alerta> avaliar(Historico historico) {
        Map<String, LocalDateTime> ultimoErroPorConta = new HashMap<>();
        for (TentativaDeLogin falha : historico.falhas()) {
            LocalDateTime inicioDaJanela = falha.momento().minus(limites.janela());
            ultimoErroPorConta.put(falha.usuario(), falha.momento());
            ultimoErroPorConta.values().removeIf(momento -> momento.isBefore(inicioDaJanela));

            if (ultimoErroPorConta.size() >= limites.usuarios()) {
                return Optional.of(Alerta.abrir(
                        falha, Gravidade.ALTA, "Password spraying", "T1110.003", descreverContas(historico)));
            }
        }
        return passarAdiante(historico);
    }

    private static String descreverContas(Historico historico) {
        List<String> contas = historico.falhas().stream().map(TentativaDeLogin::usuario).distinct().toList();
        String amostra = contas.stream().limit(CONTAS_NO_RESUMO).collect(joining(", "));
        int restantes = contas.size() - CONTAS_NO_RESUMO;
        return "Testou %d contas: %s%s.".formatted(contas.size(), amostra, restantes > 0 ? " e mais " + restantes : "");
    }
}
