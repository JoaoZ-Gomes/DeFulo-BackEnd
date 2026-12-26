# Relatório da refatoração do backend

Dezembro de 2026.

| Medida | Antes | Depois |
|---|---|---|
| Testes | 5 | 41 |
| Cobertura de linhas | 23,3% | 76,1% |
| Cobertura de desvios | 8,8% | 52,7% |
| Avisos de vulnerabilidade nas dependências | 101 | 1 |
| Warnings de compilação | 5 | 0 |

## Padrão aplicado

O módulo `fazenda` é a referência: `controller → service → repository`, DTOs em `record` com Bean Validation,
mapper manual, permissão conferida no service por `AuthorizationService` e erros tratados no `ErrorHandler`.

- Todos os módulos usam o mesmo tipo de mapper; o MapStruct saiu.
- Services sem interface de implementação única.
- Entidades sem `@Data`, e nenhuma entidade é devolvida pela API.
- Formatação conferida pelo Spotless no build.

## Correções

### Críticas
- O sync não conferia o dono: era possível alterar, criar e excluir registros de outros produtores.
- O pull devolvia os dados de todos os usuários.
- Qualquer pessoa logada listava, editava e excluía usuários.
- Quem se cadastrava como engenheiro ganhava acesso a todas as fazendas na hora. Agora depende de aprovação.
- A listagem de inspeções expunha hash de senha, CPF e e-mail.
- O `localId` permitia gravar arquivo fora da pasta de fotos.

### Altas
- Um item inválido desfazia o lote inteiro do sync.
- Editar com o `localId` da criação era ignorado, com resposta de sucesso.
- JSON inválido, rota inexistente e erro interno respondiam 403 sem corpo.
- Token de usuário excluído respondia 200 vazio.
- `POST /api/usuarios` sempre falhava, e não havia como criar o primeiro administrador.
- Não era possível vincular um RTV a um talhão.
- O sync perdia as pragas, a foto e a data da inspeção.
- `/api/sync/inspecoes` recusava a data no formato que o app envia.
- O token durava 5 horas em servidor UTC, em vez de 2.
- Os testes e o profile `dev` gravavam no banco do `.env`.

### Médias e baixas
- Fusos tratados no sync, e o pull passou a avisar exclusões.
- CORS por ambiente, `/api/health` público e limite de tentativas de login.
- Fotos conferidas por formato e tamanho (10 MB).
- Listagens de fazendas, talhões e eventos sem N+1.
- Índices duplicados removidos e índices que faltavam criados.
- Código morto e dependências sem uso removidos.

## Mudanças que quem consome a API percebe

| O quê | Antes | Agora |
|---|---|---|
| Sem token | 403 vazio | 401 com corpo |
| Requisição malformada | 403 vazio | 400 com corpo |
| Rota inexistente, com login | 403 vazio | 404 com corpo |
| Login de engenheiro ou RTV recém-cadastrado | 200 | 401 até ser aprovado |
| Sexta tentativa de login com senha errada | 401 | 429 |
| `/api/usuarios`, `/produtores`, `/rtvs`, `/engenheiros` | Qualquer logado | Lista só para `ADM`; cadastro só do próprio ou por `ADM` |
| `GET /api/inspecoes/por-talhao/{id}` | Entidades aninhadas | `talhaoId`, `fazendaId`, `engenheiroId` e `engenheiroNome` |
| `localId` de inspeção | Qualquer texto | UUID |
| Datas do pull | Sem fuso | UTC, com `Z` |
| `cultura` da fazenda | Obrigatória | Opcional |
| Chamadas de sites | Qualquer origem | Só as de `CORS_ORIGENS` |

Novos: `PUT /api/usuarios/{id}/aprovacao`, filtro `?status=PENDENTE` em `/api/usuarios`, itens `DELETE` no pull
e `GET /actuator/health`. Nenhuma rota foi removida ou renomeada.

## Antes de publicar

- [ ] Variáveis: `DB_*`, `API_SECURITY_TOKEN_SECRET`, `ADMIN_EMAIL`, `ADMIN_SENHA` e, se houver site, `CORS_ORIGENS`.
- [ ] `SPRING_PROFILES_ACTIVE` não contém `dev`.
- [ ] Backup do banco: a migration V10 roda na primeira subida.
- [ ] Verificação de saúde da hospedagem em `/actuator/health`.
- [ ] Pasta de `app.storage.base-path` em disco permanente.

**Voltar atrás:** a versão anterior funciona com o banco já na V10, exceto por fazendas gravadas sem cultura e por
cadastros pendentes, que ela deixaria entrar.

## Pendente

| Item | Motivo |
|---|---|
| Login do app é simulado e o motor de sync não é iniciado em nenhuma tela | Trabalho do app, fora desta refatoração |
| Excluir no app uma fazenda com talhões: o servidor recusa, mas ela some do aparelho | Precisa decidir se o app também deve recusar |
| Engenheiro vê todas as fazendas | Mantido; restringir exige criar o vínculo entre engenheiro e fazenda |
| Conflito de edição entre aparelhos: vale a última gravação | Exige versão por registro e uma regra de negócio |
| CPF validado só pelo tamanho | Passaria a recusar cadastros hoje aceitos |
| Fotos em disco local, visíveis a qualquer usuário logado que tenha o endereço | Depende da hospedagem escolhida |
| Limite de login em memória, por instância | Basta para uma instância; com várias, usar um armazenamento comum |
| Pull sem paginação | O app precisaria mudar junto |
| CVE-2026-142242 no jjwt 0.13.0 | Sem versão corrigida; afeta tokens criptografados (JWE), que a API não aceita |
