package vigia.regra;

import java.util.Optional;

import vigia.alerta.Alerta;
import vigia.log.Historico;

/**
 * Padrão <b>Chain of Responsibility</b>: cada regra examina o histórico de um IP e escolhe entre resolver o caso ali
 * mesmo ou passá-lo adiante. Quem resolve encerra a cadeia, então a ordem das regras define qual delas tem prioridade.
 */
public abstract class Regra {

    private Regra proxima;

    /** Liga as regras na ordem recebida e devolve a primeira, por onde os históricos entram. */
    public static Regra encadear(Regra primeira, Regra... demais) {
        Regra atual = primeira;
        for (Regra seguinte : demais) {
            atual.proxima = seguinte;
            atual = seguinte;
        }
        return primeira;
    }

    /** Devolve um alerta, ou vazio se o histórico não preocupa. */
    public abstract Optional<Alerta> avaliar(Historico historico);

    /** Entrega o histórico à próxima regra. No fim da cadeia, a conclusão é que não há nada de errado. */
    protected final Optional<Alerta> passarAdiante(Historico historico) {
        return proxima == null ? Optional.empty() : proxima.avaliar(historico);
    }
}
