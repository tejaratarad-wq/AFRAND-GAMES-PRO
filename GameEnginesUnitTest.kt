package ir.afrandsazeh.games

import ir.afrandsazeh.games.core.common.Formatters
import ir.afrandsazeh.games.core.common.GameType
import ir.afrandsazeh.games.core.domain.patches.PatchesEngine
import ir.afrandsazeh.games.core.domain.patches.PlacedPatch
import ir.afrandsazeh.games.core.domain.patches.PlacementStatus
import ir.afrandsazeh.games.core.domain.queens.QueenCellState
import ir.afrandsazeh.games.core.domain.queens.QueensEngine
import ir.afrandsazeh.games.core.domain.sudoku.SudokuEngine
import ir.afrandsazeh.games.core.domain.tango.TangoEngine
import ir.afrandsazeh.games.core.domain.tango.TangoSymbol
import ir.afrandsazeh.games.core.domain.wend.GridCoord
import ir.afrandsazeh.games.core.domain.wend.WendEngine
import ir.afrandsazeh.games.core.domain.wend.WendSubmitStatus
import ir.afrandsazeh.games.core.domain.zip.ZipCell
import ir.afrandsazeh.games.core.domain.zip.ZipEngine
import ir.afrandsazeh.games.core.localization.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEnginesUnitTest {

    @Test
    fun wendEngine_generatesSolvableEnglishAndPersianLevels() {
        for (lang in listOf(AppLanguage.EN, AppLanguage.FA)) {
            for (level in listOf(1, 5, 10)) {
                val puzzle = WendEngine.generatePuzzle(level, Formatters.levelSeed(GameType.WEND, level), lang)
                assertTrue(puzzle.targetWords.isNotEmpty())
                val found = mutableSetOf<String>()
                for (word in puzzle.targetWords) {
                    val path = puzzle.targetPaths[word]!!
                    assertTrue(WendEngine.isValidPath(path, puzzle.rows, puzzle.cols))
                    assertEquals(word, WendEngine.wordFromPath(puzzle, path))
                    val res = WendEngine.submitPath(puzzle, path, found, emptySet())
                    assertEquals(WendSubmitStatus.ACCEPTED, res.status)
                    found.add(word)
                }
                assertTrue(WendEngine.isSolved(puzzle, found))
                // Duplicate submission rejected
                val dupPath = puzzle.targetPaths[puzzle.targetWords.first()]!!
                assertEquals(
                    WendSubmitStatus.ALREADY_FOUND,
                    WendEngine.submitPath(puzzle, dupPath, found, emptySet()).status
                )
            }
        }
        // Short word rejected
        val p = WendEngine.generatePuzzle(1, 101L, AppLanguage.EN)
        assertEquals(
            WendSubmitStatus.TOO_SHORT,
            WendEngine.submitPath(p, listOf(GridCoord(0, 0), GridCoord(0, 1)), emptySet(), emptySet()).status
        )
    }

    @Test
    fun patchesEngine_generatesValidNonOverlappingTilings() {
        for (level in listOf(1, 5, 10)) {
            val puzzle = PatchesEngine.generatePuzzle(level, Formatters.levelSeed(GameType.PATCHES, level))
            assertTrue(PatchesEngine.isSolved(puzzle, puzzle.solution))
            assertEquals(
                PatchesEngine.totalRequiredCells(puzzle),
                PatchesEngine.coveredCount(puzzle, puzzle.solution)
            )
            // Overlap detection works
            val first = puzzle.solution.first()
            val overlapping = PlacedPatch(999, first.topRow, first.leftCol, 1, 1, 0)
            assertEquals(
                PlacementStatus.OVERLAP,
                PatchesEngine.validatePlacement(puzzle, listOf(first), overlapping)
            )
            // Out-of-bounds detection works
            val oob = PlacedPatch(998, puzzle.rows, puzzle.cols, 1, 1, 0)
            assertEquals(
                PlacementStatus.OUT_OF_BOUNDS,
                PatchesEngine.validatePlacement(puzzle, emptyList(), oob)
            )
        }
    }

    @Test
    fun zipEngine_generatesHamiltonianPathAndEnforcesOrder() {
        for (level in listOf(1, 5, 10)) {
            val puzzle = ZipEngine.generatePuzzle(level, Formatters.levelSeed(GameType.ZIP, level))
            assertEquals(puzzle.size * puzzle.size, puzzle.solutionPath.size)
            assertTrue(ZipEngine.isSolved(puzzle, puzzle.solutionPath))
            // Stepping out of order onto checkpoint 2 before visiting 1 fails
            val cp2 = puzzle.checkpoints.entries.first { it.value == 2 }.key
            assertFalse(ZipEngine.canStep(puzzle, emptyList(), cp2))
            val cp1 = puzzle.checkpoints.entries.first { it.value == 1 }.key
            assertTrue(ZipEngine.canStep(puzzle, emptyList(), cp1))
            assertFalse(ZipEngine.isSolved(puzzle, listOf(ZipCell(0, 0))))
        }
    }

    @Test
    fun sudokuEngine_generatesUniqueSolvableGridsAndDetectsConflicts() {
        for (level in listOf(1, 5, 10)) {
            val puzzle = SudokuEngine.generatePuzzle(level, Formatters.levelSeed(GameType.SUDOKU, level))
            assertEquals(36, puzzle.givens.size)
            assertEquals(36, puzzle.solution.size)
            assertTrue(SudokuEngine.isSolved(puzzle.solution))
            assertEquals(1, SudokuEngine.countSolutions(puzzle.givens.toIntArray(), 2))

            // Inject duplicate in row 0
            val broken = puzzle.solution.toMutableList()
            broken[1] = broken[0]
            assertTrue(SudokuEngine.findConflicts(broken).containsAll(listOf(0, 1)))
            assertFalse(SudokuEngine.isSolved(broken))
        }
    }

    @Test
    fun tangoEngine_generatesUniquePuzzlesAndDetectsViolations() {
        for (level in listOf(1, 4, 9)) {
            val puzzle = TangoEngine.generatePuzzle(level, Formatters.levelSeed(GameType.TANGO, level))
            assertTrue(TangoEngine.isSolved(puzzle, puzzle.solution))
            assertEquals(
                1,
                TangoEngine.countSolutions(puzzle.givens.toTypedArray(), puzzle.size, puzzle.constraints, 2)
            )
            // Three identical symbols in row 0 triggers triple error
            val triple = MutableList(puzzle.size * puzzle.size) { TangoSymbol.EMPTY }
            triple[0] = TangoSymbol.SUN
            triple[1] = TangoSymbol.SUN
            triple[2] = TangoSymbol.SUN
            val validation = TangoEngine.validate(puzzle, triple)
            assertTrue(validation.hasTripleError)
            assertFalse(validation.isValid)
        }
    }

    @Test
    fun queensEngine_generatesSolvableBoardsAndDetectsDiagonalConflicts() {
        for (level in listOf(1, 5, 10)) {
            val puzzle = QueensEngine.generatePuzzle(level, Formatters.levelSeed(GameType.QUEENS, level))
            val solvedBoard = MutableList(puzzle.size * puzzle.size) { QueenCellState.EMPTY }
            for (r in 0 until puzzle.size) {
                solvedBoard[r * puzzle.size + puzzle.solutionCols[r]] = QueenCellState.QUEEN
            }
            assertTrue(QueensEngine.isSolved(puzzle, solvedBoard))
            assertTrue(QueensEngine.findConflicts(puzzle, solvedBoard).isEmpty())

            // Placing two queens diagonally adjacent triggers conflict
            val conflictBoard = MutableList(puzzle.size * puzzle.size) { QueenCellState.EMPTY }
            conflictBoard[0] = QueenCellState.QUEEN
            conflictBoard[puzzle.size + 1] = QueenCellState.QUEEN
            assertTrue(QueensEngine.findConflicts(puzzle, conflictBoard).containsAll(listOf(0, puzzle.size + 1)))
        }
    }

    @Test
    fun formatters_localizeDigitsDurationAndDailySeeds() {
        assertEquals("۱۲۳", Formatters.formatNumber(123, AppLanguage.FA))
        assertEquals("123", Formatters.formatNumber(123, AppLanguage.EN))
        assertEquals("۰۱:۰۵", Formatters.formatDuration(65, AppLanguage.FA))
        assertEquals("01:05", Formatters.formatDuration(65, AppLanguage.EN))
        val s1 = Formatters.dailySeed("2026-12-14", GameType.ZIP)
        val s2 = Formatters.dailySeed("2026-12-14", GameType.ZIP)
        val s3 = Formatters.dailySeed("2026-12-15", GameType.ZIP)
        assertEquals(s1, s2)
        assertNotEquals(s1, s3)
    }
}
