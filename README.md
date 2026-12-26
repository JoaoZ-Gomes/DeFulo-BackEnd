# DeFulo — Backend

API Spring Boot do sistema DeFulo. Para o contexto de negócio, veja `context.md`; para detalhes de arquitetura, `DOCUMENTACAO_BACKEND.md`.

## Configuração local

O banco de dados (Postgres/Neon) é configurado via variáveis de ambiente — não há credenciais no repositório.

Copie o modelo, preencha e rode (o `.env` é ignorado pelo git e lido automaticamente):

```bash
cp .env.example .env
./mvnw spring-boot:run      # Windows: ./mvnw.cmd spring-boot:run
```

| Variável | Uso |
|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Conexão com o Postgres |
| `API_SECURITY_TOKEN_SECRET` | Chave que assina o JWT, em base64 (`openssl rand -base64 48`). Obrigatória: sem ela a API não sobe |
| `SPRING_PROFILES_ACTIVE` | `dev` liga Swagger, log de SQL e usuários de teste. **Não definir como `dev` em produção** |

Use banco, senha e chave JWT diferentes em desenvolvimento e produção. Os testes (`./mvnw verify`)
também precisam dessas variáveis e **gravam no banco configurado**: nunca aponte para o de produção.

Ao subir, o Flyway aplica as migrations em `src/main/resources/db/migration` automaticamente (`spring.flyway.enabled=true`).

## Armazenamento de arquivos

Fotos de evidência de inspeções são salvas em disco local, no caminho definido por `app.storage.base-path`
(padrão: `./storage`, ignorado pelo git). Para múltiplas instâncias atrás de um load balancer, trocar
`FileStorageService` por um backend de objeto (S3/GCS/MinIO) mantendo a mesma assinatura.

## Branches e contribuição

`main` é produção e `dev` é integração. Veja [CONTRIBUTING.md](CONTRIBUTING.md).
