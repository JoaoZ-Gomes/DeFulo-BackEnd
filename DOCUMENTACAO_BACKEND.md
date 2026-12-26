# Documentação do Backend DeFulo

## 1. Visão Geral
Este documento descreve o estado atual do backend do projeto DeFulo e propõe as próximas implementações para evoluir a plataforma.

### 1.1 Tecnologias principais
- Java 17
- Spring Boot 4.0.11
- Spring Data JPA
- Flyway
- Spring Security + JWT
- PostgreSQL
- Springdoc OpenAPI (Swagger)

## 2. Estado atual
O backend está em um estágio inicial funcional, com os principais recursos CRUD implementados e segurança JWT básica ativada.

### 2.1 Modelo de domínio
- `Usuario` como entidade base com herança `SINGLE_TABLE` e discriminadores.
- Perfis disponíveis:
  - `ADM`
  - `GESTOR`
  - `PREFEITURA`
  - `ENGENHEIRO`
  - `RTV`
  - `PRODUTOR`
- Subclasses especializadas:
  - `Produtor`
  - `Rtv`
  - `Engenheiro`
- Recursos agrícolas:
  - `Fazenda`
  - `Talhao`
  - `EventoManejo`

### 2.2 Endpoints existentes
#### Autenticação
- `POST /api/auth/login`

#### Cadastro aberto (onboarding)
- `POST /api/produtores`
- `POST /api/rtvs`
- `POST /api/engenheiros`

- `POST /api/auth/refresh`
- `POST /api/auth/logout`

#### Sincronização
- `POST /api/sync/push`
- `GET /api/sync/pull?since=<data ISO 8601>`
- `GET /api/sync/status/{deviceId}`
- `POST /api/sync/inspecoes`
- `GET /api/inspecoes/por-talhao/{talhaoId}`

#### CRUD gerais
- `PUT /api/usuarios/{id}/aprovacao`
- `POST /api/usuarios`
- `GET /api/usuarios`
- `GET /api/usuarios/{id}`
- `PUT /api/usuarios/{id}`
- `DELETE /api/usuarios/{id}`

- `POST /api/produtores`
- `GET /api/produtores`
- `GET /api/produtores/{id}`
- `PUT /api/produtores/{id}`
- `DELETE /api/produtores/{id}`

- `POST /api/rtvs`
- `GET /api/rtvs`
- `GET /api/rtvs/{id}`
- `PUT /api/rtvs/{id}`
- `DELETE /api/rtvs/{id}`

- `POST /api/engenheiros`
- `GET /api/engenheiros`
- `GET /api/engenheiros/{id}`
- `PUT /api/engenheiros/{id}`
- `DELETE /api/engenheiros/{id}`

- `POST /api/fazendas`
- `GET /api/fazendas`
- `GET /api/fazendas/{id}`
- `GET /api/fazendas/por-produtor/{produtorId}`
- `PUT /api/fazendas/{id}`
- `DELETE /api/fazendas/{id}`

- `POST /api/talhoes`
- `GET /api/talhoes/{id}`
- `GET /api/talhoes/por-fazenda/{fazendaId}`
- `GET /api/talhoes/paginado/{fazendaId}`
- `PUT /api/talhoes/{id}`
- `DELETE /api/talhoes/{id}`

- `POST /api/eventos`
- `GET /api/eventos/{id}`
- `GET /api/eventos/por-talhao/{talhaoId}`
- `PUT /api/eventos/{id}`
- `DELETE /api/eventos/{id}`

### 2.3 Segurança
- Públicos: login, renovação de token, cadastro de produtor, RTV e engenheiro, e as rotas de saúde. O resto exige JWT.
- Engenheiro e RTV cadastrados ficam `PENDENTE` e só entram depois de um administrador aprovar.
- Permissões, em `AuthorizationService`:

| Perfil | Fazendas, talhões e eventos | Usuários |
|---|---|---|
| `ADM` | Todos | Todos |
| `GESTOR`, `PREFEITURA`, `ENGENHEIRO` | Todos | Só o próprio cadastro |
| `PRODUTOR` | Só os das próprias fazendas | Só o próprio cadastro |
| `RTV` | Só o talhão vinculado pelo administrador | Só o próprio cadastro |

- Laudos de inspeção: só o engenheiro cria, e só o responsável altera ou exclui.
- O token de acesso vale 2 horas. O `refreshToken` do login renova por 30 dias a partir do último uso e é cancelado no logout.
- O login bloqueia por 15 minutos depois de 5 senhas erradas.
- O sync usa os mesmos services do REST, com as mesmas permissões.

### 2.4 Erros
Toda resposta de erro tem `timestamp`, `status`, `erro` e `mensagem` (ou `campos`, em erro de validação).
No sync, cada item do lote traz o próprio `status` e `errorMessage`.

### 2.5 Dados de teste
No profile `dev`, `DataInitializer` cria um administrador, um produtor, uma fazenda e um talhão no banco local.

## 3. Lacunas e pontos de melhoria
As pendências técnicas estão em `RELATORIO_REFATORACAO.md`.

### 3.3 Modelagem de domínio ainda parcial
- Não há entidade `Condomínio` ou gestão macro de associações.
- Não há recursos explícitos de plano técnico, gabarito ou diagnóstico.
- O evento de manejo existe, mas ainda não há histórico de auditoria avançado ou validação de unidade/quantidade.

## 4. Roadmap de evolução
### 4.2 Médio prazo
- Adicionar entidade `Condomínio` e hierarquia macro.
- Expandir `EventoManejo` com dados técnicos e relacionamento com plano.
- Criar relatório de histórico por talhão e por produtor.

### 4.3 Longo prazo
- Adicionar refresh token e controle de sessão JWT.
- Documentar OpenAPI com exemplos para Flutter e web.
- Evoluir para dados offline robustos com controle de conflitos e reconciliação.

## 5. Observações importantes
- O backend atual já permite testes básicos de cadastro, autenticação e gestão de fazendas, talhões e eventos.
- A prioridade de evolução deve ser a segurança de acesso e a sincronização offline-first.
- O backend serve como base para conectar o app Flutter a um fluxo operacional de campo e escritório.

---

Documento gerado para a base `Backend/DeFulo-BackEnd` em 21 de maio de 2026.
