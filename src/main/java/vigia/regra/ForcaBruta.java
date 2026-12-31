package vigia.regra;

import static java.util.Comparator.comparingInt;
import static java.util.stream.Collectors.groupingBy;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import vigia.alerta.Alerta;
import vigia.alerta.Gravidade;
import vigia.log.Historico;
import vigia.log.TentativaDeLogin;

/** Muitas senhas contra a mesma conta em pouco tempo. */
public final class ForcaBruta extends Regra {

    private final Limites limites;

    public ForcaBruta(Limites limites) {
        this.limites = limites;
    }

    @Override
    public Optional<Alerta> avaliar(Historico historico) {
        List<List<TentativaDeLogin>> errosPorConta = historico.falhas().stream()
                .collect(groupingBy(TentativaDeLogin::usuario))
                .values().stream()
                .sorted(comparingInt((List<TentativaDeLogin> erros) -> erros.size()).reversed())
                .toList();

        for (List<TentativaDeLogin> erros : errosPorConta) {
            Optional<TentativaDeLogin> gatilho = encontrarGatilho(erros);
            if (gatilho.isPresent()) {
                return Optional.of(Alerta.abrir(
                        gatilho.get(), Gravidade.ALTA, "Força bruta", "T1110.001",
                        "%d senhas erradas para '%s'.".formatted(erros.size(), gatilho.get().usuario())));
            }
        }
        return passarAdiante(historico);
    }

    /** A tentativa que completou o limite de erros dentro da janela, se houver. */
    private Optional<TentativaDeLogin> encontrarGatilho(List<TentativaDeLogin> erros) {
        for (int ultimo = limites.falhas() - 1; ultimo < erros.size(); ultimo++) {
            int primeiro = ultimo - limites.falhas() + 1;
            LocalDateTime fimDaJanela = erros.get(primeiro).momento().plus(limites.janela());
            if (!erros.get(ultimo).momento().isAfter(fimDaJanela)) {
                return Optional.of(erros.get(ultimo));
            }
        }
        return Optional.empty();
    }
}
