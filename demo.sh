#!/usr/bin/env bash
set -e

BASE_URL="http://localhost:8088"
SECRET="dev-only-secret-change-me-0123456789-abcdef"

b64url() { openssl base64 -e -A | tr '+/' '-_' | tr -d '='; }
jwt_sign() {
  H=$(printf '{"alg":"HS256","typ":"JWT"}' | b64url)
  P=$(printf '{"sub":"%s@uberhub.com","userId":"%s","roles":"%s","exp":1893456000}' "$1" "$1" "$2" | b64url)
  S=$(printf '%s.%s' "$H" "$P" | openssl dgst -sha256 -hmac "$SECRET" -binary | b64url)
  printf '%s.%s.%s' "$H" "$P" "$S"
}

TOKEN_MENTEE=$(jwt_sign "mentee-demo-1" "ROLE_MENTEE")
TOKEN_MENTOR=$(jwt_sign "mentor-demo-1" "ROLE_MENTOR")
TOKEN_INTRUDER=$(jwt_sign "mentee-intruso" "ROLE_MENTEE")

echo "============================================================"
echo "  DEMONSTRACAO OFICIAL: UBERHUB MENTORSHIP SERVICE (:8088)"
echo "============================================================"

echo -e "\n[1] Health Check (GET /api/v1/mentorships/health):"
curl -s "$BASE_URL/api/v1/mentorships/health" && echo ""

echo -e "\n[2] Criando Mentoria com Voucher + Matchmaking (POST /api/v1/mentorships):"
CREATE_RES=$(curl -s -X POST "$BASE_URL/api/v1/mentorships" \
  -H "Authorization: Bearer $TOKEN_MENTEE" \
  -H "Content-Type: application/json" \
  -d '{
    "voucherId": "voucher-demo-1",
    "preferences": {
      "expertise": ["Java", "Spring Boot"],
      "availableTimes": ["Terca 19:00"],
      "preferredLanguage": "pt-BR",
      "sessionFormat": "online"
    }
  }')
echo "$CREATE_RES"
MENTORSHIP_ID=$(echo "$CREATE_RES" | grep -o '"id":[0-9]*' | head -n1 | cut -d':' -f2)
echo "-> Mentoria ID criada: $MENTORSHIP_ID (Status esperado: matched)"

echo -e "\n[3] Bloqueio de Avaliacao Prematura (RN42 - antes do feedback do mentor):"
curl -s -X POST "$BASE_URL/api/v1/mentorships/$MENTORSHIP_ID/feedback/mentee" \
  -H "Authorization: Bearer $TOKEN_MENTEE" \
  -H "Content-Type: application/json" \
  -d '{"rating":5,"feedback":"Tentativa prematura","mentorHelpfulness":5,"goalAchievement":5}' && echo ""

echo -e "\n[4] Mentor Registra Agendamento (PUT /api/v1/mentorships/$MENTORSHIP_ID/schedule):"
curl -s -X PUT "$BASE_URL/api/v1/mentorships/$MENTORSHIP_ID/schedule" \
  -H "Authorization: Bearer $TOKEN_MENTOR" \
  -H "Content-Type: application/json" \
  -d '{
    "scheduledAt": "2026-12-15T19:00:00",
    "duration": 60,
    "format": "online",
    "meetingLink": "https://meet.google.com/uberhub-demo",
    "timezone": "America/Sao_Paulo"
  }' && echo ""

echo -e "\n[5] Mentorado Confirma Horario (POST /api/v1/mentorships/$MENTORSHIP_ID/schedule/confirm):"
curl -s -X POST "$BASE_URL/api/v1/mentorships/$MENTORSHIP_ID/schedule/confirm" \
  -H "Authorization: Bearer $TOKEN_MENTEE" \
  -H "Content-Type: application/json" \
  -d '{"confirmed": true}' && echo ""

echo -e "\n[6] Seguranca / Isolamento de Dono (Terceiro tentando acessar -> 404):"
curl -s -o /dev/null -w "HTTP Status para terceiro: %{http_code}\n" \
  -X POST "$BASE_URL/api/v1/mentorships/$MENTORSHIP_ID/request-change" \
  -H "Authorization: Bearer $TOKEN_INTRUDER" \
  -H "Content-Type: application/json" \
  -d '{"changeType":"mentor","reason":"Tentativa indevida de terceiro"}'

echo -e "\n[7] Mentor Confirma Realizacao da Sessao (POST /api/v1/mentorships/$MENTORSHIP_ID/feedback/mentor):"
curl -s -X POST "$BASE_URL/api/v1/mentorships/$MENTORSHIP_ID/feedback/mentor" \
  -H "Authorization: Bearer $TOKEN_MENTOR" \
  -H "Content-Type: application/json" \
  -d '{"sessionCompleted": true}' && echo ""

echo -e "\n[8] Mentorado Avalia Sessao + Gera Voucher Recompensa (POST /api/v1/mentorships/$MENTORSHIP_ID/feedback/mentee):"
curl -s -X POST "$BASE_URL/api/v1/mentorships/$MENTORSHIP_ID/feedback/mentee" \
  -H "Authorization: Bearer $TOKEN_MENTEE" \
  -H "Content-Type: application/json" \
  -d '{
    "rating": 5,
    "feedback": "Excelente mentoria de arquitetura!",
    "mentorHelpfulness": 5,
    "goalAchievement": 5
  }' && echo ""

echo -e "\n[9] Bloqueio de Avaliacao Duplicada (RN47):"
curl -s -X POST "$BASE_URL/api/v1/mentorships/$MENTORSHIP_ID/feedback/mentee" \
  -H "Authorization: Bearer $TOKEN_MENTEE" \
  -H "Content-Type: application/json" \
  -d '{"rating":5,"feedback":"Segunda tentativa","mentorHelpfulness":5,"goalAchievement":5}' && echo ""

echo -e "\n[10] Fluxo Secundario: Criacao + Solicitacao de Troca + Cancelamento:"
M2_RES=$(curl -s -X POST "$BASE_URL/api/v1/mentorships" \
  -H "Authorization: Bearer $TOKEN_MENTEE" \
  -H "Content-Type: application/json" \
  -d '{"preferences":{"expertise":["Docker"],"availableTimes":["Quinta 20:00"],"preferredLanguage":"pt-BR","sessionFormat":"online"}}')
M2_ID=$(echo "$M2_RES" | grep -o '"id":[0-9]*' | head -n1 | cut -d':' -f2)
echo "-> Mentoria 2 ID: $M2_ID"
curl -s -X POST "$BASE_URL/api/v1/mentorships/$M2_ID/request-change" \
  -H "Authorization: Bearer $TOKEN_MENTEE" \
  -H "Content-Type: application/json" \
  -d '{"changeType":"mentor","reason":"Conflito de agenda com o mentor atual"}' && echo ""
curl -s -X PUT "$BASE_URL/api/v1/mentorships/$M2_ID/status" \
  -H "Authorization: Bearer $TOKEN_MENTEE" \
  -H "Content-Type: application/json" \
  -d '{"status":"cancelled"}' && echo ""

echo "============================================================"
echo "  DEMONSTRACAO CONCLUIDA COM SUCESSO!"
echo "============================================================"