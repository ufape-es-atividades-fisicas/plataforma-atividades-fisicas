#!/usr/bin/env bash
set -uo pipefail

RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BACKEND="$RAIZ/backend"
FRONTEND="$RAIZ/frontend"
PORTA="${PORTA:-8080}"
BASE="http://localhost:$PORTA"
ADMIN_EMAIL="${ADMIN_EMAIL:-admin@atividadesfisicas.com}"
ADMIN_SENHA="${ADMIN_SENHA:-Admin@123}"
NODE_VERSAO="${NODE_VERSAO:-24}"
TIMEOUT_API="${TIMEOUT_API:-180}"

RODAR_BACKEND=1
RODAR_FRONTEND=1
RODAR_API=1
MANTER_LOGS=0

if [ -t 1 ]; then
  VERDE=$'\e[32m'; VERMELHO=$'\e[31m'; AMARELO=$'\e[33m'; AZUL=$'\e[36m'; NEGRITO=$'\e[1m'; RESET=$'\e[0m'
else
  VERDE=""; VERMELHO=""; AMARELO=""; AZUL=""; NEGRITO=""; RESET=""
fi

uso() {
  cat <<EOF
Uso: scripts/testar-tudo.sh [opções]

Roda, em ordem:
  1. Testes do backend      (cd backend && ./mvnw test)
  2. Testes do frontend     (ng test --watch=false no Node $NODE_VERSAO)
  3. Teste da API com curl  (sobe a API, testa cadastro, login e admin, e para o servidor)

Opções:
  --so-backend     roda só a etapa 1
  --so-frontend    roda só a etapa 2
  --so-api         roda só a etapa 3
  --sem-backend    pula a etapa 1
  --sem-frontend   pula a etapa 2
  --sem-api        pula a etapa 3
  --manter-logs    não apaga a pasta de logs no final
  -h, --help       mostra esta ajuda

Variáveis de ambiente (com o valor padrão):
  PORTA=$PORTA  ADMIN_EMAIL=$ADMIN_EMAIL  ADMIN_SENHA=***
  NODE_VERSAO=$NODE_VERSAO  TIMEOUT_API=$TIMEOUT_API (segundos para a API subir)

Código de saída: 0 se tudo passou, 1 se alguma etapa falhou.
EOF
}

for arg in "$@"; do
  case "$arg" in
    --so-backend)   RODAR_BACKEND=1; RODAR_FRONTEND=0; RODAR_API=0 ;;
    --so-frontend)  RODAR_BACKEND=0; RODAR_FRONTEND=1; RODAR_API=0 ;;
    --so-api)       RODAR_BACKEND=0; RODAR_FRONTEND=0; RODAR_API=1 ;;
    --sem-backend)  RODAR_BACKEND=0 ;;
    --sem-frontend) RODAR_FRONTEND=0 ;;
    --sem-api)      RODAR_API=0 ;;
    --manter-logs)  MANTER_LOGS=1 ;;
    -h|--help)      uso; exit 0 ;;
    *) echo "${VERMELHO}Opção desconhecida: $arg${RESET}"; uso; exit 2 ;;
  esac
done

LOGS="$(mktemp -d "${TMPDIR:-/tmp}/testar-tudo.XXXXXX")"
API_PID=""
declare -a RESUMO=()
FALHAS=0

titulo() { printf '\n%s==== %s ====%s\n' "$NEGRITO$AZUL" "$1" "$RESET"; }
info()   { printf '%s•%s %s\n' "$AZUL" "$RESET" "$1"; }
aviso()  { printf '%s! %s%s\n' "$AMARELO" "$1" "$RESET"; }
ok()     { printf '%s✔ %s%s\n' "$VERDE" "$1" "$RESET"; }
falha()  { printf '%s✘ %s%s\n' "$VERMELHO" "$1" "$RESET"; }

registrar() {
  if [ "$2" -eq 0 ]; then
    RESUMO+=("${VERDE}✔${RESET} $1")
  else
    RESUMO+=("${VERMELHO}✘${RESET} $1")
    FALHAS=$((FALHAS + 1))
  fi
}

parar_api() {
  [ -z "$API_PID" ] && return 0
  if kill -0 "$API_PID" 2>/dev/null; then
    info "Parando a API (grupo de processos $API_PID)..."
    kill -TERM -- "-$API_PID" 2>/dev/null
    for _ in $(seq 1 20); do
      kill -0 "$API_PID" 2>/dev/null || break
      sleep 0.5
    done
    if kill -0 "$API_PID" 2>/dev/null; then
      aviso "A API não parou com TERM; enviando KILL."
      kill -KILL -- "-$API_PID" 2>/dev/null
    fi
  fi
  wait "$API_PID" 2>/dev/null
  API_PID=""
  if porta_ocupada; then
    falha "A porta $PORTA continua ocupada depois de parar a API."
  else
    ok "API parada; porta $PORTA livre."
  fi
}

limpar() {
  parar_api
  if [ "$MANTER_LOGS" -eq 1 ] || [ "$FALHAS" -gt 0 ]; then
    info "Logs guardados em: $LOGS"
  else
    rm -rf "$LOGS"
  fi
}
trap limpar EXIT
trap 'echo; aviso "Interrompido."; exit 130' INT TERM

porta_ocupada() {
  curl -s -o /dev/null --max-time 2 "$BASE/" 2>/dev/null
  [ $? -ne 7 ]
}

etapa_backend() {
  titulo "1. Testes do backend"
  info "Rodando ./mvnw test em $BACKEND (log: $LOGS/backend-test.log)"
  (cd "$BACKEND" && ./mvnw test) > "$LOGS/backend-test.log" 2>&1
  local codigo=$?
  local total=0 falhas=0 erros=0 pulados=0
  shopt -s nullglob
  for relatorio in "$BACKEND"/target/surefire-reports/*.txt; do
    local linha
    linha="$(grep -m1 'Tests run:' "$relatorio")"
    local classe
    classe="$(basename "$relatorio" .txt)"
    classe="${classe##*.}"
    local t f e p
    t="$(sed -nE 's/.*Tests run: ([0-9]+).*/\1/p' <<<"$linha")"
    f="$(sed -nE 's/.*Failures: ([0-9]+).*/\1/p' <<<"$linha")"
    e="$(sed -nE 's/.*Errors: ([0-9]+).*/\1/p' <<<"$linha")"
    p="$(sed -nE 's/.*Skipped: ([0-9]+).*/\1/p' <<<"$linha")"
    total=$((total + ${t:-0})); falhas=$((falhas + ${f:-0})); erros=$((erros + ${e:-0})); pulados=$((pulados + ${p:-0}))
    if [ "${f:-0}" -eq 0 ] && [ "${e:-0}" -eq 0 ]; then
      printf '  %s✔%s %-40s %3s testes\n' "$VERDE" "$RESET" "$classe" "$t"
    else
      printf '  %s✘%s %-40s %3s testes, %s falhas, %s erros\n' "$VERMELHO" "$RESET" "$classe" "$t" "$f" "$e"
    fi
  done
  shopt -u nullglob
  if [ "$codigo" -eq 0 ]; then
    ok "Backend: $total testes, $falhas falhas, $erros erros, $pulados pulados."
  else
    falha "Backend falhou (código $codigo). Últimas linhas do log:"
    grep -E 'ERROR|FAIL|Tests run:' "$LOGS/backend-test.log" | tail -20
  fi
  registrar "Testes do backend ($total testes)" "$codigo"
}

preparar_node() {
  if [ ! -s "$HOME/.nvm/nvm.sh" ]; then
    falha "nvm não encontrado em ~/.nvm/nvm.sh."
    return 1
  fi
  source "$HOME/.nvm/nvm.sh"
  if ! nvm use "$NODE_VERSAO" > /dev/null; then
    falha "Não foi possível ativar o Node $NODE_VERSAO com o nvm (instale com: nvm install $NODE_VERSAO)."
    return 1
  fi
  info "Node ativo: $(node -v) ($(command -v node))"
  if [ -e "$HOME/node_modules/.bin/node" ]; then
    aviso "Existe $HOME/node_modules/.bin/node ($("$HOME/node_modules/.bin/node" -v 2>/dev/null))."
    aviso "Com ele, 'npx ng ...' roda nesse Node, e não no $NODE_VERSAO. Por isso este script chama o ng direto com o Node do nvm."
  fi
}

etapa_frontend() {
  titulo "2. Testes do frontend"
  if ! preparar_node; then
    registrar "Testes do frontend (Node indisponível)" 1
    return
  fi
  local ng="$FRONTEND/node_modules/@angular/cli/bin/ng.js"
  if [ ! -f "$ng" ]; then
    aviso "node_modules do frontend não encontrado; rodando npm ci..."
    if ! (cd "$FRONTEND" && npm ci) > "$LOGS/frontend-npm-ci.log" 2>&1; then
      falha "npm ci falhou. Veja $LOGS/frontend-npm-ci.log"
      registrar "Testes do frontend (npm ci falhou)" 1
      return
    fi
  fi
  info "Rodando ng test --watch=false em $FRONTEND (log: $LOGS/frontend-test.log)"
  (cd "$FRONTEND" && NO_COLOR=1 node "$ng" test --watch=false) > "$LOGS/frontend-test.log" 2>&1
  local codigo=$?
  if grep -q 'has not been officially tested on this Node.js version' "$LOGS/frontend-test.log"; then
    aviso "O Angular avisou que a versão do Node não é suportada. Confira o log."
  fi
  local arquivos testes
  arquivos="$(sed -nE 's/.*Test Files +(.*)\(.*/\1/p' "$LOGS/frontend-test.log" | tail -1 | sed 's/ *$//')"
  testes="$(sed -nE 's/^ *Tests +(.*)\(.*/\1/p' "$LOGS/frontend-test.log" | tail -1 | sed 's/ *$//')"
  [ -n "$arquivos" ] && info "Arquivos de teste: $arquivos"
  [ -n "$testes" ] && info "Testes: $testes"
  if [ "$codigo" -eq 0 ]; then
    ok "Frontend passou."
  else
    falha "Frontend falhou (código $codigo). Últimas linhas do log:"
    tail -30 "$LOGS/frontend-test.log"
  fi
  registrar "Testes do frontend (${testes:-sem contagem})" "$codigo"
}

CHAMADA_STATUS=""
CHAMADA_CORPO=""
CASOS_OK=0
CASOS_FALHA=0

chamar() {
  local metodo="$1" caminho="$2" token="${3:-}" corpo="${4:-}"
  local args=(-s -o "$LOGS/resposta.json" -w '%{http_code}' -X "$metodo" "$BASE$caminho")
  [ -n "$token" ] && args+=(-H "Authorization: Bearer $token")
  [ -n "$corpo" ] && args+=(-H 'Content-Type: application/json' -d "$corpo")
  CHAMADA_STATUS="$(curl "${args[@]}")"
  CHAMADA_CORPO="$(cat "$LOGS/resposta.json" 2>/dev/null)"
}

checar() {
  local descricao="$1" esperado="$2" trecho="${3:-}"
  local num=$((CASOS_OK + CASOS_FALHA + 1))
  local largura=52 preenchimento=""
  [ "${#descricao}" -lt "$largura" ] && printf -v preenchimento '%*s' $((largura - ${#descricao})) ''
  if [ "$CHAMADA_STATUS" = "$esperado" ] && { [ -z "$trecho" ] || grep -qF -- "$trecho" <<<"$CHAMADA_CORPO"; }; then
    printf '  %s✔%s %2d. %s%s HTTP %s\n' "$VERDE" "$RESET" "$num" "$descricao" "$preenchimento" "$CHAMADA_STATUS"
    CASOS_OK=$((CASOS_OK + 1))
  else
    printf '  %s✘%s %2d. %s%s HTTP %s (esperado %s%s)\n' "$VERMELHO" "$RESET" "$num" "$descricao" "$preenchimento" "$CHAMADA_STATUS" "$esperado" "${trecho:+, contendo \"$trecho\"}"
    printf '       resposta: %s\n' "$CHAMADA_CORPO"
    CASOS_FALHA=$((CASOS_FALHA + 1))
  fi
}

campo_json() {
  sed -nE "s/.*\"$1\" *: *\"?([^\",}]+)\"?.*/\1/p" <<<"$CHAMADA_CORPO" | head -1
}

subir_api() {
  if porta_ocupada; then
    falha "Já existe algo respondendo na porta $PORTA. Pare esse processo antes (ex.: ss -ltnp | grep :$PORTA)."
    return 1
  fi
  info "Subindo a API com ./mvnw spring-boot:run (log: $LOGS/api.log)"
  (cd "$BACKEND" && exec setsid ./mvnw spring-boot:run -Dspring-boot.run.arguments="--server.port=$PORTA") > "$LOGS/api.log" 2>&1 &
  API_PID=$!
  local inicio=$SECONDS
  while [ $((SECONDS - inicio)) -lt "$TIMEOUT_API" ]; do
    if grep -qE 'Started .*Application' "$LOGS/api.log"; then
      ok "API pronta em $BASE após $((SECONDS - inicio))s."
      return 0
    fi
    if ! kill -0 "$API_PID" 2>/dev/null || grep -qE 'APPLICATION FAILED TO START|BUILD FAILURE' "$LOGS/api.log"; then
      falha "A API não subiu. Últimas linhas do log:"
      tail -30 "$LOGS/api.log"
      return 1
    fi
    sleep 1
  done
  falha "A API não ficou pronta em ${TIMEOUT_API}s. Últimas linhas do log:"
  tail -30 "$LOGS/api.log"
  return 1
}

etapa_api() {
  titulo "3. Teste da API com curl"
  if ! subir_api; then
    registrar "Teste da API (não subiu)" 1
    return
  fi

  local email="teste.curl.$(date +%s).$RANDOM@exemplo.com"
  local senha="Senha@123"
  info "Usuário de teste: $email"
  echo

  printf '%s  Cadastro%s\n' "$NEGRITO" "$RESET"
  chamar POST /api/auth/cadastro "" "{\"nome\":\"Teste Curl\",\"email\":\"$email\",\"senha\":\"$senha\"}"
  checar "cadastro válido cria usuário com papel USER" 201 '"papel":"USER"'
  local id_usuario
  id_usuario="$(campo_json id)"

  chamar POST /api/auth/cadastro "" "{\"nome\":\"Teste Curl\",\"email\":\"$email\",\"senha\":\"$senha\"}"
  checar "cadastro com e-mail duplicado" 409 "Já existe uma conta"

  chamar POST /api/auth/cadastro "" '{"nome":"","email":"x","senha":"123"}'
  checar "cadastro com nome, e-mail e senha inválidos" 400 '"senha":'

  chamar POST /api/auth/cadastro "" "{\"nome\":\"Sem Especial\",\"email\":\"outro.$email\",\"senha\":\"Senha1234\"}"
  checar "cadastro com senha sem caractere especial" 400 '"senha":'

  printf '%s  Login%s\n' "$NEGRITO" "$RESET"
  chamar POST /api/auth/login "" "{\"email\":\"$email\",\"senha\":\"Errada@999\"}"
  checar "login com senha errada" 401 "E-mail ou senha inválidos"

  chamar POST /api/auth/login "" "{\"email\":\"naoexiste.$email\",\"senha\":\"$senha\"}"
  checar "login com e-mail inexistente" 401 "E-mail ou senha inválidos"

  chamar POST /api/auth/login "" "{\"email\":\"$email\",\"senha\":\"$senha\"}"
  checar "login do usuário devolve token" 200 '"token"'
  local token_usuario
  token_usuario="$(campo_json token)"

  chamar POST /api/auth/login "" "{\"email\":\"$ADMIN_EMAIL\",\"senha\":\"$ADMIN_SENHA\"}"
  checar "login do admin devolve token" 200 '"token"'
  local token_admin
  token_admin="$(campo_json token)"

  printf '%s  Usuário autenticado (/api/auth/me)%s\n' "$NEGRITO" "$RESET"
  chamar GET /api/auth/me "$token_usuario"
  checar "/me com token do usuário" 200 "\"email\":\"$email\""

  chamar GET /api/auth/me
  checar "/me sem token" 401 "É necessário fazer login"

  chamar GET /api/auth/me "abc.def.ghi"
  checar "/me com token inválido" 401 "É necessário fazer login"

  chamar GET /api/auth/me "${token_usuario%?}x"
  checar "/me com token de assinatura adulterada" 401

  chamar GET /api/auth/me "$token_admin"
  checar "/me com token do admin" 200 '"papel":"ADMIN"'
  local id_admin
  id_admin="$(campo_json id)"

  printf '%s  Admin (/api/admin/usuarios)%s\n' "$NEGRITO" "$RESET"
  chamar GET /api/admin/usuarios
  checar "listar usuários sem token" 401

  chamar GET /api/admin/usuarios "$token_usuario"
  checar "listar usuários com token USER" 403 "não tem permissão"

  chamar GET /api/admin/usuarios "$token_admin"
  checar "listar usuários com token ADMIN" 200 "\"email\":\"$email\""

  chamar PATCH "/api/admin/usuarios/$id_usuario/papel" "$token_usuario" '{"papel":"ADMIN"}'
  checar "USER tenta promover a si mesmo" 403

  chamar PATCH "/api/admin/usuarios/$id_usuario/papel" "$token_admin" '{"papel":"ADMIN"}'
  checar "ADMIN promove usuário a ADMIN" 200 '"papel":"ADMIN"'

  chamar PATCH "/api/admin/usuarios/$id_usuario/papel" "$token_admin" '{"papel":"USER"}'
  checar "ADMIN devolve usuário para USER" 200 '"papel":"USER"'

  chamar PATCH "/api/admin/usuarios/$id_usuario/papel" "$token_admin" '{"papel":"CHEFE"}'
  checar "papel inexistente" 400

  chamar PATCH "/api/admin/usuarios/$id_usuario/papel" "$token_admin" '{}'
  checar "papel não informado" 400

  chamar PATCH "/api/admin/usuarios/999999/papel" "$token_admin" '{"papel":"ADMIN"}'
  checar "usuário inexistente" 404 "Usuário não encontrado"

  chamar PATCH "/api/admin/usuarios/$id_admin/papel" "$token_admin" '{"papel":"USER"}'
  checar "admin tenta alterar o próprio papel" 400 "próprio papel"

  echo
  parar_api

  local total=$((CASOS_OK + CASOS_FALHA))
  if [ "$CASOS_FALHA" -eq 0 ]; then
    ok "API: $CASOS_OK de $total casos passaram."
  else
    falha "API: $CASOS_FALHA de $total casos falharam."
  fi
  registrar "Teste da API ($CASOS_OK/$total casos)" "$CASOS_FALHA"
}

printf '%sProjeto:%s %s\n' "$NEGRITO" "$RESET" "$RAIZ"
printf '%sBranch:%s  %s\n' "$NEGRITO" "$RESET" "$(git -C "$RAIZ" rev-parse --abbrev-ref HEAD 2>/dev/null || echo '?')"

[ "$RODAR_BACKEND" -eq 1 ] && etapa_backend
[ "$RODAR_FRONTEND" -eq 1 ] && etapa_frontend
[ "$RODAR_API" -eq 1 ] && etapa_api

titulo "Resumo"
if [ "${#RESUMO[@]}" -eq 0 ]; then
  aviso "Nenhuma etapa foi executada."
else
  for linha in "${RESUMO[@]}"; do
    printf '  %s\n' "$linha"
  done
fi

if [ "$FALHAS" -eq 0 ]; then
  printf '\n%sTudo passou.%s\n' "$VERDE$NEGRITO" "$RESET"
  exit 0
else
  printf '\n%s%d etapa(s) falharam.%s\n' "$VERMELHO$NEGRITO" "$FALHAS" "$RESET"
  exit 1
fi
