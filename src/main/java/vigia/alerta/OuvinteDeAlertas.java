package vigia.alerta;

/**
 * Padrão <b>Observer</b>: quem quer saber dos alertas implementa esta interface e se inscreve na
 * {@link CentralDeAlertas}.
 */
@FunctionalInterface
public interface OuvinteDeAlertas {

    void aoReceber(Alerta alerta);
}
