package vigia.alerta;

import java.util.ArrayList;
import java.util.List;

/**
 * Padrão <b>Observer</b>, do lado de quem avisa: repassa cada alerta a todos os inscritos sem saber o que eles fazem
 * com a notícia. Para mandar alertas também por e-mail ou Discord, basta inscrever mais um ouvinte.
 */
public final class CentralDeAlertas {

    private final List<OuvinteDeAlertas> ouvintes = new ArrayList<>();

    public void inscrever(OuvinteDeAlertas ouvinte) {
        ouvintes.add(ouvinte);
    }

    public void publicar(Alerta alerta) {
        ouvintes.forEach(ouvinte -> ouvinte.aoReceber(alerta));
    }
}
