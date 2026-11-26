package br.com.intelliform.core.auth.application.service;

import br.com.intelliform.core.auth.application.port.in.AutenticacaoUseCase;
import br.com.intelliform.core.auth.application.port.out.CodificadorDeSenha;
import br.com.intelliform.core.auth.application.port.out.EmissorDeToken;
import br.com.intelliform.core.auth.application.port.out.UsuarioRepository;
import br.com.intelliform.core.auth.domain.CredenciaisInvalidasException;
import br.com.intelliform.core.auth.domain.Papel;
import br.com.intelliform.core.auth.domain.Sessao;
import br.com.intelliform.core.auth.domain.Usuario;
import br.com.intelliform.core.shared.domain.ConflitoException;
import br.com.intelliform.core.shared.domain.DadosInvalidosException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AutenticacaoService implements AutenticacaoUseCase {

    static final int TAMANHO_MINIMO_SENHA = 8;

    private final UsuarioRepository usuarios;
    private final CodificadorDeSenha codificador;
    private final EmissorDeToken emissor;

    public AutenticacaoService(UsuarioRepository usuarios, CodificadorDeSenha codificador, EmissorDeToken emissor) {
        this.usuarios = usuarios;
        this.codificador = codificador;
        this.emissor = emissor;
    }

    @Override
    public Usuario registrar(String nome, String email, String senha) {
        return criar(nome, email, senha, Papel.COLABORADOR);
    }

    /** Usado na inicialização para garantir um administrador. */
    public Usuario criar(String nome, String email, String senha, Papel papel) {
        if (senha == null || senha.length() < TAMANHO_MINIMO_SENHA) {
            throw new DadosInvalidosException("A senha deve ter no mínimo " + TAMANHO_MINIMO_SENHA + " caracteres");
        }
        String emailNormalizado = email == null ? null : email.trim().toLowerCase();
        if (emailNormalizado != null && usuarios.existePorEmail(emailNormalizado)) {
            throw new ConflitoException("Já existe conta com o e-mail " + emailNormalizado);
        }
        Usuario usuario = Usuario.novo(nome, emailNormalizado, codificador.codificar(senha), papel);
        return usuarios.salvar(usuario);
    }

    @Override
    @Transactional(readOnly = true)
    public Sessao entrar(String email, String senha) {
        if (email == null || senha == null) {
            throw new CredenciaisInvalidasException();
        }
        Usuario usuario = usuarios.buscarPorEmail(email.trim().toLowerCase())
                .filter(u -> codificador.confere(senha, u.getSenhaHash()))
                .orElseThrow(CredenciaisInvalidasException::new);
        return emissor.emitir(usuario);
    }
}
