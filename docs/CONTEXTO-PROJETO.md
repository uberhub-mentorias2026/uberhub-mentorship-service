# Contexto do projeto - mentorship-service

Documento para retomar o trabalho (por uma pessoa nova ou por outro assistente de IA) sem perder o histórico.
Atualizado em 02/12/2026.

## 1. O projeto

- **App de mentorias UberHub** (projeto acadêmico IFTM). Mentorado resgata voucher, pede mentoria, recebe o mentor mais compatível; mentor agenda e dá feedback; mentorado avalia.
- **Nossa parte:** o `mentorship-service` (Equipe A / Jornada). Repositório: `uberhub-mentorias2026/uberhub-mentorship-service` (branch `main`).
- **Outros serviços** (outras equipes): auth (8081), profile (8082), matchmaking (8083), admin (8085), api-gateway (8080). Nosso serviço usa a porta **8084**, base `/api/v1`.
- **Fonte da verdade do contrato:** o `README.md` do professor (descreve o backend de referência: endpoints, status, JWT, regras RN/RF). Combinado com o professor: **seguir esse README**. Documento antigo: `Arquitetura App Mentoria 2025 v3.pdf`.
- **Prazo do cronograma original:** Marco 1 até 14/11, Marco 2 até 28/11, entrega final 05/12.

## 2. Equipe e divisão

| Pessoa | Frente |
|---|---|
| Gabriel Mota (líder técnico) | vouchers, base do projeto, Docker/mocks, DER, revisão |
| Gabriel Manzi | núcleo da mentoria: `POST /mentorships`, `GET /mentee`, `GET /mentor` (branch `feature/nucleo-mentoria`) |
| Maxsuel Silva | agendamento e status (já na `main`: `MentorshipScheduleController/Service`, DTOs, testes) |
| Matheus Rezende | feedback, request-change, clients (admin/profile) (branches `Mateus-teste` e `mateus-teste`) |

Atenção: as branches `Mateus-teste` e `mateus-teste` colidem no Windows (`git pull` simples falha). Usar `git pull origin main` e pedir para apagar uma delas.

## 3. Stack e ambiente

- Java 17 (máquina local com JDK 21), **Spring Boot 3.3.5**, Maven, Lombok.
- **MySQL 8.4** com Spring Data JPA (`ddl-auto=update`). O professor autorizou MySQL (o README de referência fala em MongoDB).
- Spring Security como resource server: **JWT HS256** com segredo compartilhado (`JWT_SECRET`). Aceita também RS256 via `JWT_JWK_SET_URI`.
- OpenFeign está no `pom.xml`, mas os clients reais ainda não foram escritos.
- Windows + Git Bash + Docker Desktop. Caminho do projeto sem acentos é recomendado (um `ç` no caminho já causou `ClassNotFoundException`).
- Postman do usuário com problema de login; alternativa: Newman (`npx newman run ...`).
- CI: GitHub Actions roda `mvn clean verify` a cada push na `main`.

## 4. O que já está pronto (na `main`)

- Esqueleto em camadas: `controller / service / repository / model / dto / mapper / client / exception / config / security`.
- **Domínio, erros e agendamento alinhados ao README (02/12):**
  - Status em minúsculo (`pending_match`, `matched`, `scheduled`, `in_progress`, `completed`, `change_requested`, `cancelled`) com máquina de transições em `MentorshipStatus`.
  - Entidades `Mentorship` (com `MentorshipPreferences` e `ScheduledSession`), `Feedback` (`feedbacks`) e `ChangeRequest` (`change_requests`).
  - Formato padrão `ApiError` (`{status, error, message, path, timestamp}`) com `BusinessRuleException` e retorno `404` para recurso de terceiros.
  - `MentorshipScheduleController/Service` + testes atualizados usando `CurrentUser.id(jwt)`.
- **Vouchers** (`/api/v1/vouchers`): `POST /generate` (ADMIN, aceita `ownerId`), `GET /mentor` (MENTOR), `POST /redeem` (MENTEE, resgate atômico por `UPDATE ... WHERE status='AVAILABLE'`), `GET /validate/{code}`. Código no formato `XXXX-XXXX-XXXX` (CHAR(14)). Testes unitários e de integração.
- **Segurança tolerante:** `JwtRolesConverter` (aceita `roles`/`role`, texto com vírgula, lista, `Admin`/`ROLE_ADMIN`) e `CurrentUser.id(jwt)` (usa o claim `userId`, com `sub` como alternativa).
- **Modo autônomo (validado em 02/12):** `docker compose up -d --build` sobe `mentorship-db` (MySQL, porta 3307), `mock-backend` (WireMock 3.9.1, porta 8089) e `mentorship-service` (8084). Mocks em `mocks/wiremock/mappings/`. Perfil opcional `tunnel` sobe o **ngrok** (precisa de `NGROK_AUTHTOKEN`; definir `JWT_SECRET` próprio antes de expor).
- Documentos em `docs/`: `CONTEXTO-PROJETO.md`, `CONTRATO-VOUCHER.md`, `DER.md`, `DIVISAO-DE-TAREFAS.md`, `MODO-AUTONOMO.md`, `postman/`.

## 5. Contrato do README que precisamos seguir

**JWT (auth-service):** `sub` = e-mail, `userId` = id, `roles` = `"ROLE_MENTEE,ROLE_MENTOR"` (texto com vírgula). Access 1 h. Cada serviço valida; o gateway não valida. Chamadas entre serviços repassam o token do usuário; só o voucher de recompensa usa token de serviço (`ROLE_SERVICE`, 60 s).

**Erro:** `{ "status", "error", "message", "path", "timestamp" }`, com `error` sendo um **código estável**: `voucher_required`, `voucher_not_available`, `voucher_service_unavailable`, `invalid_status_transition`, `no_scheduled_session`, `mentorship_not_in_progress`, `feedback_already_submitted`.

**Status da mentoria (minúsculos):** `pending_match`, `matched`, `scheduled`, `in_progress`, `completed`, `change_requested`, `cancelled`.
Transições: `pending_match`→`matched`; `matched`→`scheduled`; `scheduled`→`scheduled` (reagendar/confirmar); `scheduled`→`matched` (mentorado recusa o horário); `scheduled`→`in_progress` (mentor informa que a sessão ocorreu); `in_progress`→`completed` (mentorado avalia); `matched`/`scheduled`/`in_progress`→`change_requested`; `pending_match`/`matched`/`scheduled`/`change_requested`→`cancelled`. Qualquer outra: `400 invalid_status_transition`.

**Endpoints do mentorship (README 5.4):**

| Método e caminho | Quem | Corpo |
|---|---|---|
| `POST /mentorships` | MENTEE | `{voucherId?, preferences{expertise[], availableTimes[], preferredLanguage, sessionFormat}}` |
| `GET /mentorships/mentee` e `/mentor` | logado | - |
| `PUT /mentorships/{id}/status` | participante | só `{"status":"cancelled"}` |
| `PUT /mentorships/{id}/schedule` | MENTOR da mentoria | `{scheduledAt, duration, format, meetingLink, location, timezone}` |
| `POST /mentorships/{id}/schedule/confirm` | MENTEE da mentoria | `{confirmed}` (recusar volta a `matched`) |
| `POST /mentorships/{id}/feedback/mentor` | MENTOR da mentoria | `{sessionCompleted}` (true → `in_progress`) |
| `POST /mentorships/{id}/feedback/mentee` | MENTEE da mentoria | `{rating, feedback, mentorHelpfulness, goalAchievement}` (uma vez; → `completed`) |
| `POST /mentorships/{id}/request-change` | MENTEE da mentoria | `{changeType, reason}` (→ `change_requested`) |

**Criar mentoria (passo a passo):** usa o `voucherId` informado ou busca um voucher `redeemed` em `GET /admin/vouchers/mine`; consome em `POST /admin/vouchers/{id}/consume`; salva como `pending_match`; busca mentores em `GET /profiles/mentors?status=APPROVED` (excluindo o próprio mentorado); chama `POST /matchmaking`; se houver mentor, vira `matched`; se o matchmaking falhar, continua `pending_match` sem erro. Recurso de outra pessoa responde **404**, não 403.

**Recompensa:** avaliação com `rating ≥ 4` e `goalAchievement ≥ 4` cria voucher de valor 100, válido por 6 meses, para o **mentorado** (`POST /admin/vouchers` com token de serviço).

**Portas/clients:** profile 8082, matchmaking 8083, admin 8085; URLs por variável de ambiente (`PROFILE_URL`, `ADMIN_URL`, `MATCHMAKING_URL`).

## 6. Pendências, em ordem sugerida

1. ~~**Alinhar o domínio ao README**~~ (Concluído em 02/12).
2. ~~**Verificar o uso de `getSubject()`** em `src/main` (agendamento)~~ (Concluído em 02/12: trocado por `CurrentUser.id(jwt)`).
3. **Implementar** `POST /mentorships`, `GET /mentee`, `GET /mentor`, feedbacks, `request-change`, cancelamento, com a tabela de transições.
4. **Clients reais** (RestTemplate/Feign, repassando o token) para profile, matchmaking e admin, configurados por variável de ambiente. Hoje existe só `MatchmakingClient` (interface) com `StubMatchmakingClient`.
5. **Dados de demonstração** (seed) e **nova coleção do Postman** para o fluxo completo.
6. **Atualizar** `DER.md` (feedbacks e pedidos de troca viram tabelas próprias) e `CONTRATO-*.md`.
7. Lacunas que o README lista como não implementadas e que podem ser nossas: resolver troca de mentor, expiração em 7 dias, validações (data futura, nota 1 a 5, justificativa com 20+ caracteres), ordenar histórico, campo de descrição em `preferences`.

## 7. Decisões em aberto (precisam dos professores)

- **Onde ficam os vouchers:** o README coloca no admin-service (`/admin/vouchers/*`), mas implementamos no mentorship (seguindo o PDF). Sugestão: marcar com tag (`git tag voucher-local-v2`) e deixar de expor, usando o admin (mock) como no README.
- **A mentoria consome crédito de voucher?** README: sim (`voucher_required`). Orientação verbal anterior do professor: o voucher só dá entrada e depois não é usado. Contradição não resolvida.
- Formato do código de voucher: README `MNT-XXXXXXXX`; combinado com o professor `XXXX-XXXX-XXXX`.
- `docs/API.md` dos apps `mentorado` e `mentor` (repositórios `spi-ce-2026/...`): ainda não obtido; é a melhor fonte dos JSONs que os apps esperam.
- Existem imagens Docker do backend de referência? Se sim, dá para testar contra os serviços reais.

## 8. Como rodar

```bash
docker rm -f mentorship-mysql        # só se der conflito de nome de container
docker compose up -d --build
curl http://localhost:8084/actuator/health          # {"status":"UP"}
curl http://localhost:8089/api/v1/profiles/mentors  # mocks
mvn clean verify                                    # testes (H2 em memória, sem Docker)

## 5. Contrato do README que precisamos seguir

- **JWT (auth-service):** `sub` = e-mail, `userId` = id, `roles` = `"ROLE_MENTEE,ROLE_MENTOR"`. Chamadas entre serviços repassam o token do usuário; só o voucher de recompensa usa token de serviço (`ROLE_SERVICE`, 60 s).
- **Erro:** `{ "status", "error", "message", "path", "timestamp" }` com `error` sendo código estável (`voucher_required`, `voucher_not_available`, `voucher_service_unavailable`, `invalid_status_transition`, `no_scheduled_session`, `mentorship_not_in_progress`, `feedback_already_submitted`).
- **Status (minúsculos):** `pending_match`, `matched`, `scheduled`, `in_progress`, `completed`, `change_requested`, `cancelled`. Recurso de terceiros responde **404**.
- **Endpoints (README 5.4):** `POST /mentorships` (MENTEE), `GET /mentorships/mentee` e `/mentor`, `PUT /mentorships/{id}/status` (só `{"status":"cancelled"}`), `PUT /mentorships/{id}/schedule` (MENTOR), `POST /mentorships/{id}/schedule/confirm` (`{confirmed}`, recusar volta a `matched`), `POST /mentorships/{id}/feedback/mentor` (`{sessionCompleted}` true -> `in_progress`), `POST /mentorships/{id}/feedback/mentee` (`{rating, feedback, mentorHelpfulness, goalAchievement}` uma vez -> `completed`; se `rating >= 4` e `goalAchievement >= 4`, gera voucher recompensa valor 100 por 6 meses via `POST /admin/vouchers`), `POST /mentorships/{id}/request-change` (`{changeType, reason}` -> `change_requested`).
- **Portas/env:** profile 8082 (`PROFILE_URL`), matchmaking 8083 (`MATCHMAKING_URL`), admin 8085 (`ADMIN_URL`).

## 6. Pendências, em ordem sugerida

1. ~~**Alinhar o domínio ao README**~~ (Concluído em 02/12).
2. ~~**Verificar o uso de `getSubject()`** em `src/main` (agendamento)~~ (Concluído em 02/12: trocado por `CurrentUser.id(jwt)`).
3. **Implementar** `POST /mentorships`, `GET /mentee`, `GET /mentor`, feedbacks, `request-change`, cancelamento, com a tabela de transições.
4. **Clients reais** (RestTemplate/Feign, repassando o token) para profile, matchmaking e admin, configurados por variável de ambiente.
5. **Dados de demonstração** (seed) e **nova coleção do Postman** para o fluxo completo.
6. **Atualizar** `DER.md` (feedbacks e pedidos de troca viram tabelas próprias) e `CONTRATO-*.md`.
7. Lacunas opcionais: resolver troca de mentor, expiração em 7 dias, validações extras (data futura, nota 1-5, justificativa 20+ chars).

## 7. Decisões em aberto (precisam dos professores)

- **Onde ficam os vouchers:** README coloca no admin-service (`/admin/vouchers/*`), mas implementamos no mentorship (PDF). Sugestão: tag `voucher-local-v2` e usar o admin (mock) como no README.
- **Consumo de crédito de voucher:** README exige (`voucher_required`); orientação verbal anterior dizia que não consome. Contradição em aberto.
- **Formato do código:** README `MNT-XXXXXXXX` vs combinado `XXXX-XXXX-XXXX`.
- **`docs/API.md` dos apps `mentorado` e `mentor`** e **imagens Docker do backend de referência**: ainda pendentes.

## 8. Como rodar

- `docker compose up -d --build` (sobe MySQL 3307, WireMock 8089 e mentorship-service 8084)
- `mvn clean verify` (testes com H2 em memória, sem Docker)

## 9. Como trabalhar (preferências e fluxo)

- Responder em português, comandos para Git Bash (Windows), blocos curtos para não truncar no terminal.
- Evitar imagens; colar apenas trechos de `ERROR`/`Caused by`.
- Nunca afirmar que algo foi testado sem rodar `mvn clean verify`.
- Fluxo Git: `git pull origin main` antes, `mvn clean verify` antes do push, `git pull --rebase origin main` antes de `git push`. Sem `push --force` na `main`.
