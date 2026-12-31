package vigia.log;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.MonthDay;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAccessor;
import java.util.Collections;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Transforma linhas do log de SSH em {@link TentativaDeLogin}.
 *
 * <p>Entende os dois formatos de data do Linux: {@code Dec 31 19:42:01}, que não traz o ano, e
 * {@code 2026-12-31T19:42:01-03:00}, usado pelas versões mais novas do Ubuntu.
 */
public final class LeitorDeLog {

    /*
     * Quem ataca escolhe o nome de usuário, e esse nome vai parar no log. Por isso a expressão tem dois cuidados:
     *
     * 1. Ela precisa casar com a linha inteira, e depois do IP só aceita a porta e "ssh2". Assim vale o último
     *    " from ", que é o escrito pelo sshd: um usuário chamado "x from 8.8.8.8 port 22 ssh2" não consegue jogar a
     *    culpa no 8.8.8.8.
     * 2. O IP só aceita os caracteres de um IP, porque depois ele vira parte de um comando de bloqueio. O "%eth0"
     *    que acompanha endereços IPv6 da rede local fica de fora.
     */
    private static final Pattern LOGIN_COM_SENHA = Pattern.compile(
            "(?:(?<iso>\\d{4}-\\d\\d-\\d\\dT\\d\\d:\\d\\d:\\d\\d)\\S*|(?<semAno>\\w{3} [ \\d]\\d \\d\\d:\\d\\d:\\d\\d))"
            + " \\S+ sshd(?:-session)?\\[\\d+]: "
            + "(?:message repeated (?<vezes>\\d{1,4}) times: \\[ )?"
            + "(?:Failed|(?<entrou>Accepted)) (?:password|keyboard-interactive/pam) for "
            + "(?<inexistente>invalid user )?(?<usuario>.*) from (?<ip>[\\da-fA-F.:]+)(?:%\\S+)? port \\d+ ssh2]?",
            Pattern.DOTALL);

    private static final DateTimeFormatter SEM_ANO = DateTimeFormatter.ofPattern("MMM ppd HH:mm:ss", Locale.ENGLISH);

    private final LocalDate hoje;

    /** @param hoje referência para descobrir o ano quando o log não traz essa informação */
    public LeitorDeLog(LocalDate hoje) {
        this.hoje = hoje;
    }

    /**
     * Devolve as tentativas de login de uma linha. São nenhuma quando a linha trata de outro assunto, e várias quando
     * o servidor resumiu repetições em {@code message repeated 3 times}.
     */
    public Stream<TentativaDeLogin> ler(String linha) {
        Matcher login = LOGIN_COM_SENHA.matcher(linha);
        if (!login.matches()) {
            return Stream.empty();
        }
        try {
            TentativaDeLogin tentativa = new TentativaDeLogin(
                    momento(login),
                    login.group("ip"),
                    login.group("usuario").replaceAll("\\p{Cntrl}", "?"),
                    login.group("inexistente") == null,
                    login.group("entrou") != null);
            int vezes = login.group("vezes") == null ? 1 : Integer.parseInt(login.group("vezes"));
            return Collections.nCopies(vezes, tentativa).stream();
        } catch (DateTimeException dataImpossivel) {
            return Stream.empty(); // Linha corrompida não derruba a análise.
        }
    }

    private LocalDateTime momento(Matcher login) {
        if (login.group("iso") != null) {
            return LocalDateTime.parse(login.group("iso"));
        }
        TemporalAccessor data = SEM_ANO.parse(login.group("semAno"));
        MonthDay dia = MonthDay.from(data);

        // Sem o ano, vale a ocorrência mais recente do dia. A folga de um dia cobre servidores em outro fuso horário.
        LocalDate amanha = hoje.plusDays(1);
        int ano = amanha.getYear();
        while (!dia.isValidYear(ano) || dia.atYear(ano).isAfter(amanha)) {
            ano--;
        }
        return dia.atYear(ano).atTime(LocalTime.from(data));
    }
}
