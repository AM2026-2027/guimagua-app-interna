# Guimágua Smart Pool — App Guimágua (Android): regras de engenharia

Regras para qualquer agente de IA (Claude Code, Gemini, outros) e para qualquer pessoa que trabalhe neste repositório.
Atua como Engenheiro Android Sénior. Em caso de conflito entre este ficheiro e outro documento, este ficheiro prevalece; se o conflito for relevante, pára e pergunta.

## 1. Contexto do produto

- **Guimágua**: empresa de construção, remodelação e manutenção de piscinas.
- **Esta app (App Guimágua)** é a app da equipa interna, com dois perfis: **técnico** (agenda do dia, check-in, checklist, leituras, consumíveis, fotografias, anomalias) e **comercial** (visitas de vistoria e levantamento para orçamento).
- **Ecossistema**: Backoffice Web (só `admin`), **App Cliente** (outro repositório) e esta app. Todos partilham o **mesmo projeto Firebase** (`guimagua-app`: Auth, Cloud Firestore e Storage).
- **A documentação vive no repositório do backoffice** ([`AM2026-2027/guimagua-web-backoffice`](https://github.com/AM2026-2027/guimagua-web-backoffice), pasta `docs/`). Quando os dois repositórios estão lado a lado na mesma pasta, o caminho local é `../guimagua-web-backoffice/docs/`.
  - `docs/modelo-dados.md`: modelo de dados oficial (coleções e campos);
  - `docs/decisoes.md`: decisões tomadas (D-xx);
  - `docs/06-app-guimagua/`: ecrãs, regras, dados, testes e limitações desta app; protótipos em `docs/06-app-guimagua/prototipos/`;
  - `docs/01-requisitos/requisitos.md`: requisitos RF-TEC, RF-COM e RNF com o estado e a evidência;
  - `docs/02-arquitetura/`: arquitetura das apps, diagramas de sequência e de estados;
  - `docs/03-dados/`: regras de validação, regras de segurança, índices;
  - `docs/09-testes/teste-final.md` e `docs/10-manuais/` (técnico e comercial);
  - o material original do Trello (cards, diagramas de classes mobile) está em `docs/_arquivo/trello/`.
- **Precedência:** `AGENTS.md` > `docs/decisoes.md` > `docs/modelo-dados.md` > cards do Trello, protótipos e diagramas. Os cards e diagramas são anteriores às decisões; quando as contradizem, prevalece a decisão. Exemplos: Google Drive → Firebase Storage (D-09); Custom Claims → `users/{uid}.role` (D-18); push FCM → notificações locais (D-17).

## 2. O que já existe na `main` (ler antes de propor)

- Projeto Gradle com catálogo de versões em `gradle/libs.versions.toml`; módulo único `:app`; package `pt.guimagua.interna`; `minSdk` 26, `targetSdk` 37.
- `GuimaguaApp` (`@HiltAndroidApp`) e `MainActivity` (`@AndroidEntryPoint`).
- `core/di/FirebaseModule.kt`: fornece `FirebaseAuth`, `FirebaseFirestore` (cache persistente para o modo offline, RNF-TEC01) e `FirebaseStorage`.
- `core/time/LisbonTime.kt`: datas em `Europe/Lisbon` e formatação PT-PT.
- `domain/model/`: modelos do domínio e enums (`UserRole`, `AppointmentStatus`, `ServiceType`) com conversão de e para os valores do Firestore.
- `data/firestore/`: DTOs com `@PropertyName` em `snake_case` e mapeamento para o domínio.
- `ui/`: tema Guimágua e navegação (`login` → `change_password` → `home/{role}`). A aba inicial depende do perfil: "Serviços do dia" (técnico) ou "Vistorias" (comercial), mais "Perfil".
- **Funcionalidades implementadas** (descritas em `docs/06-app-guimagua/README.md`): login com username e primeiro acesso (`ui/auth/`); agenda do dia (`ui/agenda/`); intervenção completa: check-in, checklist, leituras com comparação ao sensor, notas, produtos, fotografias, anomalias, diagnóstico e orçamento, assinatura e fecho atómico (`ui/intervention/`); vistoria comercial com simulação por IA (`ui/survey/`); perfil (`ui/profile/`). Regras em `domain/` (`ClosureRules`, `ReadingRules`, `SensorCheckRules`, `AnomalyRules`, `DiagnosisRules`, `PhotoRules`, `SurveyRules`), com 172 testes unitários.
- `scripts/check-layers.sh`: verificação das fronteiras entre camadas (corre também no CI).

## 3. Grupos, branches e fronteiras

Os cards da App Guimágua pertencem ao **Grupo B** (cards #109–#111). O product owner pode atribuir módulos ao Grupo A; nesse caso, usa-se `feat/a-*` e o branch `grupo-a`.

| Módulo | Card | Branch | Pacote da feature |
|---|---|---|---|
| auth-rbac | #110 | `feat/b-auth-rbac` | `ui/auth/`, `data/auth/` |
| agenda-dia | #98 | `feat/b-agenda-dia` | `ui/agenda/` |
| checkin-execucao | #99 | `feat/b-checkin-execucao` | `ui/intervention/` |
| consumiveis | #100 | `feat/b-consumiveis` | `ui/intervention/` |
| finalizacao-evidencias | #101, #111 | `feat/b-finalizacao-evidencias` | `ui/intervention/` |
| anomalias | RF-TEC04 | `feat/b-anomalias` | `ui/intervention/` |
| vistoria-comercial | RF-COM01–03 | `feat/b-vistoria-comercial` | `ui/survey/` |

**Fluxo Git:** `feat/<a|b>-<modulo>` → PR para `grupo-<a|b>` → PR de `grupo-<a|b>` para `main`.

- **Nunca trabalhar diretamente** em `main`, `grupo-a` ou `grupo-b`, nem fazer push para esses branches; só entram alterações por PR. As rulesets do GitHub exigem PR e o check `lint-build`.
- **Criar um branch de funcionalidade** a partir do branch do grupo atualizado: `git switch grupo-b` → `git pull` → `git switch -c feat/b-<modulo>`. Um módulo por PR; branches curtos.
- **Sincronização:** cada merge na `main` abre automaticamente os PR `main` → `grupo-a` e `main` → `grupo-b` (`.github/workflows/sync_groups.yml`). Antes de começar uma feature, confirmar com `git log --oneline origin/grupo-b..origin/main` que o grupo não está atrasado.
- **Alterações a ficheiros partilhados:** branch `chore/<descricao>` a partir da `main`, PR direto para a `main`.
- **CI** (`.github/workflows/ci.yml`, job `lint-build`): fronteiras de camadas, Android lint, testes unitários e `assembleDebug`. Só se faz merge com a CI verde.
- **Ficheiros partilhados (não alterar sem autorização explícita):**
  - código: `GuimaguaApp.kt`, `MainActivity.kt`, `core/*`, `domain/model/*`, `data/firestore/*`, `ui/theme/*`, `ui/navigation/*`, `ui/components/*`;
  - configuração: `build.gradle.kts`, `app/build.gradle.kts`, `settings.gradle.kts`, `gradle/*`, `gradle.properties`, `.gitattributes`, `.github/*`, `scripts/*`;
  - agentes: `AGENTS.md`, `CLAUDE.md`, `.claude/*`.

  Se a tarefa exigir uma dependência nova ou alterar um ficheiro partilhado: **pára e justifica antes de mexer**.

## 4. Modelo de dados

- A fonte de verdade é `docs/modelo-dados.md` do backoffice: `users`, `clients`, `pools`, `services`, `consumables`, `stock_movements`, `appointments`, `tickets`, `pool_readings`, `pool_telemetry` e `settings`.
- Campos em inglês `snake_case` no Firestore e `camelCase` no Kotlin, ligados com `@get:PropertyName` / `@set:PropertyName` nos DTOs de `data/firestore/`.
- Campos novos só podem ser **acrescentados** (nunca renomear nem remover) e têm de aparecer no plano marcados como "campo novo — validar com a equipa web".
- **Enums** em minúsculas `snake_case` no Firestore (D-07); o domínio usa `enum class` com `firestoreValue` e `fromFirestore(...)`. Valores desconhecidos não podem rebentar a app.
- Timestamps de auditoria (`created_at`, `updated_at`) com `FieldValue.serverTimestamp()`.
- **Ficheiros** só no Firebase Storage, nos caminhos da D-09 (`appointments/{id}/photos/…`, `appointments/{id}/survey/…`); o Firestore guarda caminhos, não URLs. Fotografias comprimidas no dispositivo até 1,5 MB antes do upload (RNF-COM01).
- **Fecho da intervenção** (abate de stock, leituras e estado) numa única `WriteBatch` ou transação (RNF-TEC02, D-10).

## 5. Restrições que não mudam

1. **Stack fechada** (versões em `gradle/libs.versions.toml`): Kotlin, Jetpack Compose com Material 3, Navigation Compose, ViewModel + `StateFlow`, Hilt (KSP), coroutines, Firebase BoM (Auth, Firestore, Storage, Crashlytics). JDK 21. Qualquer dependência nova tem de ser justificada antes.
2. **Quotas gratuitas do Firebase** e **sem Cloud Functions** (D-14):
   - consultas sempre filtradas (`whereEqualTo("tech_id", uid)`, intervalo de datas do dia) e com `limit` quando a lista cresce;
   - listas pequenas (`services`, `consumables` ativos) lidas uma vez por sessão;
   - `addSnapshotListener` só com `callbackFlow` + `awaitClose { registration.remove() }`.
3. **Offline (RNF-TEC01):** a cache persistente do Firestore está ativa; as escritas não esperam pela rede para atualizar a UI. A UI mostra quando está sem ligação.
4. **Datas:** fuso `Europe/Lisbon` e formatação PT-PT, sempre através de `core/time/LisbonTime.kt`.
5. **Idioma:** código 100% em inglês. Comentários em PT-PT a explicar regras de negócio e validações. Interface em PT-PT, com textos em `res/values/strings.xml` (nunca strings soltas nos `@Composable`) e acessível (`contentDescription`, alvos de toque ≥ 48 dp, contraste adequado).
6. **Segurança e contas:**
   - Nunca pedir para colar chaves, tokens ou passwords no chat. O `google-services.json` e o `local.properties` não vão para o Git.
   - Só entram contas com `role` `technician` ou `commercial` e `is_active: true` (D-18). O perfil vem de `users/{uid}.role`, nunca de Custom Claims.
   - **Login com `username` (D-16):** o técnico escreve só o `username`; a app monta o email `<local>+<username>@<domínio>` a partir da mesma base que o backoffice usa (`VITE_STAFF_EMAIL_BASE`). Se `must_change_password` for `true`, a app obriga a escolher uma palavra-passe nova e põe o campo a `false`.
   - As contas da equipa são criadas só no backoffice (D-08); a app nunca cria contas.
   - Nunca publicar regras do Firestore ou do Storage (D-13); as regras novas que a app precise entram no plano do módulo.
7. **Notificações:** só **locais** (D-17), sem FCM. A permissão `POST_NOTIFICATIONS` e o canal entram no primeiro módulo que precisar deles.
8. **Identidade visual:** cores da D-03 em `ui/theme/Color.kt` (primária `#0B4F6C`, primária escura `#083B51`, fundo `#F4F7F9`); usar `MaterialTheme.colorScheme`, nunca cores soltas nos ecrãs. Seguir os protótipos de `docs/06-app-guimagua/prototipos/`.

## 6. Arquitetura em camadas

Fluxo unidirecional obrigatório: `ui (Composable)` → `ViewModel` → `Repository (interface no domain)` → `data (implementação)` → Firebase.

- **`domain/`**: Kotlin puro (sem Android nem Firebase). Modelos, enums, interfaces dos repositórios e regras de negócio puras (validações, cálculos).
- **`data/`**: única camada (com `core/di/`) que importa `com.google.firebase`. DTOs, mapeamento DTO ↔ domínio e implementações dos repositórios. Devolve `Result<T>` ou `Flow<T>`, nunca tipos do Firebase.
- **`core/di/`**: módulos Hilt que ligam interfaces a implementações e fornecem as instâncias do Firebase.
- **`ui/<feature>/`**: `XxxScreen.kt` (Composable sem estado: recebe `uiState` e callbacks), `XxxViewModel.kt` (`@HiltViewModel`, expõe `StateFlow<XxxUiState>`) e `XxxUiState.kt` (`data class` imutável). Proibido importar `data/` ou `com.google.firebase` na UI.
  - Estado atualizado com `_uiState.update { it.copy(...) }`; listas imutáveis (`List`, nunca `MutableList` no estado).
  - Formulários: validação no ViewModel com mensagens PT-PT; em caso de falha, os dados preenchidos não se perdem (RNF-GLB03); botão desativado enquanto submete.
  - Estado derivado (filtros, contadores) calculado a partir do estado, não duplicado.
- `scripts/check-layers.sh` falha se houver imports do Firebase fora de `data/` e `core/di/`, ou imports de `data/` na `ui/`.

## 7. Modo de trabalho: Planear → Aprovar → Executar → Provar

1. **Planear (sem escrever código):**
   - Ler `docs/06-app-guimagua/README.md` (o que já está feito), o modelo de dados e o código existente; o card original, se for preciso, em `docs/_arquivo/trello/06-app-empresa/`.
   - Confirmar o branch (`git branch --show-current`) e avisar se for `main`, `grupo-a` ou `grupo-b`.
   - Apresentar um plano curto: ficheiros por camada; coleções e campos (existentes vs. novos); consultas ao Firestore e regras de segurança necessárias; dúvidas, cada uma com uma proposta.
   - **Parar e esperar aprovação** antes de editar, acrescentar dependências ou fazer commits.
2. **Executar:** só o módulo aprovado.
3. **Provar (nunca dizer apenas "funciona"):** correr `bash scripts/check-layers.sh` e `./gradlew lint testDebugUnitTest assembleDebug` (no Windows: `.\gradlew.bat …`) e mostrar o resultado real.
4. **Guia de teste:** passos concretos no emulador ou no telemóvel e o que confirmar na consola do Firestore.
5. **Entregar:** só depois da prova e com confirmação explícita em cada passo.
   - **Módulo:** commit → push do `feat/*` → PR para `grupo-<a|b>` → merge (squash) com CI verde e pelo menos uma aprovação de alguém que não seja o autor.
   - **Promoção:** PR `grupo-<a|b>` → `main` (merge commit) com CI verde.
   - **Exceção (D-15):** os PR do product owner (`ldcc9298-arch`) não precisam de aprovação de outra pessoa; continuam a exigir CI verde e ausência de conflitos.
6. **Sessões longas:** resumir o estado (feito / falta / decisões) para se poder retomar numa sessão nova.

## 8. Definição de "feito" (cada módulo/PR)

- Branch `feat/<a|b>-*` criado a partir do grupo atualizado.
- CI verde no PR.
- Camadas respeitadas (`scripts/check-layers.sh` sem erros).
- Coleções e campos conforme `docs/modelo-dados.md`; campos novos listados na descrição do PR.
- Código em inglês, comentários e UI em PT-PT, tema Guimágua.
- Lint sem erros e sem avisos novos nos ficheiros tocados; testes unitários para a lógica pura (validações, mapeamentos, cálculos).
- Fluxo principal testado num dispositivo ou emulador contra o Firebase real.
- Sem `google-services.json`, `local.properties` nem alterações não autorizadas a ficheiros partilhados no diff.
