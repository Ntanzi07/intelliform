package br.com.intelliform.agent.adapter.in.web;

import br.com.intelliform.agent.domain.AcessoNegadoException;
import br.com.intelliform.agent.domain.IaIndisponivelException;
import br.com.intelliform.agent.domain.NaoEncontradoException;
import br.com.intelliform.agent.domain.RegraDeNegocioException;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

@Configuration
class WebConfig implements WebMvcConfigurer {

    private final UsuarioDoGateway usuarioDoGateway;

    WebConfig(UsuarioDoGateway usuarioDoGateway) {
        this.usuarioDoGateway = usuarioDoGateway;
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(usuarioDoGateway);
    }

    @RestControllerAdvice
    static class ErrosHttp {

        @ExceptionHandler(UsuarioDoGateway.NaoAutenticadoException.class)
        ProblemDetail naoAutenticado(RuntimeException e) {
            return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, e.getMessage());
        }

        @ExceptionHandler(AcessoNegadoException.class)
        ProblemDetail acessoNegado(RuntimeException e) {
            return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, e.getMessage());
        }

        @ExceptionHandler(NaoEncontradoException.class)
        ProblemDetail naoEncontrado(RuntimeException e) {
            return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
        }

        @ExceptionHandler(RegraDeNegocioException.class)
        ProblemDetail regra(RuntimeException e) {
            return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
        }

        @ExceptionHandler(IaIndisponivelException.class)
        ProblemDetail iaIndisponivel(RuntimeException e) {
            return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage());
        }
    }
}
