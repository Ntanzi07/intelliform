package br.com.intelliform.agent.adapter.in.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class InfoController {

    private final String chatModel;

    public InfoController(@Value("${spring.ai.ollama.chat.options.model}") String chatModel) {
        this.chatModel = chatModel;
    }

    @GetMapping("/info")
    public Map<String, String> info() {
        return Map.of("service", "agent-service", "status", "UP", "model", chatModel);
    }
}
