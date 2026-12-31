package vigia;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import vigia.bloqueio.Bloqueio;
import vigia.bloqueio.BloqueioFail2ban;
import vigia.bloqueio.BloqueioIptables;
import vigia.bloqueio.BloqueioUfw;
import vigia.regra.Limites;

/** O que a pessoa pediu na linha de comando. */
public record Opcoes(
        List<String> logs, Limites limites, Set<String> ipsConfiaveis, Bloqueio bloqueio, Optional<Path> json) {

    public static final String AJUDA = """
            Uso: java -jar vigia.jar [opções] LOG...

              LOG               arquivo de log do SSH, ou - para ler da entrada padrão
              --confiar IP      nunca alerta sobre este IP (pode repetir)
              --bloqueio NOME   comando sugerido: ufw, iptables ou fail2ban (padrão: ufw)
              --json ARQUIVO    grava também os alertas em JSON, um por linha
              --falhas N        senhas erradas que indicam força bruta (padrão: 5)
              --usuarios N      contas testadas que indicam password spraying (padrão: 4)
              --janela MINUTOS  intervalo considerado (padrão: 10)
              --ajuda           mostra esta mensagem
            """;

    /** Interpreta os argumentos. Lança {@link IllegalArgumentException} com uma explicação se algo estiver errado. */
    public static Opcoes ler(String... argumentos) {
        List<String> logs = new ArrayList<>();
        Set<String> ipsConfiaveis = new HashSet<>();
        Bloqueio bloqueio = new BloqueioUfw();
        Path json = null;
        int falhas = Limites.PADRAO.falhas();
        int usuarios = Limites.PADRAO.usuarios();
        Duration janela = Limites.PADRAO.janela();

        Iterator<String> resto = List.of(argumentos).iterator();
        while (resto.hasNext()) {
            String argumento = resto.next();
            switch (argumento) {
                case "--confiar" -> ipsConfiaveis.add(ip(argumento, resto));
                case "--bloqueio" -> bloqueio = bloqueio(valor(argumento, resto));
                case "--json" -> json = Path.of(valor(argumento, resto));
                case "--falhas" -> falhas = numero(argumento, resto);
                case "--usuarios" -> usuarios = numero(argumento, resto);
                case "--janela" -> janela = Duration.ofMinutes(numero(argumento, resto));
                default -> {
                    if (argumento.startsWith("--")) {
                        throw new IllegalArgumentException("Opção desconhecida: " + argumento);
                    }
                    logs.add(argumento);
                }
            }
        }
        if (logs.isEmpty()) {
            throw new IllegalArgumentException("Faltou dizer qual log analisar.");
        }
        return new Opcoes(
                logs, new Limites(falhas, usuarios, janela), ipsConfiaveis, bloqueio, Optional.ofNullable(json));
    }

    private static Bloqueio bloqueio(String nome) {
        return switch (nome) {
            case "ufw" -> new BloqueioUfw();
            case "iptables" -> new BloqueioIptables();
            case "fail2ban" -> new BloqueioFail2ban();
            default -> throw new IllegalArgumentException("Bloqueio desconhecido: " + nome);
        };
    }

    private static String valor(String opcao, Iterator<String> resto) {
        if (!resto.hasNext()) {
            throw new IllegalArgumentException("Faltou o valor de " + opcao + ".");
        }
        return resto.next();
    }

    private static String ip(String opcao, Iterator<String> resto) {
        String valor = valor(opcao, resto);
        if (!valor.matches("[\\da-fA-F.:]+")) {
            throw new IllegalArgumentException(opcao + " espera um IP, como 192.168.0.10, e recebeu: " + valor);
        }
        return valor;
    }

    private static int numero(String opcao, Iterator<String> resto) {
        String valor = valor(opcao, resto);
        if (!valor.matches("[1-9]\\d{0,5}")) {
            throw new IllegalArgumentException(opcao + " espera um número a partir de 1 e recebeu: " + valor);
        }
        return Integer.parseInt(valor);
    }
}
