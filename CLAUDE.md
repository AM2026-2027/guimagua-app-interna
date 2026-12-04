@AGENTS.md

# Específico do Claude Code

- **Comandos do projeto:**
  - `/novo-modulo <modulo>`: lê o card e o código, confirma o branch, apresenta o plano e pára.
  - `/fechar-modulo`: prova o trabalho (fronteiras, lint, testes, build); faz commit, push e PR para o grupo; faz merge quando houver aprovação e CI verde (nos PR do product owner basta a CI verde, D-15). Pode ser corrido de novo para ver o estado do PR.
  - `/publicar grupo-a|grupo-b`: para o responsável do grupo. Faz o PR do grupo para a `main`; os PR de sincronização dos grupos abrem-se sozinhos.
- **Pré-requisitos na máquina:**
  - JDK 21 e Android Studio (SDK da plataforma 37).
  - GitHub CLI: `winget install GitHub.cli` e depois `gh auth login`.
  - `app/google-services.json` descarregado da consola do Firebase (projeto `guimagua-app`, app Android `pt.guimagua.interna`). Não vai para o Git.
  - O caminho do projeto não pode ter acentos (o Android Gradle Plugin recusa-o no Windows). Ver o `README.md`.
- **Documentação:** está no repositório do backoffice. Lê só o card do módulo em causa (`docs/06-app-empresa/...`) e o `docs/modelo-dados.md`. Os protótipos estão como PNG nas pastas dos cards: abre-os com a ferramenta Read antes de propor a UI.
- **Comandos Gradle:** no Git Bash `./gradlew …`; no PowerShell `.\gradlew.bat …`.
- Fora das skills, não faças `git commit`, `git push`, `gh pr merge` nem acrescentes dependências sem aprovação explícita na conversa.
