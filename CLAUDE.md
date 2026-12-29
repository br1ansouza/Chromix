# Chromix — Contexto do projeto

Jogo Android nativo de organização de porcas coloridas em pinos rosqueados. O domínio mantém os nomes originais Ball e Tube. App pessoal, local, offline. Sem backend, sem anúncios, sem contas, sem música de fundo. O botão de atualização consulta o GitHub sob demanda.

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

- **Mecânica**: mover porca do topo de um pino para outro apenas se o destino estiver vazio ou tiver porca do topo da mesma cor, e não estiver cheio. Pino completo (cheio de uma cor só) fica travado — não pode mais ser origem. Vitória quando todo pino está vazio ou cheio de uma cor só.
- **Fases infinitas**: distribuição totalmente aleatória das porcas, validada pelo solver de domínio (`Solver.kt`, mesma semântica de movimento em grupo do jogador); tabuleiro insolúvel ou trivial é rejeitado e regenerado. Determinística: `Random(levelNumber * 1000 + attempt)`. Beco sem saída em jogo dispara aviso no HUD (undo/reset).
- **Curva de dificuldade**: sempre dois vazios. Até 10 cores com capacidade 4, 9 com 5 e 8 com 6. A partir do nível 30, uma cor a menos a cada cinco níveis. O gerador exige três vitórias por origens distintas usando movimentos em grupo, sem pino extra ou undo.
- **Telas**: três — inicial (letreiro e partida animada de cinco movimentos), jogo e seleção de níveis (grid sob demanda, progressão linear). Sem tela de configurações: toggles de som e vibração no HUD. Válvula de escape: segurar o botão de vibração por 3s ou tocar nele seis vezes rapidamente adiciona um pino vazio extra (1 por fase, não persiste entre fases).
- **UX** A peça percorre o arco até o pino, gira e assenta em 420 ms. O intervalo entre peças é de 110 ms. O jogador escolhe o próximo nível após a vitória.
- **Haptics**: válido 10–15ms, inválido 30ms, pino completo 40ms, vitória waveform duplo. Respeitar toggle salvo.
- **Som**: efeitos curtos via SoundPool (soltura, rosca, encaixe e erro em WAV, vitória em MP3), toggle próprio. Sem música.
- **Persistência**: DataStore Preferences — `currentLevel`, `bestLevelReached`, `vibrationEnabled`, `soundEnabled`.
- **Visual**: céu noturno e coxilhas do pampa. Acentos turquesa e dourado. Porcas hexagonais esmaltadas sem símbolos. Brilho discreto na origem selecionada, sem pistas de destino. Vitória em tela cheia com cenário do pampa e chimarrão animado.
## Regras técnicas

- Kotlin nativo + Jetpack Compose, MVVM (ViewModel + StateFlow). minSdk 24, target SDK estável mais recente. Gradle Kotlin DSL.
- Pacotes: `data/`, `domain/` (regras e geração — puro Kotlin, testável sem Android), `ui/`, `viewmodel/`.
- Testes unitários obrigatórios para: validação de movimento, geração de fase (sempre solucionável), verificação de vitória.
- Jogo offline. A permissão INTERNET atende só à verificação manual de versão no GitHub. Sem anúncios ou telemetria.
- Cold start rápido, sem splash pesada.
