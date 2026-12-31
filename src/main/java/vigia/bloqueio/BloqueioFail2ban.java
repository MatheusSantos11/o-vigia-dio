package vigia.bloqueio;

/** Pede ao fail2ban que aplique o banimento. Ele mesmo desfaz o bloqueio quando o tempo configurado acaba. */
public final class BloqueioFail2ban implements Bloqueio {

    @Override
    public String comandoPara(String ip) {
        return "sudo fail2ban-client set sshd banip " + ip;
    }
}
