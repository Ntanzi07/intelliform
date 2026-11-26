package br.com.intelliform.core.auth.application.service;

import br.com.intelliform.core.auth.application.port.out.CodificadorDeSenha;
import br.com.intelliform.core.auth.application.port.out.EmissorDeToken;
import br.com.intelliform.core.auth.application.port.out.UsuarioRepository;
import br.com.intelliform.core.auth.domain.CredenciaisInvalidasException;
import br.com.intelliform.core.auth.domain.Papel;
import br.com.intelliform.core.auth.domain.Sessao;
import br.com.intelliform.core.auth.domain.Usuario;
import br.com.intelliform.core.shared.domain.ConflitoException;
import br.com.intelliform.core.shared.domain.DadosInvalidosException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AutenticacaoServiceTest {

    @Mock
    private UsuarioRepository usuarios;
    @Mock
    private CodificadorDeSenha codificador;
    @Mock
    private EmissorDeToken emissor;

    @InjectMocks
    private AutenticacaoService service;

    @Test
    void registrarDeveGuardarSoOHashComPapelColaborador() {
        when(usuarios.existePorEmail("ana@empresa.com")).thenReturn(false);
        when(codificador.codificar("senha-forte")).thenReturn("HASH");
        when(usuarios.salvar(any())).thenAnswer(inv -> inv.getArgument(0));

        Usuario usuario = service.registrar("Ana", "Ana@Empresa.com", "senha-forte");

        assertThat(usuario.getSenhaHash()).isEqualTo("HASH");
        assertThat(usuario.getPapel()).isEqualTo(Papel.COLABORADOR);
    }

    @Test
    void registrarDeveRecusarSenhaCurta() {
        assertThatThrownBy(() -> service.registrar("Ana", "ana@empresa.com", "123"))
                .isInstanceOf(DadosInvalidosException.class);
        verify(usuarios, never()).salvar(any());
    }

    @Test
    void registrarDeveRecusarEmailJaCadastrado() {
        when(usuarios.existePorEmail("ana@empresa.com")).thenReturn(true);

        assertThatThrownBy(() -> service.registrar("Ana", "ana@empresa.com", "senha-forte"))
                .isInstanceOf(ConflitoException.class);
    }

    @Test
    void entrarComSenhaErradaDeveFalhar() {
        Usuario usuario = Usuario.novo("Ana", "ana@empresa.com", "HASH", Papel.COLABORADOR);
        when(usuarios.buscarPorEmail("ana@empresa.com")).thenReturn(Optional.of(usuario));
        when(codificador.confere("errada", "HASH")).thenReturn(false);

        assertThatThrownBy(() -> service.entrar("ana@empresa.com", "errada"))
                .isInstanceOf(CredenciaisInvalidasException.class);
    }

    @Test
    void entrarComEmailInexistenteDeveDarOMesmoErro() {
        when(usuarios.buscarPorEmail("ninguem@empresa.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.entrar("ninguem@empresa.com", "qualquer"))
                .isInstanceOf(CredenciaisInvalidasException.class)
                .hasMessage("E-mail ou senha inválidos");
    }

    @Test
    void entrarComCredenciaisCorretasDeveEmitirToken() {
        Usuario usuario = Usuario.novo("Ana", "ana@empresa.com", "HASH", Papel.COLABORADOR);
        Sessao sessao = new Sessao("jwt", Instant.now(), usuario);
        when(usuarios.buscarPorEmail("ana@empresa.com")).thenReturn(Optional.of(usuario));
        when(codificador.confere("senha-forte", "HASH")).thenReturn(true);
        when(emissor.emitir(usuario)).thenReturn(sessao);

        assertThat(service.entrar(" ANA@empresa.com ", "senha-forte").token()).isEqualTo("jwt");
    }
}
