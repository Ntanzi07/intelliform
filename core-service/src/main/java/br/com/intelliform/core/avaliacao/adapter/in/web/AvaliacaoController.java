package br.com.intelliform.core.avaliacao.adapter.in.web;

import br.com.intelliform.core.avaliacao.application.port.in.AvaliarCompetenciaUseCase;
import br.com.intelliform.core.avaliacao.application.port.in.AvaliarCompetenciaUseCase.DadosAvaliacao;
import br.com.intelliform.core.avaliacao.domain.Avaliacao;
import br.com.intelliform.core.curso.domain.Nivel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** RF02 via gateway: /api/core/colaboradores/{id}/avaliacoes */
@RestController
@RequestMapping("/colaboradores/{colaboradorId}/avaliacoes")
public class AvaliacaoController {

    private final AvaliarCompetenciaUseCase avaliar;

    public AvaliacaoController(AvaliarCompetenciaUseCase avaliar) {
        this.avaliar = avaliar;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AvaliacaoResponse avaliar(@PathVariable UUID colaboradorId, @Valid @RequestBody AvaliacaoRequest request) {
        var dados = new DadosAvaliacao(request.area(), request.notaTeorica(), request.notaPratica(),
                request.cursosConcluidos(), request.autoavaliacao());
        return AvaliacaoResponse.de(avaliar.avaliar(colaboradorId, dados));
    }

    @GetMapping
    public List<AvaliacaoResponse> historico(@PathVariable UUID colaboradorId) {
        return avaliar.historico(colaboradorId).stream().map(AvaliacaoResponse::de).toList();
    }

    public record AvaliacaoRequest(
            @NotBlank String area,
            @NotNull @DecimalMin("0") @DecimalMax("100") Double notaTeorica,
            @NotNull @DecimalMin("0") @DecimalMax("100") Double notaPratica,
            @NotNull @Min(0) Integer cursosConcluidos,
            @NotNull @Min(1) @Max(5) Integer autoavaliacao) {
    }

    public record AvaliacaoResponse(UUID id, UUID colaboradorId, String area, int anosExperiencia, double notaTeorica,
                                    double notaPratica, int cursosConcluidos, int autoavaliacao, Nivel nivel,
                                    double confianca, String modeloVersao, Instant criadaEm) {
        static AvaliacaoResponse de(Avaliacao a) {
            var r = a.respostas();
            return new AvaliacaoResponse(a.id(), a.colaboradorId(), r.area(), r.anosExperiencia(), r.notaTeorica(),
                    r.notaPratica(), r.cursosConcluidos(), r.autoavaliacao(), a.nivel(), a.confianca(),
                    a.modeloVersao(), a.criadaEm());
        }
    }
}
