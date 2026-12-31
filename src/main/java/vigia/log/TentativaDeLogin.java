package vigia.log;

import java.time.LocalDateTime;

/** Uma tentativa de entrar no servidor por SSH usando senha, certa ou errada. */
public record TentativaDeLogin(
        LocalDateTime momento, String ip, String usuario, boolean usuarioExiste, boolean entrou) {
}
