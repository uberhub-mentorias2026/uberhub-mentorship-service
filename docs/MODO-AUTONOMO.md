# Modo autônomo (mentorship-service com mocks)

Objetivo: o mentorship-service roda sozinho, sem depender de profile, admin, matchmaking ou auth
das outras equipes. Os serviços externos são simulados por um servidor **WireMock** (`mock-backend`),
com as respostas descritas no README do projeto.

```
cliente -> mentorship-service -> mock-backend (WireMock: profile, admin/vouchers, matchmaking)
                  |
               MySQL
```

## Subir tudo

```bash
docker compose up -d --build
curl http://localhost:8084/actuator/health      # {"status":"UP"}
```

| Container | Porta no computador | Para quê |
|---|---|---|
| mentorship-service | 8084 | nossa API |
| mentorship-mock-backend | 8089 | mocks (painel: http://localhost:8089/__admin) |
| mentorship-mysql | 3307 | banco |

Só o banco (rodando a aplicação pela IDE): `docker compose up -d mentorship-db`.

## O que o mock responde

| Chamada | Resposta (fixa) |
|---|---|
| `GET /api/v1/profiles/mentors` | 3 mentores aprovados (`mentor-demo-1..3`) |
| `GET /api/v1/profiles/mentor/{id}` | perfil de `mentor-demo-1` |
| `GET /api/v1/admin/vouchers/mine` | 1 voucher `redeemed` |
| `POST /api/v1/admin/vouchers/{id}/consume` | voucher `used` |
| `POST /api/v1/admin/vouchers` | voucher de recompensa `active` |
| `POST /api/v1/matchmaking` | `mentor-demo-1`, score 0.82 |

Os arquivos ficam em `mocks/wiremock/mappings/`. Para mudar uma resposta, edite o JSON e rode
`docker compose restart mock-backend`. Para ver o que o nosso serviço chamou:
`http://localhost:8089/__admin/requests`.

Os formatos seguem o README; os campos podem precisar de ajuste quando o `docs/API.md` dos apps
e os contratos reais chegarem.

## Autenticação

O serviço valida o JWT (HS256, `JWT_SECRET`). O formato esperado é o do auth-service:
`sub` = e-mail, `userId` = id, `roles` = `"ROLE_MENTEE,ROLE_MENTOR"`.
Tokens de teste (Postman/Newman) com `sub` e `role` também funcionam.

## Expor com ngrok (opcional)

1. Crie uma conta no ngrok e copie o authtoken do painel.
2. Crie um arquivo `.env` na raiz (ele não vai para o Git):
   ```
   NGROK_AUTHTOKEN=seu_token
   JWT_SECRET=um-segredo-longo-e-privado-com-mais-de-32-caracteres
   ```
3. `docker compose --profile tunnel up -d --build`
4. A URL pública aparece em `docker compose logs ngrok` e no painel http://localhost:4040.

**Atenção:** o segredo padrão do JWT é público no repositório. Com o serviço exposto na internet,
quem souber esse segredo consegue forjar tokens. Sempre defina um `JWT_SECRET` próprio antes de usar o ngrok
e use o mesmo valor para gerar os tokens de teste.

Na conta gratuita, a URL pode mudar a cada reinício (verifique no painel do ngrok se há domínio fixo disponível).
