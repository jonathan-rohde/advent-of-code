package aoc.years.y2026

import aoc.common.Day
import aoc.common.Part
import aoc.common.printResults

fun main() {
    Day02().execute().printResults()
}

private const val PATTERN = "roygbv"

class Day02 : Day(
    year = 2026,
    day = 2,
    part1 = Part(test = 16, testInput = "obbvb", allowNarrowTypes = true),
    part2 = Part(test = 32, testInput = "rybryb", allowNarrowTypes = true),
) {
    override fun part1(input: List<String>): Any {
        return solve(input[0])
    }

    override fun part2(input: List<String>): Any {
        val program = input[0]
        val waypoints = program.groupingBy { it }.eachCount().toMutableMap()
        val result = StringBuilder(program.length)
        var current = 0

        while (waypoints.isNotEmpty()) {
            val waypoint = getBestMove(waypoints, current)
            current = PATTERN.indexOf(waypoint)
            result.append(waypoint)
            waypoints.computeIfPresent(waypoint) { _, value -> (value - 1).takeUnless { it == 0 } }
        }
        return solve(result.toString())
    }
}

private fun solve(input: String) = input.fold(0 to 0) { (current, total), ch ->
    val index = PATTERN.indexOf(ch)
    index to total + distance(current, index)
}.second

private fun getBestMove(waypoints: Map<Char, Int>, current: Int): Char = waypoints.keys.maxBy {
    distance(current, PATTERN.indexOf(it))
}

private fun distance(start: Int, stop: Int): Int {
    return if (stop > start) {
        stop - start
    } else if (stop == start) {
        PATTERN.length
    } else {
        PATTERN.length - start + stop
    }
}
