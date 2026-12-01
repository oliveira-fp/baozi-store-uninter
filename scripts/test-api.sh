#!/usr/bin/env bash
# Teste de fumaca da API com curl: executa o fluxo do estudo de caso da Baozi Store
# (criar cliente, produto e pedido; listar; consultar por id; apagar) e confere os status HTTP.
#
# Uso:   ./scripts/test-api.sh "<NomeRU>"          ex.: ./scripts/test-api.sh "Luciane123456"
# A API precisa estar no ar (./scripts/run.sh). O nome do cliente deve ser o seu nome seguido do RU.
#
# Variaveis opcionais:
#   BASE_URL      (padrao http://localhost:8080)
#   PRODUTO_NOME  (padrao "Baozi de Carne")
#   PRODUTO_PRECO (padrao 8.50)
#   QUANTIDADE    (padrao 3)
#   MANTER_DADOS  se definido (ex.: MANTER_DADOS=1), nao apaga nada ao final
set -euo pipefail

if [ $# -lt 1 ] || [ -z "$1" ]; then
  echo "Uso: $0 \"<NomeRU>\"   (ex.: $0 \"Luciane123456\")" >&2
  exit 2
fi
CLIENTE_NOME=$1
case "$CLIENTE_NOME" in
  *\"* | *\\*) echo "ERRO: o nome nao pode conter aspas nem barra invertida." >&2; exit 2 ;;
esac

BASE_URL=${BASE_URL:-http://localhost:8080}
PRODUTO_NOME=${PRODUTO_NOME:-Baozi de Carne}
PRODUTO_PRECO=${PRODUTO_PRECO:-8.50}
QUANTIDADE=${QUANTIDADE:-3}

STATUS=""
BODY=""

# req <metodo> <caminho> [json] -> imprime a chamada e guarda STATUS e BODY
req() {
  local metodo=$1 caminho=$2 corpo=${3:-}
  echo
  echo "==> $metodo $caminho"
  local args=(-sS -X "$metodo" "$BASE_URL$caminho" -w '\n%{http_code}')
  if [ -n "$corpo" ]; then
    echo "    corpo: $corpo"
    args+=(-H 'Content-Type: application/json' -d "$corpo")
  fi
  local resposta
  if ! resposta=$(curl "${args[@]}"); then
    echo "ERRO: nao foi possivel conectar em $BASE_URL. A API esta no ar? (./scripts/run.sh)" >&2
    exit 1
  fi
  STATUS=${resposta##*$'\n'}
  BODY=${resposta%$'\n'*}
  echo "    HTTP $STATUS"
  if [ -n "$BODY" ]; then echo "    $BODY"; fi
}

# esperar <status> -> aborta se o ultimo status for diferente
esperar() {
  if [ "$STATUS" != "$1" ]; then
    echo "FALHOU: esperado HTTP $1, recebido HTTP $STATUS" >&2
    exit 1
  fi
}

# id_do_corpo -> extrai o campo "id" do ultimo JSON recebido
id_do_corpo() {
  sed -E 's/.*"id":([0-9]+).*/\1/' <<<"$BODY"
}

echo "Testando $BASE_URL com cliente \"$CLIENTE_NOME\""

req POST /clientes "{\"nome\":\"$CLIENTE_NOME\"}";                    esperar 201; CLIENTE_ID=$(id_do_corpo)
req POST /produtos "{\"nome\":\"$PRODUTO_NOME\",\"preco\":$PRODUTO_PRECO,\"estoque\":true}"; esperar 201; PRODUTO_ID=$(id_do_corpo)
req POST /pedidos  "{\"clienteId\":$CLIENTE_ID,\"produtoId\":$PRODUTO_ID,\"quantidade\":$QUANTIDADE}"; esperar 201; PEDIDO_ID=$(id_do_corpo)

req GET /clientes; esperar 200
req GET /produtos; esperar 200
req GET /pedidos;  esperar 200

req GET "/clientes/$CLIENTE_ID"; esperar 200
req GET "/produtos/$PRODUTO_ID"; esperar 200
req GET "/pedidos/$PEDIDO_ID";   esperar 200

if [ -n "${MANTER_DADOS:-}" ]; then
  echo
  echo "MANTER_DADOS definido: nada foi apagado (cliente $CLIENTE_ID, produto $PRODUTO_ID, pedido $PEDIDO_ID)."
else
  # Cliente e produto com pedido nao podem ser apagados (409); apaga na ordem correta.
  req DELETE "/clientes/$CLIENTE_ID"; esperar 409
  req DELETE "/pedidos/$PEDIDO_ID";   esperar 204
  req GET "/pedidos/$PEDIDO_ID";      esperar 404
  req DELETE "/clientes/$CLIENTE_ID"; esperar 204
  req DELETE "/produtos/$PRODUTO_ID"; esperar 204
fi

echo
echo "OK: todos os endpoints responderam como esperado."
