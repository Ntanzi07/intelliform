package br.com.intelliform.core.colaborador.adapter.in.web;

import br.com.intelliform.core.colaborador.application.port.in.ConsultarColaboradorUseCase;
import br.com.intelliform.core.colaborador.application.port.in.GerenciarColaboradorUseCase;
import br.com.intelliform.core.colaborador.domain.Colaborador;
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

/** Adapter de entrada REST. Acessado pelo gateway em /api/core/colaboradores. */
@RestController
@RequestMapping("/colaboradores")
public class ColaboradorController {

    private final GerenciarColaboradorUseCase gerenciar;
    private final ConsultarColaboradorUseCase consultar;

    public ColaboradorController(GerenciarColaboradorUseCase gerenciar, ConsultarColaboradorUseCase consultar) {
        this.gerenciar = gerenciar;
        this.consultar = consultar;
    }

    @PostMapping
    public ResponseEntity<ColaboradorResponse> cadastrar(@Valid @RequestBody ColaboradorRequest request) {
        Colaborador criado = gerenciar.cadastrar(request.paraDados());
        var location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(criado.getId()).toUri();
        return ResponseEntity.created(location).body(ColaboradorResponse.de(criado));
    }

    @GetMapping
    public PaginaResponse<ColaboradorResponse> listar(@RequestParam(defaultValue = "") String busca,
                                              @RequestParam(defaultValue = "0") int pagina,
                                              @RequestParam(defaultValue = "20") int tamanho) {
        return PaginaResponse.de(consultar.listar(busca, pagina, tamanho), ColaboradorResponse::de);
    }

    @GetMapping("/{id}")
    public ColaboradorResponse buscar(@PathVariable UUID id) {
        return ColaboradorResponse.de(consultar.buscarPorId(id));
    }

    @PutMapping("/{id}")
    public ColaboradorResponse atualizar(@PathVariable UUID id, @Valid @RequestBody ColaboradorRequest request) {
        return ColaboradorResponse.de(gerenciar.atualizar(id, request.paraDados()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable UUID id) {
        gerenciar.remover(id);
        return ResponseEntity.noContent().build();
    }
}
