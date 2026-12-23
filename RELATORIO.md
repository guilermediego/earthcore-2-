# Relatório: prevenção e detecção de erros

## Verificações configuradas
| Momento | O que faz |
|---|---|
| SessionStart | Registra o estado inicial do código |
| PreToolUse | Protege material recuperado; bloqueia versões erradas, imports de Forge/Fabric, `new ResourceLocation(`, comandos git destrutivos; pede confirmação para build/CI/hooks; lista arquivos que usam a classe |
| PostToolUse | JSON, UTF-8, pastas da 1.21, referências de modelos/texturas, paridade en_us/pt_br |
| Stop | `check.py` e, se `src/` ou Gradle mudaram, `gradle build` (até 3 bloqueios, depois avisa NÃO VERIFICADO) |
| GitHub Actions | `checks`, `build` (Java 21, Gradle 8.14.3) e `required` |

`defaultMode: plan` faz cada sessão começar em Plan Mode (hooks não conseguem medir complexidade).

## Resultados dos testes
- `check.py` no projeto atual: 0 erros.
- Testes unitários: 3 aprovados.
- Simulação dos hooks (JSON no stdin): versão errada, JSON quebrado, textura ausente e arquivo recuperado alterado foram detectados.
- Stop com Gradle real: bloqueou corretamente. O caminho de sucesso foi testado só com um substituto (`/bin/true`).
- Workflow: aprovado no actionlint 1.7.7. **Não foi executado no GitHub.**
- Hooks **não foram executados dentro do Claude Code**.

## Resultado da compilação: FALHOU (não verificada)
`build.gradle` linha 3: plugin `net.neoforged.moddev:2.0.141` não encontrado, porque o ambiente de teste não acessa maven.neoforged.net.

## Correções necessárias
1. Rodar o build com acesso à internet (Actions ou computador) e corrigir os erros do compilador que aparecerem.
2. No GitHub, proteger a branch `main`: exigir Pull Request e o status `required`, sem bypass.

## Limites
- O projeto não tem testes Java; `gradle build` não testa o comportamento em jogo.
- Compatibilidade de API só é comprovada pelo compilador; as regras de texto cobrem poucos casos.
- O filtro de comandos Bash é heurístico; o manifesto `tools/protected.sha256` é a segunda barreira. Revise PRs que alterem `tools/`, `.claude/` ou `.github/`.
- Requer `python3` no PATH (no Windows, ajuste o comando em `.claude/settings.json`). `onFailure` exige Claude Code 2.1.295+.
- No computador, o Stop precisa do Gradle 8.14.3 no PATH ou em `EARTHCORE_GRADLE`.

## Arquivos
Novos: `.claude/settings.json`, `CLAUDE.md`, `RELATORIO.md`, `tools/{check.py,hooks.py,test_checks.py,protected.sha256}`.
Alterados: `.github/workflows/build.yml`, `.gitignore`. Código em `src/`: sem alteração.

## Correção de bugs (23/12/2026): implementada, NÃO verificada
`CI=true gradle build --no-daemon`: **BUILD FAILED** (plugin `net.neoforged.moddev:2.0.141` não encontrado no ambiente usado). Nenhum JAR.
`tools/check.py`: 0 erros. 3 testes (cobrem as ferramentas de verificação, não o jogo): aprovados.

| Bug | Mudança | Arquivos | Testar no jogo |
|---|---|---|---|
| Synthesizer | Dimensão sem tabela própria não herda o Overworld; Vibranium passou do End para o Nether; origem dos minérios Allthemodium respeitada | OreCatalog.java, ore_synth_nether.json, ore_synth_end.json | Cada dimensão, inclusive Earth Core (deve mostrar "Sem minérios") |
| Portão | Reutiliza portão num raio de 4 blocos; avisa se obstruído | CoreDimension.java, lang en_us e pt_br | Várias idas e voltas |
| Loot Extractor | Bloqueia ferramentas (inclui espadas, arcos, escudos), armaduras, discos, livros encantados; maçãs douradas mantidas em 10% | LootExtractorBlockEntity.java | Modos baú e estrutura |
| Abas do Criativo | Não implementado (falta definir quais itens) | nenhum | |

Observações: portões já duplicados não são removidos; itens já armazenados nas máquinas são preservados.
Para outra dimensão produzir minérios: `data/earthcore/loot_table/machines/ore_synth/<namespace>/<dimensão>.json`.

## Gerador do Núcleo sem FE (23/12/2026): NÃO verificado em jogo
Removido o envio de FE; produção de fragmentos inalterada. Build falhou (plugin do NeoForge inacessível). Minério de Meteorito: pendente de definições.

## Minério de Meteorito (23/12/2026): implementado, NÃO verificado
12000 ticks por ciclo; AE2 (pedra celeste, Certus) e SCC (somente scc:star_shard); upgrades Velocidade, Produção e Paralelo. Não testado em jogo nem com os mods. Build falhou (plugin do NeoForge inacessível).

## Ore Synthesizer: origem por dimensão (23/12/2026), NÃO verificado em jogo
Origem: tags earthcore:synth/*, depois a geração de mundo registrada, depois c:ores_in_ground/*. Minério sem nenhuma dessas informações segue a tabela da dimensão. Itens já armazenados ou em produção são preservados.

## Aba Criativa Earth Core (23/12/2026), NÃO verificada em jogo
ModCreativeTabs.java; as entradas nas abas do jogo base foram mantidas.
