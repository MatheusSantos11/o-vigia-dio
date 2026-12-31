package vigia.regra;

import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;

import vigia.alerta.Alerta;
import vigia.alerta.Gravidade;
import vigia.log.Historico;
import vigia.log.TentativaDeLogin;

/**
 * O pior caso: o IP errou várias senhas e depois entrou. Vem antes da força bruta porque, se alguém já entrou, avisar
 * só das tentativas esconderia o principal.
 */
public final class EntradaAposFalhas extends Regra {

    private final Limites limites;

    public EntradaAposFalhas(Limites limites) {
        this.limites = limites;
    }

    @Override
    public Optional<Alerta> avaliar(Historico historico) {
        Deque<LocalDateTime> errosRecentes = new ArrayDeque<>();
        for (TentativaDeLogin tentativa : historico.tentativas()) {
            LocalDateTime inicioDaJanela = tentativa.momento().minus(limites.janela());
            while (!errosRecentes.isEmpty() && errosRecentes.peek().isBefore(inicioDaJanela)) {
                errosRecentes.remove();
            }
            if (!tentativa.entrou()) {
                errosRecentes.add(tentativa.momento());
            } else if (errosRecentes.size() >= limites.falhas()) {
                return Optional.of(Alerta.abrir(
                        tentativa, Gravidade.CRITICA, "Entrada após várias falhas", "T1078",
                        "Entrou como '%s' depois de %d senhas erradas. Encerre a sessão e troque a senha."
                                .formatted(tentativa.usuario(), errosRecentes.size())));
            }
        }
        return passarAdiante(historico);
    }
}
