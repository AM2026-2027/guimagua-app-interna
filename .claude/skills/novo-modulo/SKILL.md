---
name: novo-modulo
description: Arranca a implementação de um módulo da App Guimágua (lê o card e o código, confirma o branch, propõe o plano e pára para aprovação).
argument-hint: "[modulo: auth-rbac|agenda-dia|checkin-execucao|consumiveis|finalizacao-evidencias|anomalias|vistoria-comercial] [notas opcionais]"
disable-model-invocation: true
allowed-tools: Read Grep Glob Bash(git branch --show-current) Bash(git status *) Bash(git log *) Bash(git fetch *)
---

Vamos começar a implementação de um módulo da App Guimágua.

Pedido: $ARGUMENTS

Segue as regras de `AGENTS.md`, sobretudo as secções 3 (fronteiras), 4 (modelo de dados), 6 (camadas) e 7 (modo de trabalho). **Nesta fase não cries nem edites ficheiros.**

## 1. Identificar o módulo e o grupo

- O primeiro argumento é o módulo. Aceita também os nomes em português: login → `auth-rbac`, agenda → `agenda-dia`, check-in → `checkin-execucao`, produtos/stock → `consumiveis`, fotos/fecho → `finalizacao-evidencias`, avarias → `anomalias`, vistoria → `vistoria-comercial`.
- Com base na tabela da secção 3 do `AGENTS.md`, determina o grupo, o branch, o pacote da feature e o card.
- Se o módulo estiver em falta ou for ambíguo, pergunta e pára.

## 2. Ler a documentação do módulo (só a deste módulo)

A documentação está no repositório do backoffice (`../guimagua-web-backoffice/docs/` ou no GitHub). Lê:
1. `docs/06-app-guimagua/README.md` (o que já está feito, as regras e os dados) e os protótipos em `docs/06-app-guimagua/prototipos/`, **abrindo as imagens PNG**. O card original, se for preciso, em `docs/_arquivo/trello/06-app-empresa/`.
2. Os requisitos RF/RNF do módulo em `docs/01-requisitos/requisitos.md`.
3. `docs/modelo-dados.md`, `docs/03-dados/validacoes.md` e `docs/decisoes.md`.
4. A arquitetura das apps e os diagramas de sequência e de estados em `docs/02-arquitetura/` que digam respeito ao módulo. Os diagramas de classes mobile da 1.ª fase estão em `docs/_arquivo/trello/02-arquitetura-e-dados/diagramas-classes-mobile/`. Prevalecem as decisões (ex.: Storage em vez de Google Drive, D-09).

## 3. Inspecionar o código

- `ui/navigation/`, `ui/theme/`, `ui/components/`, `core/`, `domain/model/`, `data/firestore/`.
- O pacote da feature e os repositórios que já existirem.

## 4. Confirmar o branch

Executa `git branch --show-current`, `git status --short`, `git fetch origin` e `git log --oneline origin/grupo-<a|b>..origin/main`.
- Se estiveres em `main`, `grupo-a` ou `grupo-b`, ou num branch que não seja `feat/<a|b>-<modulo>…`, avisa e indica os comandos exatos, sem os executar:
  ```
  git switch grupo-<a|b>
  git pull
  git switch -c feat/<a|b>-<modulo>
  ```
- Se o último comando listar commits, o branch do grupo está **atrasado em relação à `main`**: há um PR de sincronização por fundir (`main` → `grupo-<a|b>`), que tem de entrar antes de se começar.
- Se houver alterações por commitar, avisa antes de qualquer mudança de branch.

## 5. Apresentar o plano

Responde com estas secções, de forma curta:

1. **Resumo do módulo**: o que o técnico ou comercial consegue fazer, com referência ao card, aos protótipos e aos RF.
2. **Ficheiros por camada**: `domain/`, `data/`, `core/di/`, `ui/<feature>/` (Screen, ViewModel, UiState) e `res/values/strings.xml`. Para cada ficheiro: criar ou alterar, e a responsabilidade numa linha.
3. **Dados**: coleções lidas e escritas; campos usados (existentes no modelo vs. **campo novo — validar com a equipa web**); validações do dicionário de dados; enums e rótulos PT-PT.
4. **Firestore**: consultas (filtros, `limit`, listeners com `callbackFlow`), comportamento offline, estimativa de leituras por abertura do ecrã e **regras de segurança necessárias** (a rever por web e Android, D-13).
5. **Discrepâncias** entre protótipo, card, requisitos, diagramas e modelo de dados, com a resolução proposta.
6. **Dúvidas** sobre regras de negócio, cada uma com a tua sugestão.
7. **Ficheiros partilhados e dependências novas**: quais e porquê. Se não houver, diz explicitamente "nenhum".

## 6. Parar

Termina com: "Aguardo aprovação do plano antes de criar ou editar ficheiros." Não avances sem uma resposta explícita.
