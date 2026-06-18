#!/usr/bin/env bash
set -euo pipefail

OLLAMA_HOST="${OLLAMA_HOST:-http://ollama:11434}"
EMBEDDING_MODEL="${OLLAMA_EMBEDDING_MODEL:-nomic-embed-text}"
CHAT_MODEL="${OLLAMA_CHAT_MODEL:-llama3.2:1b}"

until ollama list >/dev/null 2>&1; do
  echo "Waiting for Ollama at ${OLLAMA_HOST}..."
  sleep 2
done

ollama pull "$EMBEDDING_MODEL"
ollama pull "$CHAT_MODEL"

echo "Ollama models ready: ${EMBEDDING_MODEL}, ${CHAT_MODEL}"
