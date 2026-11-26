package br.com.intelliform.agent.adapter.in.web;

import br.com.intelliform.agent.domain.AcessoNegadoException;
import br.com.intelliform.agent.domain.UsuarioAutenticado;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/**
 * Lê o usuário dos cabeçalhos X-Usuario-* que o gateway preenche depois de validar o JWT.
 * O gateway remove esses cabeçalhos de qualquer requisição externa, então eles são confiáveis
 * (o agent-service não é exposto fora da rede do Docker).
 */
@Component
class UsuarioDoGateway implements HandlerMethodArgumentResolver {

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.getParameterType().equals(UsuarioAutenticado.class);
    }

    @Override
    public UsuarioAutenticado resolveArgument(MethodParameter parameter, ModelAndViewContainer mav,
                                              NativeWebRequest request, WebDataBinderFactory binderFactory) {
        String id = request.getHeader("X-Usuario-Id");
        String papel = request.getHeader("X-Usuario-Papel");
        if (id == null || papel == null) {
            throw new NaoAutenticadoException();
        }
        String nome = request.getHeader("X-Usuario-Nome");
        try {
            return new UsuarioAutenticado(id,
                    nome == null || nome.isBlank() ? "Usuário" : URLDecoder.decode(nome, StandardCharsets.UTF_8),
                    request.getHeader("X-Usuario-Email"), UsuarioAutenticado.Papel.valueOf(papel));
        } catch (IllegalArgumentException e) {
            throw new AcessoNegadoException("Papel desconhecido: " + papel);
        }
    }

    static class NaoAutenticadoException extends RuntimeException {
        NaoAutenticadoException() {
            super("Requisição sem usuário autenticado. Acesse pelo gateway.");
        }
    }
}
