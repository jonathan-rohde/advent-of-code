package aoc.years.y2026

import aoc.common.Day
import aoc.common.Part
import aoc.common.printResults
import kotlin.math.sqrt

fun main() {
    Day08().execute().printResults()
}

private val testInput = """
    Seed: abcde
    Password start: 60
    Password length: 8
""".trimIndent()

class Day08 : Day(
    year = 2026,
    day = 8,
    part1 = Part(test = "dceacbed", testInput = testInput),
    part2 = Part(test = "edebcaac", testInput = testInput),
) {
    override fun part1(input: List<String>): Any {
        val seed = input[0].substring(6)
        val start = input[1].substring(16).toLong()
        val length = input[2].substring(17).toLong()
        return seed.findPassword(start, length)
    }

    override fun part2(input: List<String>): Any {
        val seed = input[0].substring(6)
        val start = input[1].substring(16).toLong() + 100000000000000
        val length = input[2].substring(17).toLong()
        return seed.findPassword(start, length)
    }
}

private fun String.findPassword(start: Long, length: Long): String {
    var result = ""
    (start - 1..<start+length-1).forEach { passwordPosition ->
        result += findCharacter(passwordPosition)
    }

    return result
}

fun String.findCharacter(position: Long): Char {
    // position within the seed
    if (position <= lastIndex) return this[position.toInt()]

    // find the block that got appended
    var block = length.toLong()
    var n = 0L
    while (block + n + 1 <= position) {
        block += n + 1
        n++
    }

    // the offset within that block
    val offset = position - block

    // go back to where the character was copied
    // go back n blocks, but since they increased we correct by the distance to block start
    val source = 2 * n - offset

    // lookup further
    return findCharacter(source)
}
