# UberHub Mentorship Service

[![Build](https://github.com/uberhub-mentorias2026/uberhub-mentorship-service/actions/workflows/build.yml/badge.svg)](https://github.com/uberhub-mentorias2026/uberhub-mentorship-service/actions/workflows/build.yml)

Microsserviço de **mentorias e vouchers** do aplicativo **UberHub Mentorias (mentorApp)**, desenvolvido pela Equipe A na disciplina de Programação para Dispositivos Móveis do IFTM.

Ele cuida do ciclo de vida completo de uma mentoria: resgate do voucher, pedido de mentoria com escolha automática do mentor (matchmaking), agendamento, confirmação da sessão, avaliação e pedido de troca. O app mobile (React Native / Expo) consome esta API.

| | |
|---|---|
| **Porta** | `8088` |
| **Base URL** | `http://localhost:8088/api/v1` |
| **Health check** | `GET /api/v1/mentorships/health` e `GET /actuator/health` |
| **Stack** | Java 17 · Spring Boot 3.3.5 · Spring Security (JWT) · Spring Data JPA · MySQL 8.4 |

---

## Sumário

1. [Equipe](#1-equipe)
2. [Funcionalidades](#2-funcionalidades)
3. [Arquitetura](#3-arquitetura)
4. [Tecnologias](#4-tecnologias)
5. [Estrutura do projeto](#5-estrutura-do-projeto)
6. [Modelo de dados](#6-modelo-de-dados)
7. [Ciclo de vida da mentoria](#7-ciclo-de-vida-da-mentoria)
8. [Segurança](#8-segurança)
9. [API REST](#9-api-rest)
10. [Regras de negócio e erros](#10-regras-de-negócio-e-erros)
11. [Como executar](#11-como-executar)
12. [Testes e validação](#12-testes-e-validação)
13. [Documentação complementar](#13-documentação-complementar)
14. [Fluxo de contribuição](#14-fluxo-de-contribuição)

---

## 1. Equipe

| Integrante | Frente | Entregas |
|---|---|---|
| **Eduardo do Carmo Pereira** | Integração com o matchmaking | matchmaking-service publicado na Azure com `POST /api/v1/matchmaking` no contrato do Mentorship; `MATCHMAKING_URL` e `MATCHMAKING_STUB` no Docker Compose apontando para o serviço real; ajuste da porta 8088 |
| **Gabriel Manzi** | Núcleo da mentoria | `POST /mentorships` com matchmaking, `GET /mentorships/mentee`, `GET /mentorships/mentor`, DTOs e mapper |
| **Gabriel Mota** | Vouchers, base do projeto e DER | `POST /vouchers/generate`, `POST /vouchers/redeem`, `GET /vouchers/validate/{code}`, `GET /vouchers/mentor`, DER, revisão de PRs |
| **Masxuel Silva Teles** | Agendamento e status | `PUT /{id}/schedule`, `POST /{id}/schedule/confirm`, `PUT /{id}/status`, regras de transição de status |
| **Mateus Rezende Machado** | Feedback e integrações | `POST /{id}/feedback/mentor`, `POST /{id}/feedback/mentee`, `POST /{id}/request-change`, `AdminClient` e `ProfileClient` |

---

## 2. Funcionalidades

**Mentorado (MENTEE)**
- Resgata um voucher de acesso e valida códigos.
- Pede uma mentoria informando áreas de interesse, horários disponíveis, idioma e formato. O serviço busca os mentores aprovados e escolhe o mais compatível.
- Confirma ou recusa o horário proposto pelo mentor.
- Avalia a mentoria (nota geral, ajuda do mentor e objetivo atingido). Avaliações altas geram um **voucher de recompensa**.
- Pede troca de mentor ou de horário.
- Lista as próprias mentorias e pode cancelar.

**Mentor (MENTOR)**
- Lista as mentorias atribuídas a ele.
- Agenda a sessão (data, duração, formato, link ou local).
- Confirma se a sessão aconteceu, o que libera a avaliação do mentorado.
- Lista os vouchers que recebeu para distribuir.

**Administrador (ADMIN)**
- Gera vouchers em lote (1 a 100), com ou sem mentor dono.

---

## 3. Arquitetura

O UberHub é dividido em microsserviços, cada um com seu próprio banco. Este serviço guarda apenas os dados de mentorias, feedbacks, pedidos de troca e vouchers. Perfis, notificações e autenticação ficam nos serviços das outras equipes e são acessados por HTTP.

```mermaid
flowchart LR
    APP["App Mobile<br/>React Native / Expo"] -- "HTTP/JSON<br/>Authorization: Bearer JWT" --> API

    subgraph EQA["Equipe A"]
        API["mentorship-service<br/>:8088"]
        DB[("MySQL 8.4<br/>:3307 · schema mentorship")]
        API -- "JPA / Hibernate" --> DB
    end

    API -- "RestClient" --> PROFILE["profile-service :8082<br/>mentores aprovados"]
    API -- "RestClient" --> MATCH["matchmaking-service (Azure)<br/>embeddings e5 + score"]
    API -- "RestClient + token de serviço" --> ADMIN["admin-service :8085<br/>vouchers de acesso e recompensa"]
    AUTH["auth-service<br/>emite o JWT"] -. "token" .-> APP
```

**Camadas internas**

```
Controller  ->  Service  ->  Repository  ->  MySQL
 (HTTP, DTO,     (regras de     (Spring Data
  validação)      negócio e      JPA)
                  transições)
                     |
                  client/  ->  serviços externos (RestClient)
```

- **Controllers** recebem a requisição, validam o corpo (Bean Validation) e pegam o usuário do JWT. Não têm regra de negócio.
- **Services** aplicam as regras e as transições de status, sempre dentro de `@Transactional`.
- **Clients** isolam as chamadas a outros serviços. Uma falha no profile-service deixa a mentoria em `pending_match`, e uma falha ao emitir o voucher de recompensa só gera um aviso no log: nenhuma das duas derruba a operação do usuário.
- **Matchmaking real:** o serviço chama o matchmaking-service publicado na Azure (`POST /api/v1/matchmaking`), que recebe os mentores aprovados, ranqueia por similaridade semântica (embeddings `multilingual-e5-small` + sinais lexicais) e devolve `{ mentorId, matchScore, confidence }`.
- **Modo autônomo:** em desenvolvimento, profile e admin são simulados por um servidor **WireMock** (porta 8089), para o serviço rodar sem depender das outras equipes. O matchmaking também tem mock, usado ao apontar `MATCHMAKING_URL` para o WireMock. Detalhes em [`docs/MODO-AUTONOMO.md`](docs/MODO-AUTONOMO.md).

---

## 4. Tecnologias

| Camada | Tecnologias |
|---|---|
| Linguagem e framework | Java 17, Spring Boot 3.3.5 |
| Web | Spring Web (REST), Bean Validation, Jackson |
| Persistência | Spring Data JPA, Hibernate, MySQL 8.4 (H2 nos testes) |
| Segurança | Spring Security, OAuth2 Resource Server (JWT HS256 ou JWKS) |
| Integração | Spring `RestClient` (HTTP/1.1) |
| Observabilidade | Spring Boot Actuator (`/actuator/health`) |
| Produtividade | Lombok, Spring Boot DevTools |
| Testes | JUnit 5, Mockito, Spring Security Test, MockMvc |
| Infra | Docker, Docker Compose, WireMock 3.9, GitHub Actions |

---

## 5. Estrutura do projeto

```
.
├── src/main/java/br/com/uberhub/mentorship
│   ├── controller/   MentorshipController, MentorshipScheduleController, VoucherController
│   ├── service/      MentorshipService, MentorshipScheduleService, VoucherService
│   ├── repository/   Mentorship, Feedback, ChangeRequest e Voucher (Spring Data JPA)
│   ├── model/        Entidades JPA e enums (MentorshipStatus, VoucherStatus)
│   ├── dto/          request/ e response/ (records Java)
│   ├── mapper/       Conversão entidade <-> DTO
│   ├── client/       AdminClient, ProfileClient, MatchmakingClient (HTTP e stub), ServiceTokenProvider
│   ├── security/     CurrentUser (lê userId e papéis do JWT)
│   ├── config/       SecurityConfig, JwtRolesConverter, RestClientConfig, JpaConfig, DemoDataSeeder
│   └── exception/    Exceções de negócio e GlobalExceptionHandler
├── src/test/         Testes unitários e de integração (57 casos)
├── mocks/wiremock/   Respostas simuladas dos serviços externos
├── docs/             DER, contratos, modo autônomo, divisão de tarefas, coleções Postman
├── demo.sh           Script de validação ponta a ponta com curl
├── docker-compose.yml
└── Dockerfile        Build multi-stage (Maven -> JRE 17)
```

---

## 6. Modelo de dados

Banco **MySQL 8.4**, schema `mentorship`. Como cada microsserviço tem seu próprio banco, os ids de usuários (`mentee_id`, `mentor_id`, `owner_id`...) são **referências lógicas** ao auth-service, sem chave estrangeira física.

```mermaid
erDiagram
    MENTORSHIPS ||--o{ MENTORSHIP_EXPERTISE : "possui"
    MENTORSHIPS ||--o{ MENTORSHIP_AVAILABLE_TIMES : "possui"
    MENTORSHIPS ||--o{ FEEDBACKS : "recebe"
    MENTORSHIPS ||--o{ CHANGE_REQUESTS : "registra"

    MENTORSHIPS {
        bigint id PK
        varchar mentee_id "ref. lógica"
        varchar mentor_id "nulo em pending_match"
        varchar voucher_id
        varchar status
        double matching_score
        bit mentee_feedback_submitted
        datetime scheduled_at
        int session_duration
        varchar meeting_link
        varchar confirmation_status
        datetime created_at
    }
    FEEDBACKS {
        bigint id PK
        bigint mentorship_id FK
        varchar author_id
        varchar type "mentor | mentee"
        bit session_completed
        int rating "1..5"
        int mentor_helpfulness "1..5"
        int goal_achievement "1..5"
    }
    CHANGE_REQUESTS {
        bigint id PK
        bigint mentorship_id FK
        varchar mentee_id
        varchar previous_mentor_id
        varchar change_type "mentor | schedule"
        varchar reason
    }
    VOUCHERS {
        bigint id PK
        varchar code UK "XXXX-XXXX-XXXX ou MNT-XXXXXXXX"
        enum status "AVAILABLE | REDEEMED"
        varchar owner_id "mentor dono"
        varchar redeemed_by "mentorado"
    }
```

O DER completo, com todos os campos, está em [`docs/DER.md`](docs/DER.md). As tabelas são criadas e atualizadas pelo Hibernate (`ddl-auto=update`).

---

## 7. Ciclo de vida da mentoria

O status é um enum (`MentorshipStatus`) com a lista de transições permitidas. Toda mudança passa por um único método `transition`; uma transição fora da lista retorna **400 `invalid_status_transition`**.

```mermaid
stateDiagram-v2
    [*] --> pending_match: POST /mentorships
    pending_match --> matched: matchmaking encontrou mentor
    matched --> scheduled: PUT /{id}/schedule
    scheduled --> scheduled: reagendamento
    scheduled --> in_progress: feedback do mentor (sessionCompleted = true)
    in_progress --> completed: avaliação do mentorado
    matched --> change_requested: request-change
    scheduled --> change_requested: request-change
    in_progress --> change_requested: request-change
    change_requested --> pending_match
    change_requested --> matched
    pending_match --> cancelled: PUT /{id}/status
    matched --> cancelled
    scheduled --> cancelled
    change_requested --> cancelled
    completed --> [*]
    cancelled --> [*]
```

| Status | Significado |
|---|---|
| `pending_match` | Pedido criado, aguardando um mentor |
| `matched` | Mentor definido pelo matchmaking |
| `scheduled` | Sessão agendada (confirmação `pending`, `confirmed` ou `rejected`) |
| `in_progress` | Mentor confirmou a sessão; aguardando a avaliação |
| `completed` | Mentorado avaliou; mentoria encerrada |
| `change_requested` | Mentorado pediu troca de mentor ou de horário |
| `cancelled` | Mentoria cancelada por um participante |

---

## 8. Segurança

- A API é **stateless**: não há sessão no servidor. Toda rota, exceto os health checks, exige o header `Authorization: Bearer <JWT>`.
- O token é emitido pelo auth-service e validado pelo Spring Security (OAuth2 Resource Server), com assinatura **HS256** (`JWT_SECRET`) ou chaves públicas via JWKS (`JWT_JWK_SET_URI`).
- Claims usados: `userId` (id do usuário) e `roles` (ex.: `"ROLE_MENTEE,ROLE_MENTOR"`), lidos pelo `JwtRolesConverter`.
- Cada endpoint declara o papel exigido com `@PreAuthorize` (`MENTEE`, `MENTOR`, `ADMIN`). Papel errado: **403**.
- **Isolamento por dono:** o id do usuário vem do token, nunca do corpo da requisição. As consultas filtram pelo dono da mentoria; quem não é participante recebe **404**, para não revelar que a mentoria existe.
- Nas chamadas entre serviços (ex.: emitir voucher de recompensa no admin-service), o `ServiceTokenProvider` gera um JWT próprio com papel `ROLE_SERVICE` e validade de 60 segundos.

---

## 9. API REST

Base: `http://localhost:8088/api/v1`. Corpo e respostas em JSON.

### Mentorias

| Método | Rota | Papel | Descrição | Sucesso |
|---|---|---|---|---|
| GET | `/mentorships/health` | público | Health check do serviço | 200 |
| POST | `/mentorships` | MENTEE | Cria a mentoria, consome o voucher e executa o matchmaking | **201** |
| GET | `/mentorships/mentee` | autenticado | Mentorias do mentorado logado | 200 |
| GET | `/mentorships/mentor` | autenticado | Mentorias do mentor logado | 200 |
| PUT | `/mentorships/{id}/schedule` | MENTOR | Agenda ou reagenda a sessão | 200 |
| POST | `/mentorships/{id}/schedule/confirm` | MENTEE | Confirma (`true`) ou recusa (`false`) o horário | 200 |
| PUT | `/mentorships/{id}/status` | participante | Cancela a mentoria (aceita só `cancelled`) | 200 |
| POST | `/mentorships/{id}/feedback/mentor` | MENTOR | Informa se a sessão aconteceu | 200 |
| POST | `/mentorships/{id}/feedback/mentee` | MENTEE | Avalia a mentoria | 200 |
| POST | `/mentorships/{id}/request-change` | MENTEE | Pede troca de mentor ou de horário | 200 |

### Vouchers

| Método | Rota | Papel | Descrição | Sucesso |
|---|---|---|---|---|
| POST | `/vouchers/generate` | ADMIN | Gera de 1 a 100 vouchers, com dono opcional | 201 |
| GET | `/vouchers/mentor` | MENTOR | Vouchers do mentor logado | 200 |
| POST | `/vouchers/redeem` | MENTEE | Resgata um voucher pelo código | 200 |
| GET | `/vouchers/validate/{code}` | autenticado | Informa se o código existe e está disponível | 200 |

### Exemplos

**Criar mentoria**: `POST /mentorships`

```json
{
  "voucherId": "voucher-demo-1",
  "preferences": {
    "expertise": ["Java", "Spring Boot"],
    "availableTimes": ["Terca 19:00"],
    "preferredLanguage": "pt-BR",
    "sessionFormat": "online"
  }
}
```

Resposta `201 Created`:

```json
{ "id": 11, "menteeId": "mentee-demo-1", "mentorId": "mentor-demo-1",
  "voucherId": "voucher-demo-1", "status": "matched", "matchingScore": 0.82 }
```

`voucherId` é opcional: sem ele, o serviço usa o primeiro voucher resgatado do mentorado no admin-service.

**Agendar sessão**: `PUT /mentorships/{id}/schedule`

```json
{
  "scheduledAt": "2026-12-15T19:00:00",
  "duration": 60,
  "format": "online",
  "meetingLink": "https://meet.google.com/uberhub-demo",
  "timezone": "America/Sao_Paulo"
}
```

`scheduledAt` aceita ISO com `Z`, com offset ou sem fuso; sem fuso, é interpretado em `America/Sao_Paulo`.

**Confirmar horário**: `POST /mentorships/{id}/schedule/confirm` com `{ "confirmed": true }`

**Feedback do mentor**: `POST /mentorships/{id}/feedback/mentor` com `{ "sessionCompleted": true }`

**Avaliação do mentorado**: `POST /mentorships/{id}/feedback/mentee`

```json
{ "rating": 5, "feedback": "Excelente mentoria!", "mentorHelpfulness": 5, "goalAchievement": 5 }
```

**Pedido de troca**: `POST /mentorships/{id}/request-change`

```json
{ "changeType": "mentor", "reason": "Conflito de agenda com o mentor atual" }
```

**Resgatar voucher**: `POST /vouchers/redeem` com `{ "code": "DEMO-0001-AAAA" }`

**Gerar vouchers**: `POST /vouchers/generate` com `{ "quantity": 3, "ownerId": "mentor-demo-1" }`

---

## 10. Regras de negócio e erros

Todo erro segue o mesmo formato:

```json
{
  "status": 400,
  "error": "mentorship_not_in_progress",
  "message": "A mentoria precisa estar em andamento (in_progress) para receber avaliação",
  "path": "/api/v1/mentorships/11/feedback/mentee",
  "timestamp": "2026-12-08T23:30:00"
}
```

| Regra | HTTP | `error` |
|---|---|---|
| Campo obrigatório ausente, nota fora de 1 a 5, código de voucher em formato inválido | 400 | `validation_error` |
| JSON malformado ou data em formato inválido | 400 | `invalid_request_body` |
| Transição de status não permitida (ex.: agendar mentoria concluída) | 400 | `invalid_status_transition` |
| **RN42:** avaliar mentoria que não está `in_progress` | 400 | `mentorship_not_in_progress` |
| **RN47:** avaliar a mesma mentoria duas vezes | 400 | `feedback_already_submitted` |
| Criar mentoria sem voucher resgatado | 400 | `voucher_required` |
| Voucher inválido, expirado ou já utilizado no admin-service | 400 | `voucher_not_available` |
| admin-service fora do ar ao consumir o voucher | 400 | `voucher_service_unavailable` |
| Sem token ou token inválido | 401 | – |
| Papel sem permissão para a rota | 403 | `Forbidden` |
| Mentoria inexistente ou de outro dono; voucher inexistente | 404 | `Not Found` |
| Resgatar voucher já utilizado | 409 | `Conflict` |

Outras regras:
- Voucher aceita os formatos `XXXX-XXXX-XXXX` e `MNT-XXXXXXXX`, sem diferenciar maiúsculas de minúsculas.
- O mentor só agenda mentorias em `matched` ou `scheduled` (reagendamento).
- `PUT /status` aceita apenas `cancelled`; os demais status mudam pelas rotas próprias.
- Avaliação com `rating` ≥ 4 e `goalAchievement` ≥ 4 gera um voucher de recompensa no admin-service.

---

## 11. Como executar

### Pré-requisitos

- Docker e Docker Compose
- Java 17 e Maven 3.9 (só para rodar fora do Docker)
- No Windows: clone em um caminho **sem acentos nem espaços** (ex.: `C:\dev\...`)

### Opção 1: tudo no Docker (recomendado)

```bash
git clone https://github.com/uberhub-mentorias2026/uberhub-mentorship-service.git
cd uberhub-mentorship-service
docker compose up -d --build
curl http://localhost:8088/api/v1/mentorships/health   # {"status":"UP","service":"mentorship-service"}
```

| Container | Porta | Função |
|---|---|---|
| `mentorship-service` | 8088 | API |
| `mentorship-mysql` | 3307 | Banco MySQL 8.4 |
| `mentorship-mock-backend` | 8089 | WireMock simulando profile e admin (painel em `/__admin`) |

### Opção 2: aplicação na IDE ou no Maven

```bash
docker compose up -d mentorship-db      # só o banco
mvn spring-boot:run
```

No Docker Compose, o matchmaking usa por padrão o serviço real na Azure. Para rodar sem internet, use o mock: `MATCHMAKING_URL=http://mock-backend:8080 docker compose up -d`.

Fora do Docker, aponte `PROFILE_URL` e `ADMIN_URL` para `http://localhost:8089` para usar os mocks. Para o matchmaking, use a URL da Azure, o mock (`http://localhost:8089`) ou `MATCHMAKING_STUB=true` para o matchmaking falso interno.

### Variáveis de ambiente

| Variável | Padrão | Descrição |
|---|---|---|
| `PORT` | `8088` | Porta HTTP |
| `DB_URL` | `jdbc:mysql://localhost:3307/mentorship?serverTimezone=UTC` | URL JDBC |
| `DB_USER` / `DB_PASSWORD` | `root` / `root` | Credenciais do banco (apenas desenvolvimento) |
| `JWT_SECRET` | segredo de desenvolvimento | Chave HS256, igual à do auth-service |
| `JWT_JWK_SET_URI` | vazio | Se preenchido, valida o JWT por JWKS em vez do segredo |
| `JWT_ROLES_CLAIM` | `roles,role` | Claims lidos como papéis |
| `PROFILE_URL` | `http://localhost:8082` | profile-service |
| `MATCHMAKING_URL` | `http://localhost:8083` (no Docker Compose: `https://matchmaking-uberhub.northcentralus.cloudapp.azure.com`) | matchmaking-service |
| `MATCHMAKING_STUB` | `false` | `true` usa o matchmaking falso interno |
| `ADMIN_URL` | `http://localhost:8085` | admin-service |
| `APP_SEED_ENABLED` | `true` | Cria os dados de demonstração na primeira subida |

> Os valores padrão de segredo e senha servem só para desenvolvimento. Em produção, defina `JWT_SECRET` e as credenciais do banco por variável de ambiente.

### Dados de demonstração

Com o banco vazio, o `DemoDataSeeder` cria (de forma idempotente):

- **Vouchers:** `DEMO-0001-AAAA` e `MNT-DEMO0002` disponíveis, e `DEMO-0003-CCCC` já resgatado, todos de `mentor-demo-1`.
- **Mentorias:** uma `matched` (`mentee-demo-1` com `mentor-demo-1`), uma `scheduled` (`mentee-demo-2` com `mentor-demo-1`) e uma `completed` com feedbacks (`mentee-demo-3` com `mentor-demo-2`).

---

## 12. Testes e validação

### Testes automatizados

```bash
mvn clean verify
```

57 casos de teste (JUnit 5 + Mockito + MockMvc, com H2 em memória):

| Classe | Cobre |
|---|---|
| `MentorshipServiceTest` | Criação com matchmaking, feedbacks, avaliação com recompensa, pedido de troca |
| `MentorshipScheduleServiceTest` | Agendamento, confirmação, cancelamento e transições |
| `VoucherServiceTest` | Geração, resgate e validação de vouchers |
| `MentorshipControllerTest`, `MentorshipScheduleControllerTest`, `VoucherControllerTest` | Rotas HTTP, papéis (401/403) e códigos de erro |
| `JwtRolesConverterTest`, `CurrentUserTest` | Leitura de papéis e do usuário a partir do JWT |
| `DemoDataSeederTest` | Seed idempotente |

O **GitHub Actions** (`.github/workflows/build.yml`) roda `mvn -B clean verify` a cada push na `main` e em todo Pull Request.

### Validação ponta a ponta (`demo.sh`)

Com o ambiente no ar, o script gera os tokens JWT de teste e percorre o fluxo inteiro com `curl`:

```bash
./demo.sh
```

| Passo | O que valida |
|---|---|
| 1 | Health check |
| 2 | Criação da mentoria com voucher e matchmaking (201, `matched`, score 0.82) |
| 3 | RN42: avaliação antes da hora (400 `mentorship_not_in_progress`) |
| 4 e 5 | Agendamento pelo mentor e confirmação pelo mentorado |
| 6 | Isolamento: um terceiro recebe 404 |
| 7 e 8 | Feedback do mentor (`in_progress`) e avaliação com recompensa (`completed`) |
| 9 | RN47: avaliação duplicada (400 `feedback_already_submitted`) |
| 10 | Fluxo secundário: pedido de troca (`change_requested`) e cancelamento (`cancelled`) |

### Postman

Coleções em [`docs/postman/`](docs/postman/): `Mentorship-Service-Full` (todos os endpoints) e `Mentorship-Vouchers`.

---

## 13. Documentação complementar

| Arquivo | Conteúdo |
|---|---|
| [`docs/DER.md`](docs/DER.md) | Diagrama entidade-relacionamento completo |
| [`docs/CONTRATO-VOUCHER.md`](docs/CONTRATO-VOUCHER.md) | Contrato detalhado dos endpoints de voucher |
| [`docs/MODO-AUTONOMO.md`](docs/MODO-AUTONOMO.md) | Execução com mocks (WireMock) e respostas simuladas |
| [`docs/CONTEXTO-PROJETO.md`](docs/CONTEXTO-PROJETO.md) | Contexto do projeto UberHub e decisões da equipe |
| [`docs/DIVISAO-DE-TAREFAS.md`](docs/DIVISAO-DE-TAREFAS.md) | Divisão de tarefas e marcos |

---

## 14. Fluxo de contribuição

1. `git checkout main && git pull`
2. `git checkout -b feature/<tarefa>`
3. Commits pequenos no padrão `feat:`, `fix:`, `docs:`, `refactor:`, `test:`, `chore:`
4. `mvn clean verify` antes do push
5. Pull Request para a `main` com pelo menos 1 revisor

---

UberHub Mentorias · Equipe A · Programação para Dispositivos Móveis · IFTM · 2026
