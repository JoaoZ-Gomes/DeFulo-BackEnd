# Como contribuir

## Branches

| Branch | Papel |
|---|---|
| `main` | Produção. Só recebe o que está pronto para publicar |
| `dev` | Integração. Branch padrão e alvo dos PRs do dia a dia |
| `feature/<nome>`, `fix/<nome>` | Trabalho; saem de `dev` e voltam para `dev` |
| `hotfix/<nome>` | Correção urgente; sai de `main` e volta para `main` |

`main` e `dev` não aceitam push direto nem force push: tudo entra por PR com o CI verde.

## Dia a dia

```bash
git switch dev && git pull
git switch -c feature/minha-feature
# ... commits ...
git push -u origin feature/minha-feature
gh pr create --base dev
```

Commits seguem [Conventional Commits](https://www.conventionalcommits.org/pt-br/):
`feat(escopo): ...`, `fix(escopo): ...`, `refactor`, `test`, `docs`, `chore`, `ci`.
Um PR trata de um assunto e preenche o checklist do template.

## Publicar uma versão (`dev` → `main`)

1. Confirme que `dev` está verde e testada, e que as variáveis novas já existem em produção.
2. Abra o PR: `gh pr create --base main --head dev --title "release: v1.0.0"`.
3. Faça o merge com **merge commit** (não use squash, para `dev` e `main` não divergirem).
4. Crie a tag:

```bash
git switch main && git pull
git tag -a v1.0.0 -m "v1.0.0"
git push origin v1.0.0
```

Versões seguem SemVer: correção `v1.0.1`, funcionalidade `v1.1.0`, quebra de compatibilidade `v2.0.0`.

## Hotfix

```bash
git switch main && git pull
git switch -c hotfix/descricao
# ... correção ...
git push -u origin hotfix/descricao
gh pr create --base main
```

Depois do merge, crie a tag de correção e **traga o hotfix de volta para `dev`**:

```bash
git fetch origin
git switch -c fix/sincroniza-hotfix origin/dev
git merge origin/main
git push -u origin fix/sincroniza-hotfix
gh pr create --base dev
```

## Segredos

Nunca versione `.env`, senhas ou chaves. Variável nova entra no `.env.example` só com valor de exemplo.
Se um segredo vazar, troque-o imediatamente: apagar o commit não basta.
