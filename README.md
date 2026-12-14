# guimagua-app-interna

App Guimágua: app Android da equipa técnica e comercial da Guimágua.

- **Técnico:** agenda do dia, check-in, checklist, leituras da água com comparação ao sensor, produtos aplicados, fotografias, assinatura do cliente, anomalias, diagnóstico de avarias com orçamento e fecho atómico; funciona sem rede.
- **Comercial:** vistorias com tipo de projeto, foto do local, medidas e simulação da piscina por IA (Firebase AI Logic).

As regras de engenharia estão no [`AGENTS.md`](AGENTS.md). A documentação do projeto está no repositório do backoffice: [`docs/`](https://github.com/AM2026-2027/guimagua-web-backoffice/tree/main/docs). Desta app: [`docs/06-app-guimagua/`](https://github.com/AM2026-2027/guimagua-web-backoffice/tree/main/docs/06-app-guimagua) (ecrãs, regras, dados, testes), manuais do [técnico](https://github.com/AM2026-2027/guimagua-web-backoffice/blob/main/docs/10-manuais/tecnico.md) e do [comercial](https://github.com/AM2026-2027/guimagua-web-backoffice/blob/main/docs/10-manuais/comercial.md), e o [guião do teste final](https://github.com/AM2026-2027/guimagua-web-backoffice/blob/main/docs/09-testes/teste-final.md).

## Stack

Kotlin, Jetpack Compose (Material 3), Navigation Compose, ViewModel + StateFlow, Hilt e Firebase (Auth, Firestore com cache offline, Storage, AI Logic e Crashlytics). `minSdk` 26, `targetSdk` 37.

## Preparar o ambiente

1. **JDK 21** e **Android Studio** com o SDK da plataforma 37.
2. **Clonar num caminho sem acentos nem espaços**, por exemplo `C:\dev\guimagua\guimagua-app-interna`. No Windows, o Android Gradle Plugin recusa caminhos com caracteres não ASCII (como `Guimágua`). Se não puderes mudar de pasta, acrescenta `android.overridePathCheck=true` ao `gradle.properties` **do teu utilizador** (`%USERPROFILE%\.gradle\gradle.properties`), nunca ao do projeto.
3. **`google-services.json`:** na [consola do Firebase](https://console.firebase.google.com/), projeto `guimagua-app` → Definições do projeto → as tuas apps → app Android `pt.guimagua.interna` → descarregar o ficheiro para `app/google-services.json`. O ficheiro está no `.gitignore` e não vai para o Git.
4. **Base de email da equipa (D-16):** acrescentar ao `local.properties` a linha `staffEmailBase=…`, com o **mesmo valor** do `VITE_STAFF_EMAIL_BASE` do backoffice (está no `.env.local` dele). O técnico entra só com o `username` e a app monta o email da conta a partir desta base; sem ela, o login mostra "Falta configurar a base de email da equipa". O `local.properties` não vai para o Git. Depois de a acrescentar ou mudar, sincronizar o Gradle e voltar a compilar.
5. Abrir a pasta no Android Studio e esperar pela sincronização do Gradle.

## Regras do Firestore

O primeiro acesso e a reposição da palavra-passe (D-16) só terminam se as regras deixarem o próprio utilizador pôr `must_change_password` a `false` no seu `users/{uid}` (e mexer só nesse campo e no `updated_at`). Sem essa regra, a palavra-passe muda no Firebase Auth, mas a app volta a pedir uma nova em cada login e mostra "Sem permissão para aceder ao perfil da conta".

## Comandos

| O quê | Git Bash | PowerShell |
|---|---|---|
| Fronteiras entre camadas | `bash scripts/check-layers.sh` | `bash scripts/check-layers.sh` |
| Lint, testes e build | `./gradlew lint testDebugUnitTest assembleDebug` | `.\gradlew.bat lint testDebugUnitTest assembleDebug` |
| Instalar no telemóvel ou emulador | `./gradlew installDebug` | `.\gradlew.bat installDebug` |

## Branches e CI

- Fluxo: `feat/<a|b>-<modulo>` → PR para `grupo-<a|b>` → PR para `main`. Ninguém faz push direto para `main`, `grupo-a` ou `grupo-b`.
- Cada PR corre o job `lint-build` (fronteiras, lint, testes unitários e `assembleDebug`). No CI, o `google-services.json` vem do secret `GOOGLE_SERVICES_JSON`; sem o secret, é usado um ficheiro fictício que só serve para compilar.
- Cada merge na `main` abre automaticamente os PR de sincronização para `grupo-a` e `grupo-b`.
