package br.com.intelliform.agent.adapter.in.web;

import br.com.intelliform.agent.application.port.out.ModeloDeLinguagem.Mensagem;
import br.com.intelliform.agent.application.service.AgenteService;
import br.com.intelliform.agent.application.service.ConsultasService;
import br.com.intelliform.agent.application.service.ContextoDaConversa.FerramentaUsada;
import br.com.intelliform.agent.application.service.PropostaService;
import br.com.intelliform.agent.domain.Acompanhamento;
import br.com.intelliform.agent.domain.PropostaDeAcao;
import br.com.intelliform.agent.domain.RegistroDeAuditoria;
import br.com.intelliform.agent.domain.UsuarioAutenticado;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** RF04 via gateway: /api/agents/... (as regras de papel por rota ficam no gateway). */
@RestController
public class AgenteController {

    private final AgenteService agente;
    private final PropostaService propostas;
    private final ConsultasService consultas;

    public AgenteController(AgenteService agente, PropostaService propostas, ConsultasService consultas) {
        this.agente = agente;
        this.propostas = propostas;
        this.consultas = consultas;
    }

    @PostMapping("/agente/conversar")
    public ConversaResponse conversar(@Valid @RequestBody ConversaRequest request, UsuarioAutenticado usuario) {
        List<Mensagem> historico = request.historico() == null ? List.of()
                : request.historico().stream().map(m -> new Mensagem("usuario".equals(m.autor()), m.texto())).toList();
        var r = agente.conversar(usuario, historico, request.mensagem());
        return new ConversaResponse(r.texto(), r.ferramentasUsadas(),
                r.propostas().stream().map(PropostaResponse::de).toList(), r.ferramentasDisponiveis());
    }

    @GetMapping("/propostas")
    public List<PropostaResponse> listarPropostas(@RequestParam(required = false) PropostaDeAcao.Status status,
                                                  UsuarioAutenticado usuario) {
        return propostas.listar(usuario, status).stream().map(PropostaResponse::de).toList();
    }

    @PostMapping("/propostas/{id}/aprovar")
    public PropostaResponse aprovar(@PathVariable UUID id, UsuarioAutenticado usuario) {
        return PropostaResponse.de(propostas.aprovar(id, usuario));
    }

    @PostMapping("/propostas/{id}/rejeitar")
    public PropostaResponse rejeitar(@PathVariable UUID id, UsuarioAutenticado usuario) {
        return PropostaResponse.de(propostas.rejeitar(id, usuario));
    }

    @GetMapping("/acompanhamentos")
    public List<Acompanhamento> acompanhamentos(UsuarioAutenticado usuario) {
        return consultas.acompanhamentos();
    }

    @GetMapping("/auditoria")
    public List<RegistroDeAuditoria> auditoria(UsuarioAutenticado usuario) {
        return consultas.auditoria();
    }

    public record MensagemRequest(String autor, String texto) {
    }

    public record ConversaRequest(@NotBlank @Size(max = 1000) String mensagem,
                                  @Size(max = 20) List<MensagemRequest> historico) {
    }

    public record ConversaResponse(String resposta, List<FerramentaUsada> ferramentasUsadas,
                                   List<PropostaResponse> propostas, Set<String> ferramentasDisponiveis) {
    }

    public record PropostaResponse(UUID id, PropostaDeAcao.Tipo tipo, String resumo, Map<String, String> parametros,
                                   PropostaDeAcao.Status status, String solicitanteNome, Instant criadaEm,
                                   String decididaPor, Instant decididaEm, String resultado) {
        static PropostaResponse de(PropostaDeAcao p) {
            return new PropostaResponse(p.getId(), p.getTipo(), p.getResumo(), p.getParametros(), p.getStatus(),
                    p.getSolicitanteNome(), p.getCriadaEm(), p.getDecididaPor(), p.getDecididaEm(), p.getResultado());
        }
    }
}
