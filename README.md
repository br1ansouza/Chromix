<div align="center">

# Chromix

**Quebra-cabeça de cores para Android com identidade gaúcha.**

Organize as porcas coloridas até completar cada pino com uma única cor.
Fases infinitas geradas na hora, todas validadas por um solver antes de chegar em você.

[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-UI-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Android](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)](https://www.android.com)
[![Download](https://img.shields.io/github/v/release/br1ansouza/Chromix?label=download&color=2FB8AC)](https://github.com/br1ansouza/Chromix/releases)

<img src="docs/demo.gif" width="260" alt="Pôr do sol animado na abertura do Chromix" />

</div>

## Telas da versão 1.2

<table>
  <tr>
    <td align="center"><img src="docs/home.jpg" width="200" alt="Tela inicial" /><br /><sub><b>Início</b><br />Demonstração de cinco jogadas</sub></td>
    <td align="center"><img src="docs/niveis.jpg" width="200" alt="Seleção de níveis" /><br /><sub><b>Níveis</b><br />Progressão linear, sem limite</sub></td>
    <td align="center"><img src="docs/tabuleiro.jpg" width="200" alt="Tabuleiro no nível 51" /><br /><sub><b>Tabuleiro</b><br />Seleção no nível 51</sub></td>
    <td align="center"><img src="docs/vitoria.gif" width="200" alt="Tela de vitória" /><br /><sub><b>Vitória</b><br />Fogos e chimarrão</sub></td>
  </tr>
</table>

## Download

APK pronto na página de [**Releases**](https://github.com/br1ansouza/Chromix/releases). Baixe o `.apk` da versão mais recente e instale no Android 7.0 ou superior (permita "fontes desconhecidas").

Para atualizar, toque em **Atualizar app** na tela inicial. O Chromix consulta a última versão estável no GitHub apenas ao tocar no botão. Se houver uma versão nova, baixe o APK pelo navegador e abra o arquivo para confirmar a instalação. A atualização preserva seu nível, recorde e preferências. O desenho das fases mudou.

- Jogo offline, sem anúncios, sem contas, sem música de fundo
- Fases infinitas geradas proceduralmente, sempre solucionáveis, com dificuldade crescente
- Paleta "pôr-do-sol no pampa", detalhes do RS (bandeira, exclamações tchê)
- Feedback tátil (vibração) e sonoro (efeitos curtos), cada um com toggle próprio
- Kotlin + Jetpack Compose, arquitetura MVVM

## Como jogar

Toque no pino de origem para soltar a porca de cima. Escolha um pino vazio ou com a mesma cor no topo e espaço livre. As porcas consecutivas da mesma cor se movem juntas até preencher o espaço disponível. Cada uma gira ao descer, com sons distintos de rosca e encaixe. Os pinos completos ficam travados.

A abertura mostra uma partida curta com 16 porcas em cinco pinos. Com o som ligado, os efeitos tocam em volume reduzido na primeira passagem. O botão de som no tabuleiro também silencia a abertura.

- **Undo** e **reset** ilimitados, sem custo
- **Pino extra de emergência**: segure o botão de vibração por 3 segundos ou toque nele 6 vezes rapidamente (1 por partida)
- **Toggles no HUD**: som e vibração, salvos entre sessões
- **Tela de níveis**: progressão linear, concluídos com check, nível atual destacado
- **Dificuldade** gradual, com dois pinos vazios e uma fase com uma cor a menos a cada cinco níveis a partir do 30.

## Como o jogo evita fases com uma única saída

Cada nível tem uma semente fixa. O gerador distribui grupos de porcas, descarta pinos já completos e verifica se há mistura suficiente. Em seguida, simula partidas com as mesmas regras de movimento em grupo usadas no tabuleiro. Ele tenta juntar grupos inteiros da mesma cor antes de usar um pino vazio.

Uma fase só entra no jogo quando **três pinos de origem diferentes** permitem chegar à vitória sem desfazer e sem o pino secreto. Trocar apenas o destino entre os dois vazios não conta como uma abertura nova. Ainda é possível ficar sem saída durante a partida.

A capacidade começa em quatro porcas. A partir do nível 32, pode chegar a cinco e, a partir do 72, a seis. Cada espaço adicional reduz em uma a quantidade de cores. Assim, pinos de quatro, cinco e seis porcas têm no máximo dez, nove e oito cores, respectivamente.

Os tabuleiros dos níveis 1 a 60 foram preservados. A partir do 61, a meta de vitórias do simulador cai a cada 20 níveis. Começa em 45%, perde três pontos percentuais por bloco até chegar a 24% no nível 201 e depois diminui mais devagar.

O gerador compara até seis tabuleiros já validados, com 64 partidas simuladas por tabuleiro. Aceita o primeiro que ficar a até 2,5 pontos percentuais da meta ou escolhe o mais próximo. A dificuldade pode variar entre blocos vizinhos. A porcentagem descreve a estratégia do simulador e não prevê a chance de vitória de cada pessoa.

O teste de regressão reproduz as três soluções de cada nível de 1 a 9.999. A geração continua sob demanda além da grade inicial.

## Stack

| Camada | Tecnologia |
|--------|------------|
| Linguagem | Kotlin 2.5 |
| UI | Jetpack Compose (Compose Animation, navigation-compose) |
| Arquitetura | MVVM (ViewModel + StateFlow) |
| Persistência | DataStore (Preferences) |
| Haptics | `VibrationEffect` (API 26+) com fallback legado |
| Som | `SoundPool` (efeitos curtos, baixa latência) |
| Build | Gradle 9.9.1 (Kotlin DSL), AGP 9.5.1, minSdk 24, targetSdk 35 |

## Estrutura

```
app/src/main/java/com/br1ansouza/chromix/
├── data/        # GamePreferences (DataStore: nível, recorde, som, vibração)
├── domain/      # Modelos, regras e gerador de fases (puro Kotlin, testável na JVM)
├── ui/
│   ├── home/    # Tela inicial: logo, nível atual e atualização pelo GitHub
│   ├── game/    # Tabuleiro Canvas, animações (voo Bézier, shake, pulso, lift),
│   │            # HUD, vitória no pampa e porcas esmaltadas
│   ├── levels/  # Grade de níveis (9999+ exibidos, geração sob demanda)
│   ├── haptics/ # GameHaptics (seleção 10ms, válido 12ms, erro 30ms,
│   │            # pino completo 40ms, vitória em waveform duplo)
│   ├── sound/   # GameSounds (soltura, rosca, encaixe, bloqueio e vitória)
│   └── theme/   # Tema dark fixo com acentos da paleta RS
└── viewmodel/   # GameViewModel (estado, undo, eventos)
```

O domínio (`domain/`) é Kotlin puro, sem dependência de Android, então roda direto na JVM
nos testes. É onde vivem as regras de movimento, o gerador e o solver descritos acima.

## Build

Pré-requisitos: JDK 17+ e Android SDK (platform 37). Defina o caminho do SDK em `local.properties`:

```properties
sdk.dir=/caminho/para/android-sdk
```

Ou abra o projeto no Android Studio (que gera esse arquivo sozinho) e rode pelo botão Run.

Pela linha de comando:

```bash
# APK de debug (instalável direto, assinado com a chave de debug)
./gradlew :app:assembleDebug
# saída: app/build/outputs/apk/debug/app-debug.apk

# instalar num aparelho com depuração USB ligada
adb install -r app/build/outputs/apk/debug/app-debug.apk

# testes unitários (regras + solvabilidade do gerador)
./gradlew :app:testDebugUnitTest
```

> WSL2 não enxerga USB: use o `adb.exe` do Android SDK do Windows (ex.:
> `/mnt/c/Users/<user>/AppData/Local/Android/Sdk/platform-tools/adb.exe`) apontando
> para o APK com caminho Windows.

### APK de release (assinado)

Copie `keystore.properties.example` para `keystore.properties` (gitignored) apontando para sua keystore e rode:

```bash
./gradlew :app:assembleRelease
# saída: app/build/outputs/apk/release/app-release.apk (minificado + assinado)
```

Sem o `keystore.properties`, o release sai sem assinatura. Os APKs publicados em [Releases](https://github.com/br1ansouza/Chromix/releases) são builds de release assinados.

## Créditos

- Efeitos sonoros: [Pixabay](https://pixabay.com/sound-effects/) (royalty-free)
- Logo: arte própria com temática gaúcha
