package vigia.alerta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AlertasTest {

    private static final Alerta ALERTA = new Alerta(
            "VIGIA-0042", LocalDateTime.of(2026, 12, 31, 2, 14), "203.0.113.45",
            Gravidade.CRITICA, "Entrada após várias falhas", "T1078", "Entrou como 'a\"b\\c'.");

    @Test
    void todosOsInscritosRecebemOMesmoAlerta() {
        List<Alerta> primeiro = new ArrayList<>();
        List<Alerta> segundo = new ArrayList<>();
        CentralDeAlertas central = new CentralDeAlertas();
        central.inscrever(primeiro::add);
        central.inscrever(segundo::add);

        central.publicar(ALERTA);

        assertSame(ALERTA, primeiro.get(0));
        assertSame(ALERTA, segundo.get(0));
    }

    @Test
    void protocoloNuncaSeRepeteMesmoComVariasThreads() {
        long diferentes = IntStream.range(0, 10_000).parallel()
                .mapToObj(i -> Protocolo.INSTANCIA.proximo())
                .distinct()
                .count();

        assertEquals(10_000, diferentes);
    }

    @Test
    void painelMostraOAlertaEmDuasLinhas() {
        ByteArrayOutputStream tela = new ByteArrayOutputStream();

        new PainelNoTerminal(new PrintStream(tela, true, StandardCharsets.UTF_8)).aoReceber(ALERTA);

        assertEquals(List.of(
                "[CRÍTICA]  VIGIA-0042  31/12 02:14:00  203.0.113.45  Entrada após várias falhas (T1078)",
                "           Entrou como 'a\"b\\c'.",
                ""), tela.toString(StandardCharsets.UTF_8).lines().toList());
    }

    @Test
    void arquivoJsonEscapaOQueQuebrariaOFormato(@TempDir Path pasta) throws IOException {
        Path arquivo = pasta.resolve("alertas.jsonl");

        new ArquivoJson(arquivo).aoReceber(ALERTA);

        assertEquals("{\"protocolo\":\"VIGIA-0042\",\"momento\":\"2026-12-31T02:14:00\",\"ip\":\"203.0.113.45\","
                + "\"gravidade\":\"CRITICA\",\"titulo\":\"Entrada após várias falhas\",\"tecnica\":\"T1078\","
                + "\"motivo\":\"Entrou como 'a\\\"b\\\\c'.\"}\n", Files.readString(arquivo));
    }

    @Test
    void arquivoJsonNaoApagaUmArquivoQueJaExiste(@TempDir Path pasta) throws IOException {
        Path arquivo = Files.writeString(pasta.resolve("importante.log"), "não me apague");

        assertThrows(FileAlreadyExistsException.class, () -> new ArquivoJson(arquivo));
        assertEquals("não me apague", Files.readString(arquivo));
    }
}
