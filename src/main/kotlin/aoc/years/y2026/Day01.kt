package aoc.years.y2026

import aoc.common.Day
import aoc.common.Part
import aoc.common.printResults

fun main() {
    Day01().execute().printResults()
}

private val testInput = """
    57
    57
    55
    57
    76
    78
    57
    45
    43
    78
    43
    76
    43
    78
    57
    45
    57
    76
    43
    43
    76
""".trimIndent()

class Day01 : Day(
    year = 2026,
    day = 1,
    part1 = Part(test = 186276L, testInput = testInput),
    part2 = Part(test = 193050L, testInput = testInput),
) {
    override fun part1(input: List<String>): Long {
        return input.toLongList()
            .determineElementCount()
            .sortDescendingAndTake(3)
            .reduce { acc, pair -> acc * pair }
    }

    override fun part2(input: List<String>): Long {
        return input.toLongList()
            .determineElementCount()
            .sortAscendingAndTake(3)
            .reduce { acc, pair -> acc * pair }
    }

    private fun List<String>.toLongList(): List<Long> = map { it.toLong() }

    private fun List<Long>.determineElementCount(): Map<Long, Long> = map { it }
        .groupBy { it }
        .mapValues { (_, value) -> value.size.toLong() }

    private fun Map<Long, Long>.sortAndTake(sorter: Comparator<Map.Entry<Long, Long>>, n: Int): List<Long> {
        return entries.sortedWith(sorter)
            .take(n)
            .map { it.key }
    }

    private fun Map<Long, Long>.sortDescendingAndTake(n: Int): List<Long> =
        sortAndTake(compareByDescending { (_, value) -> value }, n)

    private fun Map<Long, Long>.sortAscendingAndTake(n: Int) =
        sortAndTake(compareBy { (_, value) -> value }, n)
}
