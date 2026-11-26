#!/bin/sh
# Baixa os modelos no Ollama na primeira subida. Nas próximas, o volume já tem os modelos.
set -e
echo "Baixando modelo de chat: ${OLLAMA_CHAT_MODEL}"
ollama pull "${OLLAMA_CHAT_MODEL}"
echo "Baixando modelo de embeddings: ${OLLAMA_EMBED_MODEL}"
ollama pull "${OLLAMA_EMBED_MODEL}"
echo "Baixando modelo dos agentes (tool calling): ${OLLAMA_AGENT_MODEL}"
ollama pull "${OLLAMA_AGENT_MODEL}"
echo "Modelos prontos."
