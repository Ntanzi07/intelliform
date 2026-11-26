package br.com.intelliform.core.auth.adapter.in;

import br.com.intelliform.core.auth.application.port.out.UsuarioRepository;
import br.com.intelliform.core.auth.application.service.AutenticacaoService;
import br.com.intelliform.core.auth.domain.Papel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Garante um administrador na primeira subida (credenciais em ADMIN_EMAIL / ADMIN_PASSWORD). */
@Component
class AdminInicial implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInicial.class);

    private final AutenticacaoService autenticacao;
    private final UsuarioRepository usuarios;
    private final String email;
    private final String senha;

    AdminInicial(AutenticacaoService autenticacao, UsuarioRepository usuarios,
                 @Value("${intelliform.admin.email}") String email,
                 @Value("${intelliform.admin.senha}") String senha) {
        this.autenticacao = autenticacao;
        this.usuarios = usuarios;
        this.email = email;
        this.senha = senha;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!usuarios.existePorEmail(email.toLowerCase())) {
            autenticacao.criar("Administrador", email, senha, Papel.ADMIN);
            log.info("Administrador inicial criado: {}", email);
        }
    }
}
