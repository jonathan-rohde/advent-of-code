package aoc.years.y2026

import aoc.common.Day
import aoc.common.Part
import aoc.common.printResults

fun main() {
    Day09().execute().printResults()
}

private val testInput = """
    ..........
    .|.F..|...
    ..|....-..
    ...L.F-..J
    L...#...-.
    .....-...|
    ..7#L..|..
    |.........
    ..||..-.-.
    ..........
""".trimIndent()

class Day09 : Day(
    year = 2026,
    day = 9,
    part1 = Part(test = 1853455L, testInput = testInput),
    part2 = Part(test = 2663193L, testInput = testInput),
) {

    override fun part1(input: List<String>): Any {
        val result = input.map { it.toCharArray() }
            .toTypedArray().let {
                it.findFullGrid(it.sumOf { it.count { it != '#' } })
            }
        return result.calculateCosts()
    }

    override fun part2(input: List<String>): Any {
        return input.map { it.toCharArray() }
            .toTypedArray()
            .let {
                it.findFullGrid(it.sumOf { it.count { it != '#' } })
            }

            .let {
                it.findLoop(it.sumOf { it.count { it != '#' } })!!
            }
            .calculateCosts()
    }

    private fun Array<CharArray>.findLoop(fullLoopLength: Int): Array<CharArray>? {
        val follow = findFullGrid(fullLoopLength)
        if (follow.isFullLoop()) return follow // found it

        val candidates = follow.indices.flatMap { row ->
            follow[row].indices.mapNotNull { col ->
                if (follow[row][col] == '.') {
                    Point(row, col) to follow.findAllReplacements(row, col, fullLoopLength)
                } else {
                    null
                }
            }
        }.sortedBy { it.second.size }

        if (candidates.isNotEmpty()) {
            val (point, items) = candidates.first()
            items.forEach {
                val next = follow.deepCopy()
                next[point.row][point.col] = it
                next.findLoop(fullLoopLength)?.let {
                    return it
                }
            }
        }
        return null
    }

    private fun Array<CharArray>.isFullLoop(): Boolean {
        val start = findStart() ?: return false
        val requiredSteps = sumOf { it.count { it != '#' } }
        var stepsTaken = 0
        var current = start
        var direction = when (this[current.row][current.col]) {
            '-', 'F', 'L' -> Direction.LEFT
            '|', 'J' -> Direction.DOWN
            '7' -> Direction.RIGHT
            else -> error("Invalid start")
        }

        while (stepsTaken <= requiredSteps) {
            if (this[current.row][current.col] in setOf('.', '#')) return false
            if (current == start && stepsTaken == requiredSteps) return true

            if (current == start && stepsTaken > 0 && stepsTaken < requiredSteps) return false

            when (this[current.row][current.col]) {
                '|' -> {
                    when (direction) {
                        Direction.UP -> {
                            current = Point(current.row - 1, current.col)
                        }

                        Direction.DOWN -> {
                            current = Point(current.row + 1, current.col)
                        }

                        else -> error("Invalid move")
                    }
                }

                '-' -> {
                    when (direction) {
                        Direction.LEFT -> {
                            current = Point(current.row, current.col - 1)
                        }

                        Direction.RIGHT -> {
                            current = Point(current.row, current.col + 1)
                        }

                        else -> error("invalid move")
                    }
                }

                'F' -> {
                    when (direction) {
                        Direction.UP -> {
                            current = Point(current.row, current.col + 1)
                            direction = Direction.RIGHT
                        }

                        Direction.LEFT -> {
                            current = Point(current.row + 1, current.col)
                            direction = Direction.DOWN
                        }

                        else -> error("Invalid move")
                    }
                }

                '7' -> {
                    when (direction) {
                        Direction.RIGHT -> {
                            current = Point(current.row + 1, current.col)
                            direction = Direction.DOWN
                        }

                        Direction.UP -> {
                            current = Point(current.row, current.col - 1)
                            direction = Direction.LEFT
                        }

                        else -> error("Invalid move")
                    }
                }

                'L' -> {
                    when (direction) {
                        Direction.DOWN -> {
                            current = Point(current.row, current.col + 1)
                            direction = Direction.RIGHT
                        }

                        Direction.LEFT -> {
                            current = Point(current.row - 1, current.col)
                            direction = Direction.UP
                        }

                        else -> error("Invalid move")
                    }
                }

                'J' -> {
                    when (direction) {
                        Direction.DOWN -> {
                            current = Point(current.row, current.col - 1)
                            direction = Direction.LEFT
                        }

                        Direction.RIGHT -> {
                            current = Point(current.row - 1, current.col)
                            direction = Direction.UP
                        }

                        else -> error("Invalid move")
                    }
                }
            }

            stepsTaken++
        }
        return false
    }

    private enum class Direction(val offset: Pair<Int, Int>) {
        UP(Pair(-1, 0)), DOWN(Pair(1, 0)), LEFT(Pair(0, -1)), RIGHT(Pair(0, 1));

        val opposite: Direction
            get() = when (this) {
                UP -> DOWN
                DOWN -> UP
                LEFT -> RIGHT
                RIGHT -> LEFT
            }
    }

    private fun Array<CharArray>.findStart(): Point? {
        indices.forEach { row ->
            this[row].indices.forEach { col ->
                if (this[row][col] != '.' && this[row][col] != '#') return Point(row, col)
            }
        }
        return null
    }

    private fun Array<CharArray>.findFullGrid(fullLoopLength: Int): Array<CharArray> {
        val result = deepCopy()
        var madeChanges = true
        while (madeChanges) {
            madeChanges = false
            result.forEachIndexed { rowIndex, row ->
                row.forEachIndexed { colIndex, ch ->
                    if ('.' == ch) {
                        // damaged trace
                        result.findReplacement(rowIndex, colIndex, fullLoopLength)?.let {
                            result[rowIndex][colIndex] = it
                            madeChanges = true
                        }
                    } // else nothing to do
                }
            }
        }


        return result
    }

    private fun Array<CharArray>.findAllReplacements(row: Int, col: Int, fullLoopLength: Int): List<Char> {
        return listOf('|', '-', 'F', '7', 'L', 'J').filter {
            canConnect(it, row, col) && !closesLoop(row, col, it, fullLoopLength)
        }
    }

    private fun Array<CharArray>.findReplacement(row: Int, col: Int, fullLoopLength: Int): Char? {
        val possibilities = findAllReplacements(row, col, fullLoopLength)
        if (possibilities.size == 1) {
            return possibilities.first()
        }
        return null
    }

    private fun Array<CharArray>.closesLoop(row: Int, col: Int, item: Char, fullLoopLength: Int): Boolean {
        val (start, startDirection) = Shape.fromChar(item).let {
            val direction = it.openings.first()
            Point(row + direction.offset.first, col + direction.offset.second) to it.openings.first()
        }
        var current = start
        var direction = startDirection
        var loopLength = 1

        while (this[current.row][current.col] != '.') {

            val shape = Shape.fromChar(this[current.row][current.col])
            val findOutput = shape.openings.first { it != direction.opposite }
            val nextPoint = findOutput.offset.let {(y, x) ->
                Point(current.row + y, current.col + x)
            }
            current = nextPoint
            direction = findOutput
            loopLength++
        }
        if (current == Point(row, col) && loopLength == fullLoopLength) return false
        return current == Point(row, col)
    }

    private fun Array<CharArray>.canConnect(item: Char, row: Int, col: Int): Boolean {
        val shape = Shape.fromChar(item)
        return Direction.entries.all {
            val otherPoint = it.offset.let { (y, x) -> row + y to col + x }
            val isOutside = otherPoint.first !in indices || otherPoint.second !in this[otherPoint.first].indices
            if (isOutside) {
                return@all it !in shape.openings
            }
            val otherChar = this[otherPoint.first][otherPoint.second]
            when {
                otherChar == '#' -> it !in shape.openings
                otherChar == '.' -> true
                it in shape.openings -> it.opposite in Shape.fromChar(otherChar).openings
                it !in shape.openings -> it.opposite !in Shape.fromChar(otherChar).openings
                else -> false
            }
        }
    }

    private fun Array<CharArray>.get(pos: Pair<Int, Int>): Char {
        return this[pos.first][pos.second]
    }

    private fun Array<CharArray>.calculateCosts(): Long {
        return flatMapIndexed { row, chars ->
            chars.mapIndexed { col, ch ->
                if (ch == '.' || ch == '#') return@mapIndexed 0
                Shape.fromChar(ch).cost * factor(row, col)
            }
        }.sum()
    }

    private fun Array<CharArray>.deepCopy() =
        map { chars ->
            chars.map { it }.toCharArray()
        }.toTypedArray()

    private fun factor(row: Int, col: Int): Long {
        return row + 1L + 1000L * col
    }

    private data class Point(val row: Int, val col: Int)
    private enum class Shape(
        private val symbol: Char,
        val openings: Set<Direction>,
        val cost: Int,
    ) {
        VERTICAL('|', setOf(Direction.UP, Direction.DOWN), 2),
        HORIZONTAL('-', setOf(Direction.LEFT, Direction.RIGHT), 3),
        DOWN_RIGHT('F', setOf(Direction.DOWN, Direction.RIGHT), 5),
        DOWN_LEFT('7', setOf(Direction.DOWN, Direction.LEFT), 7),
        UP_RIGHT('L', setOf(Direction.UP, Direction.RIGHT), 11),
        UP_LEFT('J', setOf(Direction.UP, Direction.LEFT), 13);

        companion object {
            private val lookupTable = mapOf(
                '|' to VERTICAL,
                '-' to HORIZONTAL,
                'F' to DOWN_RIGHT,
                '7' to DOWN_LEFT,
                'L' to UP_RIGHT,
                'J' to UP_LEFT
            )
            fun fromChar(ch: Char) = Shape.entries.first { it.symbol == ch }
        }
    }
}
