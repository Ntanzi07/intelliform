package br.com.intelliform.core.curso.adapter.in.web;

import br.com.intelliform.core.curso.application.port.in.ConsultarCursoUseCase;
import br.com.intelliform.core.curso.application.port.in.FiltroCurso;
import br.com.intelliform.core.curso.application.port.in.GerenciarCursoUseCase;
import br.com.intelliform.core.curso.domain.Curso;
import br.com.intelliform.core.curso.domain.Nivel;
import br.com.intelliform.core.shared.adapter.in.web.PaginaResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.UUID;

/** Adapter de entrada REST. Acessado pelo gateway em /api/core/cursos. */
@RestController
@RequestMapping("/cursos")
public class CursoController {

    private final GerenciarCursoUseCase gerenciar;
    private final ConsultarCursoUseCase consultar;

    public CursoController(GerenciarCursoUseCase gerenciar, ConsultarCursoUseCase consultar) {
        this.gerenciar = gerenciar;
        this.consultar = consultar;
    }

    @PostMapping
    public ResponseEntity<CursoResponse> cadastrar(@Valid @RequestBody CursoRequest request) {
        Curso criado = gerenciar.cadastrar(request.paraDados());
        var location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(criado.getId()).toUri();
        return ResponseEntity.created(location).body(CursoResponse.de(criado));
    }

    @GetMapping
    public PaginaResponse<CursoResponse> listar(@RequestParam(required = false) String busca,
                                                @RequestParam(required = false) String area,
                                                @RequestParam(required = false) Nivel nivel,
                                                @RequestParam(defaultValue = "0") int pagina,
                                                @RequestParam(defaultValue = "20") int tamanho) {
        var filtro = new FiltroCurso(busca, area, nivel);
        return PaginaResponse.de(consultar.listar(filtro, pagina, tamanho), CursoResponse::de);
    }

    @GetMapping("/{id}")
    public CursoResponse buscar(@PathVariable UUID id) {
        return CursoResponse.de(consultar.buscarPorId(id));
    }

    @PutMapping("/{id}")
    public CursoResponse atualizar(@PathVariable UUID id, @Valid @RequestBody CursoRequest request) {
        return CursoResponse.de(gerenciar.atualizar(id, request.paraDados()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable UUID id) {
        gerenciar.remover(id);
        return ResponseEntity.noContent().build();
    }
}
