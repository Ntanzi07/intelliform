package br.com.intelliform.core.treinamento.adapter.in.web;

import br.com.intelliform.core.treinamento.application.port.in.AcompanharTreinamentoUseCase;
import br.com.intelliform.core.treinamento.application.port.in.SolicitarTreinamentoUseCase;
import br.com.intelliform.core.treinamento.domain.EventoTreinamento;
import br.com.intelliform.core.treinamento.domain.SolicitacaoTreinamento;
import br.com.intelliform.core.treinamento.domain.StatusTreinamento;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** RF05 via gateway: /api/core/treinamentos */
@RestController
@RequestMapping("/treinamentos")
public class TreinamentoController {

    private final SolicitarTreinamentoUseCase solicitar;
    private final AcompanharTreinamentoUseCase acompanhar;

    public TreinamentoController(SolicitarTreinamentoUseCase solicitar, AcompanharTreinamentoUseCase acompanhar) {
        this.solicitar = solicitar;
        this.acompanhar = acompanhar;
    }

    /** 202 Accepted: o pedido foi aceito agora, mas é processado depois, de forma assíncrona. */
    @PostMapping
    public ResponseEntity<TreinamentoResponse> solicitar(@Valid @RequestBody SolicitacaoRequest request) {
        SolicitacaoTreinamento criada = solicitar.solicitar(request.descricao(), request.quantidadeAmostras(),
                request.solicitadoPor());
        var location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(criada.getId()).toUri();
        return ResponseEntity.accepted().location(location).body(TreinamentoResponse.de(criada, false));
    }

    @GetMapping
    public List<TreinamentoResponse> listar() {
        return acompanhar.listarRecentes().stream().map(s -> TreinamentoResponse.de(s, false)).toList();
    }

    @GetMapping("/{id}")
    public TreinamentoResponse buscar(@PathVariable UUID id) {
        return TreinamentoResponse.de(acompanhar.buscar(id), true);
    }

    public record SolicitacaoRequest(
            @NotBlank String descricao,
            @NotNull @Min(500) @Max(50000) Integer quantidadeAmostras,
            @NotBlank String solicitadoPor) {
    }

    public record EventoResponse(StatusTreinamento status, int progresso, String mensagem, Instant ocorridoEm) {
        static EventoResponse de(EventoTreinamento e) {
            return new EventoResponse(e.status(), e.progresso(), e.mensagem(), e.ocorridoEm());
        }
    }

    public record TreinamentoResponse(UUID id, String descricao, int quantidadeAmostras, String solicitadoPor,
                                      StatusTreinamento status, int progresso, String mensagem,
                                      String modeloVersao, Double acuracia, Double f1Macro, boolean naFila,
                                      Instant criadaEm, Instant atualizadaEm, List<EventoResponse> eventos) {
        static TreinamentoResponse de(SolicitacaoTreinamento s, boolean comEventos) {
            var m = s.getMetricas();
            return new TreinamentoResponse(s.getId(), s.getDescricao(), s.getQuantidadeAmostras(),
                    s.getSolicitadoPor(), s.getStatus(), s.getProgresso(), s.getMensagem(),
                    m == null ? null : m.modeloVersao(), m == null ? null : m.acuracia(),
                    m == null ? null : m.f1Macro(), s.enviadaParaFila(), s.getCriadaEm(), s.getAtualizadaEm(),
                    comEventos ? s.getEventos().stream().map(EventoResponse::de).toList() : null);
        }
    }
}
