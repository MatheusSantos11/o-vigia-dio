package vigia.regra;

import java.util.Optional;

import vigia.alerta.Alerta;
import vigia.alerta.Gravidade;
import vigia.log.Historico;

/**
 * Última da cadeia: tentou uma conta que não existe, mas não insistiu. Pode ser só erro de digitação, então o alerta é
 * de gravidade baixa e não sugere bloqueio.
 */
public final class Sondagem extends Regra {

    @Override
    public Optional<Alerta> avaliar(Historico historico) {
        return historico.falhas().stream()
                .filter(falha -> !falha.usuarioExiste())
                .findFirst()
                .map(falha -> Alerta.abrir(
                        falha, Gravidade.BAIXA, "Sondagem de conta", "T1110",
                        "Tentou a conta '%s', que não existe.".formatted(falha.usuario())))
                .or(() -> passarAdiante(historico));
    }
}
