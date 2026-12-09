package aoc.years.y2026

import aoc.common.Day
import aoc.common.Part
import aoc.common.printResults
import kotlin.collections.sumOf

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
        return result.printCosts()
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
            .printCosts()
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
            if (this[current.row][current.col] in setOf('.', '#') ) return false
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
                    when(direction) {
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

    private enum class Direction {
        UP, DOWN, LEFT, RIGHT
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
        val (start, startDirection) = when (item) {
            '-' -> Point(row, col + 1) to Direction.RIGHT
            '|' -> Point(row + 1, col) to Direction.DOWN
            'F' -> Point(row, col + 1) to Direction.RIGHT
            '7' -> Point(row, col - 1) to Direction.LEFT
            'L' -> Point(row, col + 1) to Direction.RIGHT
            'J' -> Point(row, col - 1) to Direction.LEFT
            else -> error("Invalid move")
        }
        var current = start
        var direction = startDirection
        var loopLength = 1

        while (this[current.row][current.col] != '.') {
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
                    when(direction) {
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
            loopLength++
        }
        if (current == Point(row, col) && loopLength == fullLoopLength) return false
        return current == Point(row, col)
    }

    private fun Array<CharArray>.canConnect(item: Char, row: Int, col: Int): Boolean {
        val left = (row to col - 1).takeIf { (y, x) -> x in this[y].indices }?.let { this.get(it) }
        val right = (row to col + 1).takeIf { (y, x) -> x in this[y].indices }?.let { this.get(it) }
        val top = (row - 1 to col).takeIf { (y, x) -> y in indices }?.let { this.get(it) }
        val bottom = (row + 1 to col).takeIf { (y, x) -> y in indices }?.let { this.get(it) }

        return when (item) {
            '|' -> {
                if (top == null || top !in setOf('7', '|', 'F', '.')) false
                else if (bottom == null || bottom !in setOf('L', 'J', '|', '.')) false
                else {
                    if (left in setOf('-', 'F', 'L')) false
                    else if (right in setOf('-', 'J', '7')) false
                    else true
                }
            }

            '-' -> {
                if (left == null || left !in setOf('F', '-', 'L', '.')) false
                else if (right == null || right !in setOf('-', '7', 'J', '.')) false
                else {
                    if (top in setOf('|', 'F', '7')) false
                    else if (bottom in setOf('|', 'L', 'J')) false
                    else true
                }
            }

            'F' -> {
                if (right == null || right !in setOf('-', 'J', '7', '.')) false
                else if (bottom == null || bottom !in setOf('|', 'J', 'L', '.')) false
                else {
                    if (left in setOf('F', '-', 'L')) false
                    else if (top in setOf('|', 'F', '7')) false
                    else true
                }
            }

            '7' -> {
                if (left == null || left !in setOf('F', '-', 'L', '.')) false
                else if (bottom == null || bottom !in setOf('|', 'J', 'L', '.')) false
                else {
                    if (top in setOf('|', '7', 'F')) false
                    else if (right in setOf('-', '7', 'J')) false
                    else true
                }
            }

            'L' -> {
                if (top == null || top !in setOf('7', '|', 'F', '.')) false
                else if (right == null || right !in setOf('-', '7', 'J', '.')) false
                else {
                    if (left in setOf('-', 'F', 'L')) false
                    else if (bottom in setOf('|', 'J', 'L')) false
                    else true
                }
            }

            'J' -> {
                if (left == null || left !in setOf('F', '-', 'L', '.')) false
                else if (top == null || top !in setOf('7', '|', 'F', '.')) false
                else {
                    if (right in setOf('-', '7', 'J')) false
                    else if (bottom in setOf('|', 'J', 'L')) false
                    else true
                }
            }

            else -> false
        }
    }

    private fun Array<CharArray>.get(pos: Pair<Int, Int>): Char {
        return this[pos.first][pos.second]
    }

    private fun Array<CharArray>.toUI(): String {
        return joinToString("\n") { row ->
            row.joinToString("")
        }
    }

    private fun Array<CharArray>.surround(midPoint: Point): List<Point> {
        return listOf(
            Point(row = midPoint.row, col = midPoint.col + 1),
            Point(row = midPoint.row, col = midPoint.col - 1),
            Point(row = midPoint.row + 1, col = midPoint.col),
            Point(row = midPoint.row - 1, col = midPoint.col),
        ).filter {
            it.row in indices && it.col in this[it.row].indices
        }
    }

    private fun Array<CharArray>.printCosts(): Long {
        return flatMapIndexed { row, chars ->
            chars.mapIndexed { col, ch ->
                when (ch) {
                    '|' -> 2L
                    '-' -> 3L
                    'F' -> 5L
                    '7' -> 7L
                    'L' -> 11L
                    'J' -> 13L
                    else -> 0L
                } * factor(row, col)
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
}


private val test = """
    F..-.....7
    |||F..|L..
    ..|....-..
    ...LJF-..J
    L..7#L..-7
    F....-..7|
    ..7#L..|..
    |.........
    ..||..-.-.
    L.....-.-J
""".trimIndent()

private val compare = """
    F7F-.....7
    |||F..|L..
    ..||FJL-..
    ...LJF-..J
    L..7#L..-7
    F..JF-.F7|
    |F7#L..|||
    |||F...JLJ
    ||||..---7
    LJLJL----J
""".trimIndent()
