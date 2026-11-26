package br.com.intelliform.core.recomendacao.adapter.in.web;

import br.com.intelliform.core.curso.domain.Nivel;
import br.com.intelliform.core.recomendacao.application.port.in.RecomendarCursosUseCase;
import br.com.intelliform.core.recomendacao.domain.CursoRecomendado;
import br.com.intelliform.core.recomendacao.domain.Recomendacao;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** RF03 via gateway: /api/core/colaboradores/{id}/recomendacoes e /api/core/recomendacoes/ia */
@RestController
public class RecomendacaoController {

    private final RecomendarCursosUseCase recomendar;

    public RecomendacaoController(RecomendarCursosUseCase recomendar) {
        this.recomendar = recomendar;
    }

    @GetMapping("/colaboradores/{colaboradorId}/recomendacoes")
    public RecomendacaoResponse recomendar(@PathVariable UUID colaboradorId) {
        return RecomendacaoResponse.de(recomendar.recomendar(colaboradorId));
    }

    @GetMapping("/recomendacoes/ia")
    public Map<String, Object> estadoDaIa() {
        return recomendar.estadoDaIa();
    }

    public record FonteResponse(String documento, String secao) {
    }

    public record ItemResponse(UUID cursoId, String titulo, String area, Nivel nivel, int cargaHoras,
                               String justificativa, List<FonteResponse> fontes) {
        static ItemResponse de(CursoRecomendado r) {
            var c = r.curso();
            return new ItemResponse(c.getId(), c.getTitulo(), c.getArea(), c.getNivel(), c.getCargaHoras(),
                    r.justificativa(), r.fontes().stream().map(f -> new FonteResponse(f.documento(), f.secao())).toList());
        }
    }

    public record RecomendacaoResponse(Nivel nivelConsiderado, String areaConsiderada, Recomendacao.Origem origem,
                                       String aviso, List<ItemResponse> itens) {
        static RecomendacaoResponse de(Recomendacao r) {
            return new RecomendacaoResponse(r.nivelConsiderado(), r.areaConsiderada(), r.origem(), r.aviso(),
                    r.itens().stream().map(ItemResponse::de).toList());
        }
    }
}
