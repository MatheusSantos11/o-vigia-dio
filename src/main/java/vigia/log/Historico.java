package vigia.log;

import java.util.Comparator;
import java.util.List;

/** Tudo o que um mesmo IP tentou, em ordem de tempo. É o que circula pela cadeia de regras. */
public record Historico(String ip, List<TentativaDeLogin> tentativas) {

    public Historico {
        tentativas = tentativas.stream()
                .sorted(Comparator.comparing(TentativaDeLogin::momento))
                .toList();
    }

    /** Só as tentativas com senha errada. */
    public List<TentativaDeLogin> falhas() {
        return tentativas.stream().filter(tentativa -> !tentativa.entrou()).toList();
    }
}
