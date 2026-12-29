package com.br1ansouza.chromix.ui.home

import com.br1ansouza.chromix.domain.GameRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkshopTest {
    @Test fun demonstrationSortsEveryPieceWithLegalSingleMoves() {
        val boards = Workshop.boards
        assertEquals(16, boards.first().sumOf { it.balls.size })
        assertEquals(1, boards.first().count { it.isEmpty })
        Workshop.moves.forEachIndexed { index, move ->
            val (next, count) = checkNotNull(GameRules.applyGroupMove(boards[index], move))
            assertEquals(1, count)
            assertEquals(next, boards[index + 1])
        }
        assertTrue(GameRules.isWon(boards.last()))
    }
}
