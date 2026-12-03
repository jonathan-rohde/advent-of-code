package aoc.years.y2026

import aoc.common.Day
import aoc.common.Part
import aoc.common.printResults

fun main() {
    Day03().execute().printResults()
}

private val testInput = """
    #.#.#
    .....
    #.#.#
    .....
    #.#.#
""".trimIndent()

private val testInputRotate = """
    #######
    #######
    #######
    #######
    #######
    #######
    #######
""".trimIndent()

class Day03 : Day(
    year = 2026,
    day = 3,
    part1 = Part(test = 5, testInput = testInput, allowNarrowTypes = true),
    part2 = Part(test = 196, testInput = testInputRotate, allowNarrowTypes = true),
) {
    override fun part1(input: List<String>): Any {
        return input.solve(Mode.FIXED)
    }

    override fun part2(input: List<String>): Any {
        return input.solve(Mode.ROTATED)
    }
}

private enum class Mode {
    FIXED, ROTATED
}

private fun List<String>.solve(mode: Mode): Int {
    var counter = 0
    forEachIndexed { y, row ->
        row.forEachIndexed { x, positionChar ->
            if (positionChar == '#') {
                counter += when (mode) {
                    Mode.FIXED -> findSquares(this, x, y)
                    Mode.ROTATED -> findRotatedSquares(this, x, y)
                }
            }
        }
    }
    return counter
}

private fun findSquares(input: List<String>, x: Int, y: Int): Int {
    val maxDimension = minOf(input.lastIndex - y, input[y].lastIndex - x)
    return (1..maxDimension).count { j ->
        isSquare(input, x, y, 0, j)
    }
}

private fun findRotatedSquares(input: List<String>, x: Int, y: Int): Int {
    return input.indices.sumOf { i ->
        (1..input[y].lastIndex).count { j ->
            isSquare(input, x, y, i, j)
        }
    }
}

private fun isSquare(input: List<String>, x: Int, y: Int, i: Int, j: Int): Boolean {
    if (y - i !in input.indices) return false
    if (y + j !in input.indices) return false
    if (x + j + i !in input.indices) return false

    return input[y - i][x + j] == '#'
            && input[y - i + j][x + j + i] == '#'
            && input[y + j][x + i] == '#'
}
