package vigia;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import vigia.alerta.ArquivoJson;
import vigia.alerta.PainelNoTerminal;
import vigia.bloqueio.PlanoDeBloqueio;

/** Linha de comando. Monta as peças e deixa o trabalho com a facade {@link Vigia}. */
public final class Main {

    private static final PrintStream SAIDA = comAcentos(System.out);
    private static final PrintStream ERRO = comAcentos(System.err);

    private Main() {
    }

    public static void main(String[] argumentos) {
        if (List.of(argumentos).contains("--ajuda")) {
            SAIDA.print(Opcoes.AJUDA);
            return;
        }
        try {
            executar(Opcoes.ler(argumentos));
        } catch (IllegalArgumentException erro) {
            ERRO.println(erro.getMessage() + "\n\n" + Opcoes.AJUDA);
            System.exit(2);
        } catch (IOException erro) {
            ERRO.println(explicar(erro));
            System.exit(1);
        } catch (UncheckedIOException erro) {
            ERRO.println(explicar(erro.getCause()));
            System.exit(1);
        }
    }

    private static void executar(Opcoes opcoes) throws IOException {
        // Abre todos os logs antes de qualquer outra coisa, para um nome errado aparecer logo.
        List<Stream<String>> logs = new ArrayList<>();
        for (String log : opcoes.logs()) {
            logs.add(abrir(log));
        }

        PlanoDeBloqueio plano = new PlanoDeBloqueio(opcoes.bloqueio());
        Vigia vigia = new Vigia(opcoes.limites(), opcoes.ipsConfiaveis())
                .avisar(new PainelNoTerminal(SAIDA))
                .avisar(plano);
        if (opcoes.json().isPresent()) {
            vigia.avisar(new ArquivoJson(opcoes.json().get()));
        }

        Resumo resumo = vigia.analisar(logs.stream().flatMap(linhas -> linhas));
        mostrar(resumo, plano);
    }

    private static void mostrar(Resumo resumo, PlanoDeBloqueio plano) {
        if (resumo.tentativas() == 0) {
            SAIDA.println("Nenhum login com senha neste log. É o esperado se o servidor só aceita chave;"
                    + " se não for o caso, confira se este é o log do SSH.");
            return;
        }
        SAIDA.printf("Tentativas de login com senha: %d. IPs: %d. Alertas: %d.%n",
                resumo.tentativas(), resumo.ips(), resumo.alertas());
        if (!plano.comandos().isEmpty()) {
            SAIDA.println();
            SAIDA.println("Para bloquear os IPs dos alertas graves, confira a lista e rode no servidor:");
            plano.comandos().forEach(comando -> SAIDA.println("  " + comando));
        }
    }

    /** O sshd só escreve ASCII, mas outros programas nem sempre. Em ISO-8859-1 nenhum byte interrompe a leitura. */
    private static Stream<String> abrir(String log) throws IOException {
        if (log.equals("-")) {
            return new BufferedReader(new InputStreamReader(System.in, StandardCharsets.ISO_8859_1)).lines();
        }
        return Files.lines(Path.of(log), StandardCharsets.ISO_8859_1);
    }

    /** Em servidores com LANG=C, o Java usaria ASCII e trocaria os acentos por "?". Nesse caso, escreve em UTF-8. */
    private static PrintStream comAcentos(PrintStream destino) {
        Charset doSistema = Charset.forName(System.getProperty("native.encoding"));
        return doSistema.equals(StandardCharsets.US_ASCII)
                ? new PrintStream(destino, true, StandardCharsets.UTF_8)
                : destino;
    }

    private static String explicar(IOException erro) {
        if (erro instanceof NoSuchFileException) {
            return "Arquivo não encontrado: " + erro.getMessage();
        }
        if (erro instanceof AccessDeniedException) {
            return "Sem permissão para abrir " + erro.getMessage() + ". No servidor, tente com sudo.";
        }
        if (erro instanceof FileAlreadyExistsException) {
            return "O arquivo " + erro.getMessage() + " já existe. Escolha outro nome para não apagar o que está nele.";
        }
        return "Erro de leitura ou gravação: " + erro.getMessage();
    }
}
