# Chromix — Contexto do projeto

Jogo Android nativo de puzzle "Ball Sort": mover bolinhas coloridas entre frascos até cada frasco ter uma cor só. App pessoal, local, offline. Sem backend, sem anúncios, sem contas, sem música de fundo. O botão de atualização consulta o GitHub sob demanda.

## Regras de workflow (Git)

- **Fluxo de features** (mesmo padrão dos outros apps):
  1. Criar branch `feature/<nome-kebab-case>` a partir da `dev` atualizada.
  2. Commits pequenos e separados por mudança lógica dentro da feature.
  3. Ao finalizar a feature: abrir PR para a `dev` e fazer merge.
  4. `dev` → `main` só por PR de release, aberto manualmente quando fizer sentido.
- **Dependabot**: atualiza dependências Gradle toda segunda às 08:00 (America/Sao_Paulo), sempre com PR para a `dev`.
- **Commits**: Conventional Commits em minúsculas, em inglês.
  - Tipos usados: `feat:`, `fix:`, `docs:`, `chore:`, `ci:`, `style:`, `refactor:`, `test:`.
  - Assunto ≤ 50 caracteres, imperativo. Corpo só quando o "porquê" não for óbvio.
- **PRs**: Claude tem autonomia total para criar e mergear PRs neste repositório.
- Remote: `https://github.com/br1ansouza/Chromix.git`.

## Regras de produto (resumo da especificação)

- **Mecânica**: mover bolinha do topo de um frasco para outro apenas se o destino estiver vazio ou tiver bolinha do topo da mesma cor, e não estiver cheio. Frasco completo (cheio de uma cor só) fica travado — não pode mais ser origem. Vitória quando todo frasco está vazio ou cheio de uma cor só.
- **Fases infinitas**: distribuição totalmente aleatória das bolinhas, validada pelo solver de domínio (`Solver.kt`, mesma semântica de movimento em grupo do jogador); tabuleiro insolúvel ou trivial é rejeitado e regenerado. Determinística: `Random(levelNumber * 1000 + attempt)`. Beco sem saída em jogo dispara aviso no HUD (undo/reset).
- **Curva de dificuldade**: sempre dois vazios. Até 10 cores com capacidade 4, 9 com 5 e 8 com 6. A partir do nível 30, uma cor a menos a cada cinco níveis. O gerador exige três vitórias por origens distintas usando movimentos em grupo, sem tubo extra ou undo.
- **Telas**: três — inicial (logo + Iniciar), jogo e seleção de níveis (grid sob demanda, progressão linear). Sem tela de configurações: toggles de som e vibração no HUD. Válvula de escape: segurar o botão de vibração por 3s ou tocar nele seis vezes rapidamente adiciona um tubo vazio extra (1 por fase, não persiste entre fases).
- **UX**: animação de voo em arco (~200–280ms, FastOutSlowInEasing), shake em movimento inválido, pulso em tubo completo, overlay de vitória com avanço automático, transições ~200ms. Geração de fase < 50ms, sem loading.
- **Haptics**: válido 10–15ms, inválido 30ms, tubo completo 40ms, vitória waveform duplo. Respeitar toggle salvo.
- **Som**: efeitos curtos via SoundPool (click seleção WAV, chime vitória mp3), toggle próprio. Sem música.
- **Persistência**: DataStore Preferences — `currentLevel`, `bestLevelReached`, `vibrationEnabled`, `soundEnabled`.
- **Visual**: céu noturno e coxilhas do pampa. Acentos turquesa e dourado. Bolinhas de vidro sem símbolos. Brilho discreto na origem selecionada, sem pistas de destino. Vitória em tela cheia com cenário do pampa e chimarrão animado.
## Regras técnicas

- Kotlin nativo + Jetpack Compose, MVVM (ViewModel + StateFlow). minSdk 24, target SDK estável mais recente. Gradle Kotlin DSL.
- Pacotes: `data/`, `domain/` (regras e geração — puro Kotlin, testável sem Android), `ui/`, `viewmodel/`.
- Testes unitários obrigatórios para: validação de movimento, geração de fase (sempre solucionável), verificação de vitória.
- Jogo offline. A permissão INTERNET atende só à verificação manual de versão no GitHub. Sem anúncios ou telemetria.
- Cold start rápido, sem splash pesada.
