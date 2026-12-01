package aoc.years.y2024

import aoc.common.Day
import aoc.common.Part
import aoc.common.printResults
import utils.toIntList
import java.util.*

private val testInput = """
    5,4
    4,2
    4,5
    3,0
    2,1
    6,3
    2,4
    1,5
    0,6
    3,3
    2,6
    5,1
    1,2
    5,5
    2,5
    6,5
    1,4
    0,4
    6,4
    1,1
    6,1
    1,0
    0,5
    1,6
    2,0
""".trimIndent()

class Day18 : Day(
    year = 2024,
    day = 18,
    part1 = Part(test = 22L, testInput = testInput),
    part2 = Part(test = "6,1", testInput = testInput),
) {
    override fun part1(input: List<String>): Long {
        val (dimensions, amount) = if (input.size > 100) 71 to 1024 else 7 to 12
        val flakes = input.parseInput(amount)
        val distances = flakes.dijkstra(dimensions)
        return distances[SnowFlake(dimensions - 1, dimensions - 1)]!!.toLong()
    }

    override fun part2(input: List<String>): String {
        val (dimensions, amount) = if (input.size > 100) 71 to 1024 else 7 to 12
        val flakes = input.parseInput(input.size)
        for (i in amount .. (dimensions * dimensions)) {
            val distances = flakes.take(i).toSet().dijkstra(dimensions)
            if (SnowFlake(dimensions - 1, dimensions - 1) !in distances) {
                return flakes.toList()[i - 1].getCoordsOutput()
            }
        }
        throw IllegalArgumentException("Invalid input")

    }
}

fun main() {
    Day18().execute().printResults()
}

private fun List<String>.parseInput(amount: Int): Set<SnowFlake> {
    return take(amount).map { line -> line.toIntList() }
        .mapTo(mutableSetOf()) { (x, y) -> SnowFlake(x, y) }
}

private typealias SnowFlake = Pair<Int, Int>

private fun Set<SnowFlake>.dijkstra(dimension: Int): Map<SnowFlake, Int> {
    val distances = mutableMapOf<SnowFlake, Int>().withDefault { Int.MAX_VALUE }
    val priorityQueue = PriorityQueue<Pair<SnowFlake, Int>>(compareBy { it.second })
    val visited = mutableSetOf<Pair<SnowFlake, Int>>()

    priorityQueue.add(Pair(SnowFlake(0, 0), 0))
    distances[SnowFlake(0, 0)] = 0

    while (priorityQueue.isNotEmpty()) {
        val (node, currentDist) = priorityQueue.poll()
        if (visited.add(node to currentDist)) {
            listOf(
                SnowFlake(node.first + 1, node.second),
                SnowFlake(node.first - 1, node.second),
                SnowFlake(node.first, node.second + 1),
                SnowFlake(node.first, node.second - 1)
            ).filter {
                it.first >= 0
                        && it.second >= 0
                        && it.first < dimension
                        && it.second < dimension
                        && !contains(it)
            }
                .forEach { neighbour ->
                    val totalDist = currentDist + 1
                    if (totalDist <= distances.getValue(neighbour)) {
                        distances[neighbour] = totalDist
                        priorityQueue.add(Pair(neighbour, totalDist))
                    }
                }
        }
    }
    return distances
}

private fun SnowFlake.getCoordsOutput(): String {
    return "${first},${second}"
}
