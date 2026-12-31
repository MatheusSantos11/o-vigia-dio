package vigia.regra;

import java.util.Optional;
import java.util.Set;

import vigia.alerta.Alerta;
import vigia.log.Historico;

/**
 * Primeira da cadeia: encerra o caso sem alerta quando o IP está na lista de confiança. Evita que o Vigia sugira
 * bloquear a máquina de quem administra o servidor.
 */
public final class IpConfiavel extends Regra {

    private final Set<String> confiaveis;

    public IpConfiavel(Set<String> confiaveis) {
        this.confiaveis = Set.copyOf(confiaveis);
    }

    @Override
    public Optional<Alerta> avaliar(Historico historico) {
        return confiaveis.contains(historico.ip()) ? Optional.empty() : passarAdiante(historico);
    }
}
