---
name: publicar
description: Promove o branch de um grupo (grupo-a ou grupo-b) para a main da App Guimágua e acompanha os PR de sincronização dos grupos.
argument-hint: "[grupo-a|grupo-b]"
disable-model-invocation: true
allowed-tools: Read Grep Glob Bash(git branch --show-current) Bash(git status *) Bash(git diff *) Bash(git log *) Bash(git fetch *) Bash(gh auth status) Bash(gh pr view *) Bash(gh pr list *) Bash(gh pr checks *)
---

Vamos levar o trabalho do **$ARGUMENTS** para a `main`. Esta skill é para o responsável do grupo.

Regras:
- Mostra sempre o output real.
- **Pede confirmação explícita antes de cada passo que muda alguma coisa** (criar ou fazer merge de PR).
- Nunca faças push direto para `main`/`grupo-*`, nunca uses `--admin`, `--force` nem `--delete-branch` nesta skill (os branches de grupo são permanentes).
- A app não tem deploy: a distribuição de APKs fica fora desta skill.

## 0. Pré-requisitos

- O argumento tem de ser `grupo-a` ou `grupo-b`. Se faltar, pergunta.
- `gh auth status` tem de estar OK; se não, indica `winget install GitHub.cli` e `gh auth login`, e pára.

## 1. O que vai ser promovido

- `git fetch origin --prune`.
- `git log --oneline origin/main..origin/$ARGUMENTS`: se estiver vazio, não há nada para promover; termina.
- Mostra a lista de commits/PR que vão entrar na `main`.

## 2. PR do grupo para a main

- `gh pr list --base main --head $ARGUMENTS --state open --json number,url`. Se não houver PR, cria-o (com confirmação): `gh pr create --base main --head $ARGUMENTS --title "release($ARGUMENTS): <resumo>" --body "<lista dos PR incluídos>"`.
- `gh pr checks <n>`: 0 = verde, 8 = a correr, outro = falhou.
- `gh pr view <n> --json author,reviews,mergeable,url`: tem de haver **pelo menos uma review `APPROVED` de alguém que não seja o autor**. Exceção (D-15): se o autor do PR for o product owner (`ldcc9298-arch`), não é precisa aprovação.
- Se faltar CI ou aprovação: diz o que falta e termina.
- Com tudo verde, e após confirmação: `gh pr merge <n> --merge` (merge commit, para manter o histórico do grupo).

## 3. Sincronização dos grupos

O merge na `main` dispara `.github/workflows/sync_groups.yml`, que abre os PR `main` → `grupo-a` e `main` → `grupo-b`.
- `gh pr list --head main --state open --json number,baseRefName,url`: mostra os PR de sync.
- Estes PR só trazem código já aprovado na `main`: podem ser fundidos **sem nova revisão**, com CI verde e sem conflitos: `gh pr merge <n> --merge`, com confirmação.
- Se o workflow falhar (por exemplo, sem o secret `SYNC_PR_TOKEN`), explica e indica como o correr à mão: `gh workflow run sync_groups.yml`.
- Se houver conflitos, pára e explica: resolve-os o responsável desse grupo.

## 4. Resumo

Indica os PR fundidos e os grupos sincronizados. Lembra os colegas de fazerem `git pull` no branch do seu grupo.
