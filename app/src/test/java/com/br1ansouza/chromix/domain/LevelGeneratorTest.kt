package com.br1ansouza.chromix.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LevelGeneratorTest {

    @Test
    fun `generation is deterministic per level number`() {
        for (level in listOf(1, 7, 15, 30, 50, 51, 60, 61, 80, 81, 100, 9999)) {
            assertEquals(LevelGenerator.generate(level), LevelGenerator.generate(level))
        }
    }

    @Test
    fun `difficulty curve follows spec`() {
        val rng = Random(0)
        with(LevelGenerator.paramsFor(1, rng)) {
            assertEquals(4, colorCount)
            assertEquals(2, emptyTubes)
            assertEquals(4, tubeCapacity)
        }
        with(LevelGenerator.paramsFor(16, rng)) {
            assertEquals(6, colorCount)
            assertEquals(2, emptyTubes)
        }
        for (number in 24..200) {
            val params = LevelGenerator.paramsFor(number, rng)
            assertEquals(2, params.emptyTubes)
            assertTrue(params.tubeCapacity in 4..6)
            val width = when {
                number < 48 -> 8
                number < 96 -> 9
                else -> 10
            }
            val relief = number >= 30 && number % 5 == 0
            assertEquals(width - (if (relief) 1 else 0), params.colorCount + params.tubeCapacity - 4)
        }
        val bias1 = LevelGenerator.paramsFor(1, rng).runBias
        val bias40 = LevelGenerator.paramsFor(40, rng).runBias
        val biasFinal = LevelGenerator.paramsFor(9999, rng).runBias
        assertTrue(bias1 > bias40 && bias40 > biasFinal && biasFinal > 0)
    }

    @Test
    fun `target drops every twenty levels after sixty`() {
        var previous = 1.0
        for (start in 61..9999 step 20) {
            val rate = LevelGenerator.targetWinRate(start)
            assertEquals(rate, LevelGenerator.targetWinRate(start + 19), 0.0)
            assertTrue(rate < previous && rate >= 0.10)
            previous = rate
        }
        assertEquals(0.45, LevelGenerator.targetWinRate(61), 0.0001)
        assertEquals(0.24, LevelGenerator.targetWinRate(201), 0.0001)
    }

    @Test
    fun `independent simulations show fewer wins as levels advance`() {
        fun winRate(levels: IntRange) = levels.sumOf { number ->
            val tubes = LevelGenerator.generate(number).tubes
            Solver.countGreedyWins(tubes, Random(number + 123456), 100)
        } / (levels.count() * 100.0)

        val early = winRate(61..100)
        val middle = winRate(161..200)
        val late = winRate(9950..9999)
        assertTrue("rates: $early, $middle, $late", early > middle && middle > late)
    }

    @Test
    fun `generated level has expected structure`() {
        for (levelNumber in 1..100) {
            val level = LevelGenerator.generate(levelNumber)
            assertEquals(level.colorCount + level.emptyTubes, level.tubes.size)

            val ballsByColor = level.tubes.flatMap { it.balls }.groupBy { it.colorId }
            assertEquals(level.colorCount, ballsByColor.size)
            ballsByColor.values.forEach { balls ->
                assertEquals(level.tubeCapacity, balls.size)
            }
            level.tubes.forEach { assertTrue(it.balls.size <= it.capacity) }
        }
    }

    @Test
    fun `generated level is not already solved or trivial`() {
        for (levelNumber in 1..100) {
            val level = LevelGenerator.generate(levelNumber)
            assertFalse(GameRules.isWon(level.tubes))
            assertFalse(level.tubes.any { !it.isEmpty && it.isComplete })
        }
    }

    @Test
    fun `no tube starts with a monochrome bottom of 3 or more`() {
        for (levelNumber in 1..100) {
            val level = LevelGenerator.generate(levelNumber)
            level.tubes.forEach { tube ->
                if (tube.balls.size >= 3) {
                    assertFalse(
                        "level $levelNumber: tube ${tube.id} starts half-solved",
                        tube.balls.take(3).all { it.colorId == tube.balls[0].colorId }
                    )
                }
            }
        }
    }

    @Test
    fun `boards respect the per-level mixing floor`() {
        for (levelNumber in 1..100) {
            val level = LevelGenerator.generate(levelNumber)
            val floor = LevelGenerator.paramsFor(levelNumber, Random(0)).minTransitionRatio
            val transitions = level.tubes.sumOf { tube ->
                tube.balls.zipWithNext().count { (a, b) -> a.colorId != b.colorId }
            }
            val maxTransitions = level.tubes.sumOf { (it.balls.size - 1).coerceAtLeast(0) }
            assertTrue(
                "level $levelNumber: mix ratio ${transitions.toDouble() / maxTransitions}",
                transitions >= maxTransitions * floor
            )
        }
    }

    @Test
    fun `three different first tubes lead to wins without an extra tube`() {
        for (number in 1..9999) {
            val generated = LevelGenerator.generateWithSolution(number)
            val start = generated.level.tubes
            assertEquals(2, start.count { it.isEmpty })
            assertEquals(generated.solution, generated.openings.first())
            val origins = generated.openings.map { it.first().fromTubeId }.toSet()
            assertTrue("level $number: $origins", origins.size >= 3)

            for (solution in generated.openings) {
                var tubes = start
                solution.forEachIndexed { index, move ->
                    val next = GameRules.applyGroupMove(tubes, move)
                    assertNotNull("level $number: invalid move #$index ($move)", next)
                    tubes = next!!.first
                }
                assertTrue("level $number: solution did not win", GameRules.isWon(tubes))
            }
        }
    }
}
