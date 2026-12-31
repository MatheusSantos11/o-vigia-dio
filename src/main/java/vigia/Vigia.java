package vigia;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toList;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import vigia.alerta.Alerta;
import vigia.alerta.CentralDeAlertas;
import vigia.alerta.OuvinteDeAlertas;
import vigia.log.Historico;
import vigia.log.LeitorDeLog;
import vigia.log.TentativaDeLogin;
import vigia.regra.EntradaAposFalhas;
import vigia.regra.ForcaBruta;
import vigia.regra.IpConfiavel;
import vigia.regra.Limites;
import vigia.regra.PasswordSpraying;
import vigia.regra.Regra;
import vigia.regra.Sondagem;

/**
 * Padrão <b>Facade</b>: a porta de entrada do sistema. Quem usa chama {@link #analisar} e não precisa saber que, por
 * trás, existem um leitor de log, uma cadeia de regras e uma central de alertas.
 */
public final class Vigia {

    private final LeitorDeLog leitor = new LeitorDeLog(LocalDate.now());
    private final CentralDeAlertas central = new CentralDeAlertas();
    private final Regra regras;

    public Vigia(Limites limites, Set<String> ipsConfiaveis) {
        // Do caso mais grave para o mais leve: cada IP gera um alerta só, o mais importante.
        this.regras = Regra.encadear(
                new IpConfiavel(ipsConfiaveis),
                new EntradaAposFalhas(limites),
                new ForcaBruta(limites),
                new PasswordSpraying(limites),
                new Sondagem());
    }

    /** Inscreve mais um interessado nos alertas. */
    public Vigia avisar(OuvinteDeAlertas ouvinte) {
        central.inscrever(ouvinte);
        return this;
    }

    /** Lê o log, avalia cada IP e publica os alertas, na ordem em que os IPs aparecem. */
    public Resumo analisar(Stream<String> linhas) {
        Map<String, List<TentativaDeLogin>> tentativasPorIp = linhas
                .flatMap(leitor::ler)
                .collect(groupingBy(TentativaDeLogin::ip, LinkedHashMap::new, toList()));

        int tentativas = 0;
        int alertas = 0;
        for (var doIp : tentativasPorIp.entrySet()) {
            tentativas += doIp.getValue().size();
            Optional<Alerta> alerta = regras.avaliar(new Historico(doIp.getKey(), doIp.getValue()));
            if (alerta.isPresent()) {
                central.publicar(alerta.get());
                alertas++;
            }
        }
        return new Resumo(tentativas, tentativasPorIp.size(), alertas);
    }
}
