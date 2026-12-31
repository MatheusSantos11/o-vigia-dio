package vigia.bloqueio;

/**
 * Firewall padrão do Ubuntu. O {@code prepend} põe a regra no topo: o ufw obedece à primeira que servir, e uma regra
 * "allow 22" anterior deixaria o IP passar.
 */
public final class BloqueioUfw implements Bloqueio {

    @Override
    public String comandoPara(String ip) {
        return "sudo ufw prepend deny from " + ip;
    }
}
