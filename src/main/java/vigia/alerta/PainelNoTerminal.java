package vigia.alerta;

import java.io.PrintStream;
import java.time.format.DateTimeFormatter;

/** Mostra cada alerta na tela assim que ele é publicado. */
public final class PainelNoTerminal implements OuvinteDeAlertas {

    private static final DateTimeFormatter DIA_E_HORA = DateTimeFormatter.ofPattern("dd/MM HH:mm:ss");

    private final PrintStream saida;

    public PainelNoTerminal(PrintStream saida) {
        this.saida = saida;
    }

    @Override
    public void aoReceber(Alerta alerta) {
        saida.printf("%-9s  %s  %s  %s  %s (%s)%n",
                "[" + alerta.gravidade() + "]",
                alerta.protocolo(),
                alerta.momento().format(DIA_E_HORA),
                alerta.ip(),
                alerta.titulo(),
                alerta.tecnica());
        saida.printf("           %s%n%n", alerta.motivo());
    }
}
