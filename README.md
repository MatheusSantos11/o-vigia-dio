# Vigia

O Vigia lê o log de SSH de um servidor Linux e mostra quem está tentando entrar à força. Ele reconhece força bruta, password spraying, sondagem de contas e o pior caso: um IP que errou várias senhas e depois conseguiu entrar. Para os alertas graves, já escreve o comando que bloqueia o IP.

É Java puro, sem nenhuma biblioteca, e usa cinco padrões de projeto. Foi feito para o desafio do lab *Explorando Padrões de Projetos na Prática com Java*, da [DIO](https://www.dio.me/).

O tema continua o meu [laboratório de força bruta com Medusa](https://github.com/MatheusSantos11/desafio-medusa-bruteforce): lá está o ataque, aqui está a detecção.

```console
$ java -jar target/vigia.jar exemplos/auth.log
[BAIXA]    VIGIA-0001  30/12 23:31:12  198.51.100.9  Sondagem de conta (T1110)
           Tentou a conta 'pi', que não existe.

[ALTA]     VIGIA-0002  31/12 02:14:26  203.0.113.45  Força bruta (T1110.001)
           38 senhas erradas para 'root'.

[ALTA]     VIGIA-0003  31/12 03:03:24  2001:db8:bad::17  Password spraying (T1110.003)
           Testou 9 contas: admin, test, oracle, git, ubuntu e mais 4.

[CRÍTICA]  VIGIA-0004  31/12 04:19:43  198.51.100.77  Entrada após várias falhas (T1078)
           Entrou como 'backup' depois de 12 senhas erradas. Encerre a sessão e troque a senha.

Tentativas de login com senha: 63. IPs: 5. Alertas: 4.

Para bloquear os IPs dos alertas graves, confira a lista e rode no servidor:
  sudo ufw prepend deny from 203.0.113.45
  sudo ufw prepend deny from 2001:db8:bad::17
  sudo ufw prepend deny from 198.51.100.77
```

O log de exemplo é fictício e usa IPs reservados para documentação. Os códigos entre parênteses são das técnicas no catálogo [MITRE ATT&CK](https://attack.mitre.org/).

## Como rodar

Você precisa do Java 17 ou mais novo e do Maven.

```bash
mvn package
java -jar target/vigia.jar exemplos/auth.log
```

O `mvn package` também roda os testes. Em uma IDE, importe a pasta como projeto Maven e execute `vigia.Main` com o argumento `exemplos/auth.log`.

Para analisar um servidor de verdade, leve o `vigia.jar` até ele ou traga o log para a sua máquina:

```bash
# Se existe o arquivo /var/log/auth.log
sudo java -jar vigia.jar /var/log/auth.log

# Se o sistema só tem o journal
sudo journalctl -u ssh -o short-iso | java -jar vigia.jar -
```

| Opção | O que faz | Padrão |
|---|---|---|
| `--confiar IP` | Nunca alerta sobre este IP. Pode repetir. | nenhum |
| `--bloqueio NOME` | Comando sugerido: `ufw`, `iptables` ou `fail2ban` | `ufw` |
| `--json ARQUIVO` | Grava também os alertas em JSON, um por linha | não grava |
| `--falhas N` | Senhas erradas que indicam força bruta | 5 |
| `--usuarios N` | Contas testadas que indicam password spraying | 4 |
| `--janela MINUTOS` | Intervalo em que isso precisa acontecer | 10 |

## Os padrões de projeto

```mermaid
flowchart TB
    log["auth.log"] --> facade

    subgraph facade["Vigia (Facade)"]
        leitor["LeitorDeLog"] --> historico["Historico<br/>de cada IP"]
        historico --> cadeia
        subgraph cadeia["Regra (Chain of Responsibility)"]
            direction LR
            r1["IpConfiavel"] --> r2["EntradaAposFalhas"] --> r3["ForcaBruta"] --> r4["PasswordSpraying"] --> r5["Sondagem"]
        end
        cadeia --> alerta["Alerta com número do<br/><b>Protocolo (Singleton)</b>"]
        alerta --> central["<b>CentralDeAlertas</b><br/><b>(Observer)</b>"]
    end

    central --> painel["PainelNoTerminal"]
    central --> json["ArquivoJson"]
    central --> plano["PlanoDeBloqueio"]
    plano --> bloqueio["<b>Bloqueio (Strategy)</b><br/>ufw, iptables<br/>ou fail2ban"]
```

Singleton, Strategy e Facade são os padrões da aula. Chain of Responsibility e Observer são o que acrescentei.

| Padrão | Onde está | Que problema resolve aqui |
|---|---|---|
| Chain of Responsibility | [`Regra`](src/main/java/vigia/regra/Regra.java) e as cinco regras do pacote | Cada regra resolve o caso ou passa adiante, e a ordem define a prioridade. Se o IP já entrou, o alerta é esse, e não o de força bruta. Uma regra nova entra na cadeia sem mexer nas outras. |
| Observer | [`CentralDeAlertas`](src/main/java/vigia/alerta/CentralDeAlertas.java) e [`OuvinteDeAlertas`](src/main/java/vigia/alerta/OuvinteDeAlertas.java) | O terminal, o arquivo JSON e o plano de bloqueio recebem o mesmo alerta. Quem analisa o log não sabe que eles existem. |
| Strategy | [`Bloqueio`](src/main/java/vigia/bloqueio/Bloqueio.java) e as três formas de bloquear | ufw, iptables e fail2ban fazem a mesma coisa com comandos diferentes. A escolha é feita na hora de rodar, com `--bloqueio`. |
| Facade | [`Vigia`](src/main/java/vigia/Vigia.java) | Uma única chamada, `analisar`, esconde a leitura do log, a separação por IP, a cadeia de regras e a central. |
| Singleton | [`Protocolo`](src/main/java/vigia/alerta/Protocolo.java) | Dois numeradores dariam o mesmo protocolo a alertas diferentes. A aula mostra as formas *eager*, *lazy* e *lazy holder*; aqui a instância única vem de um `enum`. |

## Cuidados de segurança

- **Quem ataca escolhe o nome de usuário, e ele vai parar no log.** Alguém pode tentar entrar como `x from 8.8.8.8 port 22 ssh2` para jogar a culpa em outro IP. O leitor só aceita o IP que o próprio sshd escreve no fim da linha.
- **O IP vira parte de um comando.** Por isso o leitor só deixa passar caracteres de IP, nada que o shell possa interpretar.
- **O Vigia sugere, a pessoa decide.** Nenhum bloqueio é aplicado sozinho, e `--confiar` evita que ele sugira bloquear a sua própria máquina.

## Limites

- Só enxerga login por SSH com senha. Chave pública e outros serviços, como FTP e SMB, ficam de fora.
- Analisa cada IP em separado, então um ataque dividido entre muitos IPs passa despercebido.
- Quem erra a própria senha cinco vezes e depois acerta também gera alerta crítico.
- Bloquear o IP não garante que uma sessão já aberta caia. Por isso o alerta crítico pede para encerrá-la.

## Testes

Os testes cobrem cada regra, os dois formatos de data do log, os cuidados de segurança e a linha de comando. Um deles usa um [log gravado por um OpenSSH 9.6](src/test/resources/openssh-9.6.log) durante ataques simulados em laboratório. O GitHub Actions roda tudo a cada push.
