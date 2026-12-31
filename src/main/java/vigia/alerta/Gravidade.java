package vigia.alerta;

/** O quanto um alerta pede ação. */
public enum Gravidade {

    /** Vale registrar, mas pode ser só alguém que digitou errado. */
    BAIXA("BAIXA"),

    /** É ataque: vale bloquear o IP. */
    ALTA("ALTA"),

    /** O atacante pode já ter entrado: bloquear o IP e cuidar da conta. */
    CRITICA("CRÍTICA");

    private final String rotulo;

    Gravidade(String rotulo) {
        this.rotulo = rotulo;
    }

    public boolean pedeBloqueio() {
        return this != BAIXA;
    }

    @Override
    public String toString() {
        return rotulo;
    }
}
