package aoc.years.y2026

import aoc.common.Day
import aoc.common.Part
import aoc.common.printResults
import kotlin.math.max
import kotlin.math.min

fun main() {
    Day11().execute().printResults()
}

private val testInput = """
    acc = acc + 48 if acc < 460
    acc = 1538 - acc
    acc = 2109 - acc if acc > 1055
    acc = acc + 513
    acc = acc + -8 if acc > 1554
    acc = 3937 - acc
    acc = 4773 - acc if acc > 2385
    acc = acc + 1 if acc > 2380
    acc = 4765 - acc if acc < 2382
    acc = acc + -1 if acc < 2384
    acc = 4769 - acc if acc < 2385
    acc = acc + -359
""".trimIndent()

class Day11 : Day(
    year = 2026,
    day = 11,
    part1 = Part(test = 3545L, testInput = testInput),
    part2 = Part(test = 40L, testInput = testInput),
) {
    override fun part1(input: List<String>): Any {
        val instructions = input.map { Rule.fromString(it) }

        return instructions.computeFor(2026L)
    }

    override fun part2(input: List<String>): Any {
        val instructions = input.map { Rule.fromString(it) }

        return instructions.findFor(2026L).sumOf {
            (it.last - it.first) + 1
        }
    }

    private fun List<Rule>.computeFor(start: Long): Long {
        return fold(start) { acc, rule ->
            rule.execute(acc)
        }
    }

    private fun List<Rule>.findFor(end: Long): List<LongRange> {
        return reversed().fold(listOf(end..end)) { acc, rule ->
            val allRanges = acc.flatMap { rule.reverse(it) }
            allRanges.merge()
        }
    }

    private class Rule(
        val operation: (acc: Long) -> Long,
        val reverseOperation: (output: Long) -> Long,
        val range: LongRange,
    ) {
        fun execute(value: Long): Long {
            if (value in range) {
                return operation.invoke(value)
            }
            return value
        }

        fun reverse(output: LongRange): List<LongRange> {
            return listOf(
                range.complement().rangeIntersect(output), reverseRange(output).rangeIntersect(range)
            ).filter { !it.isEmpty() }
        }

        private fun reverseRange(output: LongRange): LongRange {
            val processA = reverseOperation(output.first)
            val processB = reverseOperation(output.last)
            if (processA <= processB) {
                return processA..processB
            }
            return processB..processA
        }

        companion object {
            val pattern = "acc = (acc|-?[0-9]+) ([+\\-]) (acc|-?[0-9]+)( if acc ([><]) (-?[0-9]+))?".toRegex()
            fun fromString(line: String): Rule {
                val match = pattern.matchEntire(line) ?: error("Error parsing $line")

                val leftSide = match.groupValues[1].toLongOrNull()
                val rightSide = match.groupValues[3].toLongOrNull()

                require((leftSide != null).xor(rightSide != null)) { "Rule is not supported: $line" }

                val operator = when (match.groupValues[2]) {
                    "+" -> { a: Long, b: Long -> a + b }
                    "-" -> { a: Long, b: Long -> a - b }
                    else -> error("Invalid parsing $line")
                }
                val operation = { acc: Long ->
                    if (leftSide == null && rightSide != null) operator(acc, rightSide)
                    else if (rightSide == null && leftSide != null) operator(leftSide, acc)
                    else error("Unknown operation")
                }
                val reverseOperation = { output: Long ->
                    if (leftSide == null && match.groupValues[2] == "+") {
                        output - rightSide!!
                    } else if (leftSide == null && match.groupValues[2] == "-") {
                        output + rightSide!!
                    } else if (rightSide == null && match.groupValues[2] == "+") {
                        output - leftSide!!
                    } else if (rightSide == null && match.groupValues[2] == "-") {
                        leftSide!! - output
                    } else {
                        error("Unknown reverse operation")
                    }
                }

                val hasCondition = match.groupValues[4].isNotBlank()
                val range = if (hasCondition) {
                    if (match.groupValues[5] == ">") {
                        (match.groupValues[6].toLong() + 1..Long.MAX_VALUE)
                    } else if (match.groupValues[5] == "<") {
                        Long.MIN_VALUE..<match.groupValues[6].toLong()
                    } else {
                        error("Invalid condition $line")
                    }
                } else {
                    Long.MIN_VALUE..Long.MAX_VALUE
                }

                return Rule(
                    operation = operation, reverseOperation = reverseOperation, range = range
                )
            }
        }
    }
}

private fun List<LongRange>.merge(): List<LongRange> {
    if (isEmpty()) return emptyList()

    val ranges = this.sortedBy { it.first }
    val result = mutableListOf<LongRange>()
    var current = ranges.first()
    ranges.drop(1).forEach { other ->
        if (other.first in current || other.first == current.last + 1) {
            current = current.first..max(current.last, other.last)
        } else {
            result.add(current)
            current = other
        }
    }
    result.add(current)

    return result
}

private fun LongRange.complement(): LongRange {
    return if (first == Long.MIN_VALUE && last == Long.MAX_VALUE) {
        LongRange.EMPTY
    } else if (first == Long.MIN_VALUE) {
        last + 1..Long.MAX_VALUE
    } else if (last == Long.MAX_VALUE) {
        Long.MIN_VALUE..<first
    } else error("Invalid range")
}

private fun LongRange.rangeIntersect(other: LongRange): LongRange {
    return max(first, other.first)..min(last, other.last)
}
