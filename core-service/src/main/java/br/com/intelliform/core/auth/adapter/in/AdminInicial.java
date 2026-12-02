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

import java.util.List;

/**
 * Cria os usuários iniciais na primeira subida: um de cada papel, para demonstrar o controle de
 * acesso (RNF03). Credenciais configuráveis por variável de ambiente.
 */
@Component
class AdminInicial implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInicial.class);

    private final AutenticacaoService autenticacao;
    private final UsuarioRepository usuarios;
    private final List<Inicial> iniciais;

    AdminInicial(AutenticacaoService autenticacao, UsuarioRepository usuarios,
                 @Value("${intelliform.admin.email}") String adminEmail,
                 @Value("${intelliform.admin.senha}") String adminSenha,
                 @Value("${intelliform.demo.gestor-email}") String gestorEmail,
                 @Value("${intelliform.demo.gestor-senha}") String gestorSenha,
                 @Value("${intelliform.demo.colaborador-email}") String colaboradorEmail,
                 @Value("${intelliform.demo.colaborador-senha}") String colaboradorSenha) {
        this.autenticacao = autenticacao;
        this.usuarios = usuarios;
        this.iniciais = List.of(
                new Inicial("Administrador", adminEmail, adminSenha, Papel.ADMIN),
                new Inicial("Gestora de RH", gestorEmail, gestorSenha, Papel.GESTOR),
                new Inicial("Colaborador Demo", colaboradorEmail, colaboradorSenha, Papel.COLABORADOR));
    }

    @Override
    public void run(ApplicationArguments args) {
        for (Inicial u : iniciais) {
            if (!usuarios.existePorEmail(u.email().toLowerCase())) {
                autenticacao.criar(u.nome(), u.email(), u.senha(), u.papel());
                log.info("Usuário inicial criado: {} ({})", u.email(), u.papel());
            }
        }
    }

    private record Inicial(String nome, String email, String senha, Papel papel) {
    }
}
