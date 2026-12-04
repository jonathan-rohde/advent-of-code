package aoc.years.y2026

import aoc.common.Day
import aoc.common.Part
import aoc.common.printResults

fun main() {
    Day04().execute().printResults()
}

private val testInput = """
    rgbrgbrgbr
    ?rv
    o??v???y
    ??bg?v??
    ??b?????
    ???
""".trimIndent()

private val testInput2 = """
    rro??
    ?g
    ?g???
    ??r?????
    ??g?
    ??
    yy?v?o
    ???v
    b?g??
    ?y??v?or
    ????r?o
    ??
    ?????
    ?r??v?r
""".trimIndent()

class Day04 : Day(
    year = 2026,
    day = 4,
    part1 = Part(test = 16, testInput = testInput, allowNarrowTypes = true),
    part2 = Part(test = 16, testInput = testInput2, allowNarrowTypes = true),
) {
    override fun part1(input: List<String>): Any {
        return input.sumOf { it.shortestPeriod() }
    }

    override fun part2(input: List<String>): Any {
        return input.joinToString("")
            .shortestPeriod()
    }
}

private fun String.shortestPeriod(): Int {
    return (1..length).first { patternLength ->
        val pattern = toCharArray(0, patternLength)
        (patternLength..lastIndex).all { index ->
            val patternIndex = index % patternLength
            val thisCh = this[index]
            val patternCh = pattern[patternIndex]
            if (patternCh == '?' && thisCh != '?') {
                pattern[patternIndex] = thisCh
            }
            thisCh == patternCh || thisCh == '?' || patternCh == '?'
        }
    }
}
