# DeFulo — Backend

API Spring Boot do sistema DeFulo. Para o contexto de negócio, veja `context.md`; para detalhes de arquitetura, `DOCUMENTACAO_BACKEND.md`.

## Configuração local

O banco de dados (Postgres/Neon) é configurado via variáveis de ambiente — não há credenciais no repositório.

```bash
docker compose up -d        # Postgres local, só para desenvolvimento
cp .env.example .env        # preencha API_SECURITY_TOKEN_SECRET
./mvnw spring-boot:run      # Windows: ./mvnw.cmd spring-boot:run
```

O `.env` é ignorado pelo git e lido automaticamente. O profile `dev` usa **sempre** o banco local do
`compose.yaml`, mesmo que `DB_URL` aponte para outro, para os dados de teste nunca irem para produção.

| Variável | Uso |
|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Postgres usado fora do profile `dev` |
| `API_SECURITY_TOKEN_SECRET` | Chave que assina o JWT, em base64 (`openssl rand -base64 48`). Obrigatória |
| `SPRING_PROFILES_ACTIVE` | `dev` liga Swagger, log de SQL, usuários de teste e o banco local. **Não definir em produção** |
| `ADMIN_EMAIL`, `ADMIN_SENHA` | Criam o primeiro administrador, se ainda não houver nenhum. Senha com 12 caracteres ou mais |
| `CORS_ORIGENS` | Sites que podem chamar a API pelo navegador, separados por vírgula. O app instalado não precisa |
| `DEV_DB_URL`, `DEV_DB_USERNAME`, `DEV_DB_PASSWORD` | Opcionais: trocam o banco do profile `dev` |

## Testes e formatação

```bash
./mvnw verify               # testes, cobertura e formatação (precisa do Docker rodando)
./mvnw spotless:apply       # corrige a formatação
```

Os testes sobem um Postgres descartável e nunca usam o banco do `.env`.
O relatório de cobertura fica em `target/site/jacoco/index.html`.

## Produção

Verificação de saúde para a hospedagem: `GET /actuator/health`. O app usa `GET /api/health`.
As datas são gravadas em UTC.

Ao subir, o Flyway aplica as migrations em `src/main/resources/db/migration` automaticamente (`spring.flyway.enabled=true`).

### Hospedagem no Render

`render.yaml` descreve o ambiente de teste, publicado a partir da `dev` quando o CI passa.

1. No Render, **New → Blueprint**, conecte o GitHub e escolha este repositório.
2. Preencha as variáveis pedidas. `DB_URL` começa com `jdbc:postgresql://` e termina com `?sslmode=require`,
   sem usuário nem senha dentro. `ADMIN_SENHA` precisa de 12 caracteres ou mais.
3. Depois do primeiro acesso como administrador, apague `ADMIN_EMAIL` e `ADMIN_SENHA` do painel.

No plano gratuito, a API hiberna após 15 minutos sem uso, o primeiro acesso seguinte demora e o disco é apagado
a cada reinício (as fotos em `storage` se perdem).

## Armazenamento de arquivos

Fotos de evidência de inspeções são salvas em disco local, no caminho definido por `app.storage.base-path`
(padrão: `./storage`, ignorado pelo git). Para múltiplas instâncias atrás de um load balancer, trocar
`FileStorageService` por um backend de objeto (S3/GCS/MinIO) mantendo a mesma assinatura.

## Branches e contribuição

`main` é produção e `dev` é integração. Veja [CONTRIBUTING.md](CONTRIBUTING.md).
