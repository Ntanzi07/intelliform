package br.com.intelliform.core.colaborador.adapter.in.web;

import br.com.intelliform.core.colaborador.application.port.in.DadosColaborador;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ColaboradorRequest(
        @NotBlank String nome,
        @NotBlank @Email String email,
        @NotBlank String cargo,
        @NotBlank String departamento,
        @NotNull @Min(0) Integer anosExperiencia) {

    DadosColaborador paraDados() {
        return new DadosColaborador(nome, email, cargo, departamento, anosExperiencia);
    }
}
