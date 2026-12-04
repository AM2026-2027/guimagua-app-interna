## Resumo
<!-- O que muda e porquê. -->

**Módulo / grupo:** <!-- ex.: agenda-dia / Grupo B -->
**PR para:** <!-- grupo-a | grupo-b | main (só chore/ ou grupo → main) -->

## Ecrãs, requisitos e cards cobertos
<!-- ex.: Agenda do Dia (#98) · RF-TEC01 -->

## Dados (Firestore e Storage)
<!-- Coleções lidas/escritas e consultas. Destacar os campos NOVOS que não estão em docs/modelo-dados.md (validar com a equipa web) e as regras de segurança necessárias. -->

## Como testar
1.

## Definição de feito
- [ ] O branch **base (destino)** no topo deste PR está definido para `grupo-a` ou `grupo-b` (e não `main`)
- [ ] Branch `feat/a-*` / `feat/b-*` criado a partir do branch do grupo atualizado com a `main`
- [ ] Camadas respeitadas (`bash scripts/check-layers.sh` sem erros)
- [ ] Coleções e campos conforme `docs/modelo-dados.md` (campos novos listados acima)
- [ ] Código em inglês, comentários e UI em PT-PT, tema Guimágua
- [ ] `./gradlew lint testDebugUnitTest assembleDebug` sem erros (CI verde)
- [ ] Fluxo principal testado num dispositivo ou emulador contra o Firebase real
- [ ] Sem `google-services.json`, `local.properties` nem alterações não autorizadas a ficheiros partilhados
