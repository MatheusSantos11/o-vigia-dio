package vigia.bloqueio;

import java.util.ArrayList;
import java.util.List;

import vigia.alerta.Alerta;
import vigia.alerta.OuvinteDeAlertas;

/**
 * Junta os comandos que bloqueiam os IPs dos alertas graves. É mais um ouvinte da central (<b>Observer</b>) e usa a
 * forma de bloqueio que recebeu (<b>Strategy</b>). Só sugere: quem decide rodar é a pessoa.
 */
public final class PlanoDeBloqueio implements OuvinteDeAlertas {

    private final Bloqueio bloqueio;
    private final List<String> comandos = new ArrayList<>();

    public PlanoDeBloqueio(Bloqueio bloqueio) {
        this.bloqueio = bloqueio;
    }

    @Override
    public void aoReceber(Alerta alerta) {
        if (alerta.gravidade().pedeBloqueio()) {
            comandos.add(bloqueio.comandoPara(alerta.ip()));
        }
    }

    public List<String> comandos() {
        return List.copyOf(comandos);
    }
}
