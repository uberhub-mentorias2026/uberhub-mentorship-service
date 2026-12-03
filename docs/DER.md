# DER - mentorship-service

Banco: **MySQL 8.4** (schema `mentorship`). Cada microsserviço possui o seu próprio banco de dados isolado, portanto **não existem chaves estrangeiras físicas para tabelas de outros serviços** (`auth-service`, `profile-service`, `admin-service`). Os campos marcados como referência lógica armazenam os identificadores externos sem constraint no banco.

## Diagrama Entidade-Relacionamento

    erDiagram
      USERS_AUTH ||..o{ MENTORSHIPS : "mentee_id, mentor_id"
      USERS_AUTH ||..o{ VOUCHERS : "owner_id, redeemed_by"
      MENTORSHIPS ||--o{ MENTORSHIP_EXPERTISE : "possui"
      MENTORSHIPS ||--o{ MENTORSHIP_AVAILABLE_TIMES : "possui"
      MENTORSHIPS ||--o{ FEEDBACKS : "recebe"
      MENTORSHIPS ||--o{ CHANGE_REQUESTS : "registra"

      USERS_AUTH {
        varchar id PK "auth-service (externo)"
      }

      MENTORSHIPS {
        bigint id PK
        varchar mentee_id "NN, ref. logica"
        varchar mentor_id "nulo enquanto PENDING_MATCH"
        varchar voucher_id "ref. logica ao voucher consumido"
        varchar status "NN: PENDING_MATCH..COMPLETED"
        double matching_score "score retornado pelo matchmaking"
        bit mentee_feedback_submitted "NN, evita avaliacao duplicada"
        varchar preferred_language
        varchar session_format
        datetime scheduled_at
        int session_duration
        varchar meeting_link
        varchar session_location
        varchar session_timezone
        varchar confirmation_status
        datetime created_at
        datetime updated_at
      }

      MENTORSHIP_EXPERTISE {
        bigint mentorship_id FK "NN"
        varchar expertise "NN"
      }

      MENTORSHIP_AVAILABLE_TIMES {
        bigint mentorship_id FK "NN"
        varchar available_time "NN"
      }

      FEEDBACKS {
        bigint id PK
        bigint mentorship_id FK "NN"
        varchar author_id "NN, ref. logica"
        varchar type "NN: mentor | mentee"
        bit session_completed
        int rating "1..5"
        varchar feedback
        int mentor_helpfulness "1..5"
        int goal_achievement "1..5"
        datetime created_at
      }

      CHANGE_REQUESTS {
        bigint id PK
        bigint mentorship_id FK "NN"
        varchar mentee_id "NN, ref. logica"
        varchar previous_mentor_id "ref. logica"
        varchar change_type "NN: mentor | schedule"
        varchar reason "NN"
        datetime created_at
      }

      VOUCHERS {
        bigint id PK
        varchar code UK "NN, VARCHAR(32): XXXX-XXXX-XXXX ou MNT-XXXXXXXX"
        enum status "NN: AVAILABLE, REDEEMED"
        varchar owner_id "mentor dono, ref. logica"
        varchar redeemed_by "mentorado, ref. logica"
        datetime redeemed_at
        datetime created_at
      }

> Linha tracejada (`||..o{`) = referência lógica entre microsserviços (sem FK física). Linha contínua (`||--o{`) = chave estrangeira real no schema `mentorship`.

---

## Dicionário de Dados

### `mentorships`
Tabela central que controla toda a máquina de estados da mentoria (`PENDING_MATCH` -> `MATCHED` -> `SCHEDULED` -> `IN_PROGRESS` -> `COMPLETED`, além de `CHANGE_REQUESTED` e `CANCELLED`).

| Coluna | Tipo | Regra e Descrição |
|---|---|---|
| `id` | `BIGINT` | PK, `AUTO_INCREMENT` |
| `mentee_id` | `VARCHAR(64)` | `NOT NULL`. Identificador do mentorado extraído do JWT (`userId` ou `sub`) |
| `mentor_id` | `VARCHAR(64)` | Pode ser `NULL` enquanto `status = PENDING_MATCH`; preenchido após retorno do `matchmaking-service` |
| `voucher_id` | `VARCHAR(64)` | Referência lógica ao voucher consumido no `admin-service` durante a solicitação |
| `status` | `VARCHAR(30)` | `NOT NULL`. Estado atual da mentoria |
| `matching_score` | `DOUBLE` | Pontuação de compatibilidade calculada pelo `matchmaking-service` |
| `mentee_feedback_submitted` | `BOOLEAN` | `NOT NULL` (default `false`). Garante que o mentorado avalie e gere voucher de recompensa apenas uma vez |
| `preferred_language` / `session_format` | `VARCHAR(32)` | Preferências do mentorado (`MentorshipPreferences` embutido) |
| `scheduled_at` | `DATETIME(6)` | Data e hora agendadas pelo mentor (`ScheduledSession` embutido) |
| `session_duration` | `INT` | Duração da sessão em minutos |
| `meeting_link` / `session_location` | `VARCHAR` | Link da reunião online ou endereço presencial |
| `session_timezone` / `confirmation_status` | `VARCHAR` | Fuso horário e status de confirmação (`pending`, `confirmed`) |
| `created_at` / `updated_at` | `DATETIME(6)` | Auditoria automática via Spring Data JPA Auditing |

### `mentorship_expertise` e `mentorship_available_times`
Tabelas auxiliares (`@ElementCollection`) vinculadas por FK a `mentorships(id)` para armazenar, respectivamente, as áreas de conhecimento desejadas e as janelas de horários disponíveis do mentorado.

### `feedbacks`
Registra as avaliações pós-sessão separadas por papel (`type`):

| Coluna | Tipo | Regra e Descrição |
|---|---|---|
| `id` | `BIGINT` | PK, `AUTO_INCREMENT` |
| `mentorship_id` | `BIGINT` | FK para `mentorships(id)`, `NOT NULL` |
| `author_id` | `VARCHAR(64)` | `NOT NULL`. ID do autor (mentor ou mentorado) |
| `type` | `VARCHAR(16)` | `NOT NULL`: `"mentor"` ou `"mentee"` |
| `session_completed` | `BOOLEAN` | Preenchido pelo mentor indicando se a sessão ocorreu |
| `rating` | `INT` | Nota geral do mentorado (`1` a `5`) |
| `feedback` | `VARCHAR(1000)` | Comentário textual da avaliação |
| `mentor_helpfulness` / `goal_achievement` | `INT` | Métricas complementares da avaliação do mentorado (`1` a `5`) |
| `created_at` | `DATETIME(6)` | Data de registro do feedback |

### `change_requests`
Mantém o histórico auditável de pedidos de alteração realizados pelo mentorado:

| Coluna | Tipo | Regra e Descrição |
|---|---|---|
| `id` | `BIGINT` | PK, `AUTO_INCREMENT` |
| `mentorship_id` | `BIGINT` | FK para `mentorships(id)`, `NOT NULL` |
| `mentee_id` | `VARCHAR(64)` | `NOT NULL`. Mentorado solicitante |
| `previous_mentor_id` | `VARCHAR(64)` | Mentor vinculado antes da solicitação |
| `change_type` | `VARCHAR(20)` | `NOT NULL`: `"mentor"` (troca de mentor -> status vira `CHANGE_REQUESTED`) ou `"schedule"` (reagendamento) |
| `reason` | `VARCHAR(500)` | `NOT NULL`. Justificativa do pedido |
| `created_at` | `DATETIME(6)` | Timestamp da solicitação |

### `vouchers`

| Coluna | Tipo | Regra e Descrição |
|---|---|---|
| `id` | `BIGINT` | PK, `AUTO_INCREMENT` |
| `code` | `VARCHAR(32)` | `NOT NULL`, `UNIQUE`. Suporta ambos os padrões: `XXXX-XXXX-XXXX` (alinhado com o grupo de `admin`) e `MNT-XXXXXXXX` (especificação do README) |
| `status` | `ENUM` | `NOT NULL`: `AVAILABLE`, `REDEEMED` |
| `owner_id` | `VARCHAR(64)` | Mentor para quem o admin liberou o voucher |
| `redeemed_by` | `VARCHAR(64)` | Mentorado que realizou o resgate |
| `redeemed_at` | `DATETIME(6)` | Data/hora do resgate atômico |
| `created_at` | `DATETIME(6)` | Data/hora de emissão |

---

## Principais Decisões Arquiteturais Implementadas

1. **Compatibilidade dupla de formatos de voucher (`VARCHAR(32)`):** O banco foi atualizado de `CHAR(14)` para `VARCHAR(32)` (eliminando padding à direita no MySQL) e a validação aceita tanto `XXXX-XXXX-XXXX` quanto `MNT-XXXXXXXX` de forma case-insensitive.
2. **Resgate atômico contra concorrência:** O resgate executa `UPDATE vouchers SET status = 'REDEEMED' ... WHERE code = :code AND status = 'AVAILABLE'`, impedindo uso duplo mesmo em requisições simultâneas.
3. **Orquestração entre microsserviços com propagação de JWT e Service Token:** Na criação da mentoria e no feedback do mentorado, o `mentorship-service` integra via HTTP (`RestClient`) com `admin-service`, `profile-service` e `matchmaking-service` (com suporte a WireMock no modo autônomo).
4. **Seed idempotente de demonstração (`DemoDataSeeder`):** Popula automaticamente vouchers e mentorias em diferentes estágios (`MATCHED`, `SCHEDULED`, `COMPLETED`) caso o banco esteja vazio.