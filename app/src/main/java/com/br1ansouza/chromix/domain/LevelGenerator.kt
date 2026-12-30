package com.br1ansouza.chromix.domain

import kotlin.math.abs
import kotlin.math.min
import kotlin.random.Random

/**
 * Gera tabuleiros determinísticos com várias aberturas vencedoras.
 * O teste usa apenas os dois tubos vazios normais, sem desfazer movimentos.
 */
object LevelGenerator {

    const val MAX_COLORS = 10
    private const val EMPTY_TUBES = 2

    data class LevelParams(
        val colorCount: Int,
        val emptyTubes: Int,
        val tubeCapacity: Int,
        /** Chance de prolongar um grupo até três bolinhas durante a mistura. */
        val runBias: Double,
        /** Fração mínima das posições vizinhas que devem ter cores diferentes. */
        val minTransitionRatio: Double,
    )

    data class GeneratedLevel(
        val level: Level,
        /** Sequência de movimentos EM GRUPO que resolve a fase, na ordem de execução. */
        val solution: List<Move>,
        internal val openings: List<List<Move>> = listOf(solution),
    )

    fun paramsFor(levelNumber: Int, rng: Random): LevelParams {
        // Aumentar a altura esconde mais cores. Compensamos com menos tubos
        // cheios, sem somar dois saltos de dificuldade na mesma fase.
        val width = when {
            levelNumber < 24 -> 4 + levelNumber / 6
            levelNumber < 48 -> 8
            levelNumber < 96 -> 9
            else -> MAX_COLORS
        }
        val tubeCapacity = when {
            levelNumber < 32 -> 4
            levelNumber < 72 -> rng.nextInt(4, 6)
            else -> rng.nextInt(4, 7)
        }
        // Um respiro a cada cinco fases, inclusive depois de atingir o teto.
        val relief = levelNumber >= 30 && levelNumber % 5 == 0
        val colorCount = width - (tubeCapacity - 4) - if (relief) 1 else 0
        val runBias = (0.6 - levelNumber * 0.004).coerceAtLeast(0.28)
        val minTransitionRatio = min(0.35 + levelNumber * 0.004, 0.55)
        return LevelParams(colorCount, EMPTY_TUBES, tubeCapacity, runBias, minTransitionRatio)
    }

    fun generate(levelNumber: Int): Level = generateWithSolution(levelNumber).level

    private const val PRESERVED_LEVELS = 60
    private const val TRIALS = 64
    private const val CANDIDATES = 6

    // Três pontos percentuais por bloco no início, depois a queda desacelera.
    internal fun targetWinRate(levelNumber: Int): Double {
        val block = (levelNumber - PRESERVED_LEVELS - 1).coerceAtLeast(0) / 20
        return when {
            block < 7 -> 0.45 - block * 0.03
            block < 27 -> 0.24 - (block - 7) * 0.005
            else -> 0.10 + 0.04 / (1 + (block - 27) / 50.0)
        }
    }

    fun generateWithSolution(levelNumber: Int): GeneratedLevel {
        var attempt = 0
        fun nextSolvable(): GeneratedLevel {
            while (true) {
                val rng = Random(levelNumber.toLong() * 1_000 + attempt++)
                tryGenerate(levelNumber, rng)?.let { return it }
            }
        }
        if (levelNumber <= PRESERVED_LEVELS) return nextSolvable()

        // Amostra limitada de fases já validadas. Uma meta difícil de atingir
        // nunca bloqueia a geração. O sorteio da avaliação não altera a mistura.
        val target = targetWinRate(levelNumber)
        val rng = Random(-levelNumber)
        var best: GeneratedLevel? = null
        var bestDistance = Double.MAX_VALUE
        repeat(CANDIDATES) {
            val candidate = nextSolvable()
            val wins = Solver.countGreedyWins(candidate.level.tubes, rng, TRIALS)
            val distance = abs(wins.toDouble() / TRIALS - target)
            if (distance <= 0.025) return candidate
            if (distance < bestDistance) {
                best = candidate
                bestDistance = distance
            }
        }
        return checkNotNull(best)
    }

    private fun tryGenerate(levelNumber: Int, rng: Random): GeneratedLevel? {
        val params = paramsFor(levelNumber, rng)

        val balls = shuffleWithRunBias(params, rng)

        val tubes = buildList {
            var next = 0
            repeat(params.colorCount) {
                add(Tube(id = size, capacity = params.tubeCapacity,
                    balls = balls.subList(next, next + params.tubeCapacity)))
                next += params.tubeCapacity
            }
            repeat(params.emptyTubes) {
                add(Tube(id = size, capacity = params.tubeCapacity))
            }
        }

        if (isTrivial(tubes, params)) return null
        val openings = Solver.easySolutions(tubes, rng, required = 3)
        if (openings.isEmpty()) return null

        val level = Level(
            levelNumber = levelNumber,
            tubes = tubes,
            colorCount = params.colorCount,
            emptyTubes = params.emptyTubes,
            tubeCapacity = params.tubeCapacity,
        )
        return GeneratedLevel(level, openings.first(), openings)
    }

    /**
     * Sequência embaralhada com viés de sequência: sorteia uma cor entre as
     * restantes e, com probabilidade [LevelParams.runBias], estende a mesma cor
     * (até 3 seguidas) antes de sortear de novo. Com viés zero equivale a um
     * embaralhamento uniforme.
     */
    private fun shuffleWithRunBias(params: LevelParams, rng: Random): List<Ball> {
        val remaining = IntArray(params.colorCount) { params.tubeCapacity }
        var left = params.colorCount * params.tubeCapacity
        val sequence = ArrayList<Ball>(left)
        while (left > 0) {
            // Sorteio ponderado pelas bolinhas restantes de cada cor.
            var pick = rng.nextInt(left)
            var color = 0
            while (pick >= remaining[color]) {
                pick -= remaining[color]
                color++
            }
            var run = 1
            while (run < 3 && remaining[color] > run && rng.nextDouble() < params.runBias) run++
            repeat(run) { sequence.add(Ball(color)) }
            remaining[color] -= run
            left -= run
        }
        return sequence
    }

    /**
     * Rejeita embaralhamentos que por acaso ficaram fáceis demais: fase já
     * vencida, tubo já completo, fundo monocromático de 3+ bolinhas (tubo
     * "meio pronto") ou mistura abaixo do piso do nível.
     */
    private fun isTrivial(tubes: List<Tube>, params: LevelParams): Boolean {
        if (GameRules.isWon(tubes)) return true
        if (tubes.any { !it.isEmpty && it.isComplete }) return true
        if (tubes.any { tube ->
                tube.balls.size >= 3 && tube.balls.take(3).all { it.colorId == tube.balls[0].colorId }
            }) return true

        val transitions = tubes.sumOf { tube ->
            tube.balls.zipWithNext().count { (a, b) -> a.colorId != b.colorId }
        }
        val maxTransitions = tubes.sumOf { (it.balls.size - 1).coerceAtLeast(0) }
        return transitions < maxTransitions * params.minTransitionRatio
    }
}
