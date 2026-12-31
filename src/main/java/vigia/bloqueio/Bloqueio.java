package vigia.bloqueio;

/**
 * Padrão <b>Strategy</b>: formas intercambiáveis de bloquear um IP. Quem usa só pede o comando; a sintaxe de cada
 * ferramenta fica na implementação escolhida.
 */
public interface Bloqueio {

    String comandoPara(String ip);
}
