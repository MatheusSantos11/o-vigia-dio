package vigia.bloqueio;

/** Usa o iptables direto, que tem um programa para endereços IPv4 e outro para IPv6. */
public final class BloqueioIptables implements Bloqueio {

    @Override
    public String comandoPara(String ip) {
        String programa = ip.contains(":") ? "ip6tables" : "iptables";
        return "sudo " + programa + " -I INPUT -s " + ip + " -j DROP";
    }
}
