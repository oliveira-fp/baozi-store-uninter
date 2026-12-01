#!/usr/bin/env bash
# Sobe a API da Baozi Store em http://localhost:8080
#
# Argumentos extras sao repassados ao Maven (ex.: ./scripts/run.sh -Dserver.port=9090).
set -euo pipefail
cd "$(dirname "$0")/.."

if [ -z "${JAVA_HOME:-}" ]; then
  for jdk in /opt/homebrew/opt/openjdk@21 /usr/local/opt/openjdk@21; do
    if [ -x "$jdk/bin/java" ]; then export JAVA_HOME=$jdk; break; fi
  done
fi

if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ]; then
  :
elif ! java -version >/dev/null 2>&1; then
  echo "ERRO: Java nao encontrado. Instale um JDK 21 (ex.: brew install openjdk@21) e tente novamente." >&2
  exit 1
fi

if [ -z "${DB_URL:-}" ] && ! (exec 3<>/dev/tcp/127.0.0.1/3306) 2>/dev/null; then
  echo "AVISO: nenhum MySQL respondendo em localhost:3306. A API vai falhar ao conectar." >&2
  echo "       Inicie o MySQL (ex.: brew services start mysql) ou defina DB_URL/DB_USER/DB_PASSWORD." >&2
fi

exec ./mvnw spring-boot:run "$@"
