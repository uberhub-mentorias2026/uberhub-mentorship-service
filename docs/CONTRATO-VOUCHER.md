# Contrato da API de Vouchers (`mentorship-service`)

**Base URL:** `http://localhost:8084/api/v1/vouchers`  
**Autenticação:** `Authorization: Bearer <JWT>` (exceto endpoints públicos de validação).

---

## Formatos de Código Suportados

Para garantir compatibilidade entre a documentação original da disciplina e o alinhamento feito com a equipe do `admin-service`, o `mentorship-service` suporta **dois formatos de código** (armazenados em `VARCHAR(32)` e normalizados para maiúsculas sem espaços):

1. **`XXXX-XXXX-XXXX`** (14 caracteres com hífens — padrão gerado localmente e alinhado com a equipe de `admin`).
2. **`MNT-XXXXXXXX`** (12 caracteres com prefixo `MNT-` — padrão especificado no README do projeto).

---

## Formato Padrão de Erro

    {
      "timestamp": "2026-12-02T20:00:00Z",
      "status": 409,
      "error": "Conflict",
      "message": "Voucher já foi utilizado",
      "details": []
    }

---

## Endpoints

### 1. Gerar Vouchers (`ADMIN`)
* **Rotas:** `POST /api/v1/vouchers` ou `POST /api/v1/vouchers/generate`
* **Role exigida:** `ROLE_ADMIN`

**Request:**

    {
      "quantity": 2,
      "ownerId": "mentor-demo-1"
    }

**Response `201 Created`:**

    [
      {
        "id": 1,
        "code": "K7M2-9QXA-4HTB",
        "status": "AVAILABLE",
        "createdAt": "2026-12-02T20:00:00Z",
        "redeemedAt": null
      }
    ]

---

### 2. Listar Vouchers do Mentor (`MENTOR`)
* **Rota:** `GET /api/v1/vouchers/mentor`
* **Role exigida:** `ROLE_MENTOR` (identificador extraído do token JWT)

**Response `200 OK`:** Lista de vouchers vinculados ao mentor autenticado (`AVAILABLE` e `REDEEMED`), ordenados do mais recente para o mais antigo.

---

### 3. Validar Voucher (`Público`)
* **Rotas:** `GET /api/v1/vouchers/{code}/validate` ou `GET /api/v1/vouchers/validate/{code}`
* **Autenticação:** Não exigida (público). Aceita tanto `XXXX-XXXX-XXXX` quanto `MNT-XXXXXXXX`.

**Response `200 OK`:**

    {
      "code": "DEMO-0001-AAAA",
      "valid": true,
      "status": "AVAILABLE"
    }

---

### 4. Resgatar Voucher (`MENTEE`)
* **Rota:** `POST /api/v1/vouchers/redeem`
* **Role exigida:** `ROLE_MENTEE` (identificador extraído do token JWT)

**Request (aceita ambos os formatos):**

    { "code": "DEMO-0001-AAAA" }

ou

    { "code": "MNT-DEMO0002" }

**Response `200 OK`:**

    {
      "id": 1,
      "code": "DEMO-0001-AAAA",
      "status": "REDEEMED",
      "createdAt": "2026-12-02T20:00:00Z",
      "redeemedAt": "2026-12-02T20:05:00Z"
    }

**Códigos de erro:** `400` (formato inválido), `401` (sem token), `403` (sem permissão), `404` (código inexistente), `409` (voucher já utilizado).