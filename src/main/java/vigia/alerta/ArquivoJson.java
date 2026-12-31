package vigia.alerta;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.format.DateTimeFormatter;

/** Grava um alerta por linha em JSON (formato JSON Lines), para outra ferramenta importar. */
public final class ArquivoJson implements OuvinteDeAlertas {

    private final Path arquivo;

    /** Cria o arquivo. Se ele já existir, falha em vez de apagar o conteúdo. */
    public ArquivoJson(Path arquivo) throws IOException {
        this.arquivo = Files.createFile(arquivo);
    }

    @Override
    public void aoReceber(Alerta alerta) {
        String linha = String.join(",",
                campo("protocolo", alerta.protocolo()),
                campo("momento", alerta.momento().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)),
                campo("ip", alerta.ip()),
                campo("gravidade", alerta.gravidade().name()),
                campo("titulo", alerta.titulo()),
                campo("tecnica", alerta.tecnica()),
                campo("motivo", alerta.motivo()));
        try {
            Files.writeString(arquivo, "{" + linha + "}\n", StandardOpenOption.APPEND);
        } catch (IOException erro) {
            throw new UncheckedIOException(erro);
        }
    }

    /** Escreve {@code "nome":"valor"}, com escape dos caracteres que quebrariam o JSON. */
    private static String campo(String nome, String valor) {
        StringBuilder json = new StringBuilder("\"" + nome + "\":\"");
        for (char letra : valor.toCharArray()) {
            if (letra == '"' || letra == '\\') {
                json.append('\\').append(letra);
            } else if (letra < ' ') {
                json.append("\\u%04x".formatted((int) letra));
            } else {
                json.append(letra);
            }
        }
        return json.append('"').toString();
    }
}
