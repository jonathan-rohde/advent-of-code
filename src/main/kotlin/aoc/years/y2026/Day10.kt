package aoc.years.y2026

import aoc.common.Day
import aoc.common.Part
import aoc.common.printResults
import java.util.PriorityQueue
import kotlin.collections.ArrayDeque
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.collections.MutableList
import kotlin.collections.all
import kotlin.collections.contains
import kotlin.collections.filter
import kotlin.collections.fold
import kotlin.collections.forEach
import kotlin.collections.forEachIndexed
import kotlin.collections.indices
import kotlin.collections.isNotEmpty
import kotlin.collections.last
import kotlin.collections.listOf
import kotlin.collections.map
import kotlin.collections.maxOf
import kotlin.collections.mutableListOf
import kotlin.collections.mutableMapOf
import kotlin.collections.mutableSetOf
import kotlin.collections.putAll
import kotlin.collections.set
import kotlin.collections.sumOf

fun main() {
    Day10().execute().printResults()
}

private val testInput = """
    ###################
    #@#...#@....#@....#
    #.#.#.#.###.#.#####
    #...#.#.#.#.#.#...#
    #.#####.#.#.#.#.#.#
    #....S#...#S#...#S#
    ###################

    #########################
    #@..#.#@....#@..#.#@....#
    #.###.#.#####.#.#.#####.#
    #.....#.#...#.#.#.#.#...#
    #####.#.#.###.###.#.#.###
    #....S#....S#....S#....S#
    #########################

    #########################
    #@..#...#@....#.#@......#
    #.#.#.#.#.#####.#.#.#####
    #.#...#.#.#.....#.#.....#
    #.#######.#.###.#.#####.#
    #...#...#.#...#.#.#...#.#
    #.#.#.###.###.#.#.###.#.#
    #.#....S#.....#S#...#..S#
    #########################
""".trimIndent()

class Day10 : Day(
    year = 2026,
    day = 10,
    part1 = Part(test = 48384L, testInput = testInput),
    part2 = Part(test = 11424L, testInput = testInput),
) {
    override fun part1(input: List<String>): Any {
        val regions = input.splitToRegions()
        return regions.fold(1L) { acc, strings -> acc * strings.countMovesToShelter() }
    }

    override fun part2(input: List<String>): Any {
        val regions = input.splitToRegions()
        return regions.fold(1L) { acc, strings ->
            acc * strings.countMovesToShelterSync()
        }
    }

    private fun List<String>.splitToRegions(): List<List<String>> {
        val result = mutableListOf<MutableList<String>>()
        result.add(mutableListOf())

        forEach { line ->
            if (line.isEmpty()) result.add(mutableListOf())
            else result.last().add(line)
        }

        return result
    }

    private fun List<String>.countMovesToShelter(): Long {
        val robots = findRobots()
        return robots.sumOf { findShelter(listOf(it)) }
    }

    private fun List<String>.countMovesToShelterSync(): Long {
        val robots = findRobots()
        return findShelter(robots)
    }

    private fun List<String>.findRobots(): List<Point> {
        return findItem('@')
    }

    private fun List<String>.findItem(item: Char): List<Point> {
        val result = mutableListOf<Point>()
        forEachIndexed { row, line ->
            line.forEachIndexed { col, ch ->
                if (ch == item) result.add(Point(row = row, col = col))
            }
        }
        return result
    }

    private fun List<String>.findShelter(start: List<Point>): Long {
        val minDistances = computeSmallestPaths()
        if (start.size == 1) return minDistances.getValue(start.first()).toLong()
        val visited = mutableSetOf<List<Point>>()
        val queue = PriorityQueue(compareBy<QueueData> { it.length + it.heuristic }.thenByDescending { it.length })
        queue.add(QueueData(start, 0, start.maxOf { pos -> minDistances.getValue(pos) }))

        while (queue.isNotEmpty()) {
            val (positions, length) = queue.remove()
            if (!visited.add(positions)) continue
            if (positions.all { isShelter(it) }) return length

            nextMoves().forEach { next ->
                val newPositions = positions.map {
                    val nextTile = it.move(next)
                    nextTile.takeIf { tile -> isPath(tile) } ?: it
                }
                if (newPositions != positions) {
                    queue.add(
                        QueueData(
                            positions = newPositions,
                            length = length + 1,
                            heuristic = newPositions.maxOf { pos -> minDistances.getValue(pos) }
                        ))
                }
            }
        }

        error("No path found")
    }

    private fun List<String>.isShelter(point: Point): Boolean {
        return getOrNull(point.row)?.let {
            it.getOrNull(point.col) == 'S'
        } ?: false
    }

    private fun List<String>.isPath(point: Point): Boolean {
        return getOrNull(point.row)?.let {
            val symbol = it.getOrNull(point.col)
            symbol == '.' || symbol == 'S' || symbol == '@'
        } ?: false
    }

    private fun List<String>.computeSmallestPaths(): Map<Point, Int> {
        val shelters = findItem('S')
        val result = mutableMapOf<Point, Int>()
        result.putAll(
            shelters.map { it to 0 }
        )

        val queue = ArrayDeque<Pair<Point, Int>>()
        queue.addAll(shelters.map { it to 0 })

        while (queue.isNotEmpty()) {
            val (location, length) = queue.removeFirst()
            nextMoves()
                .map { location.move(it) }
                .filter { isPath(it) && it !in result }
                .forEach { neighbour ->
                    result[neighbour] = length + 1
                    queue.add(neighbour to length + 1)
                }
        }

        return result
    }

    private fun Point.move(offset: Offset) = Point(row = row + offset.row, col = col + offset.col)

    private fun nextMoves(): List<Offset> {
        return listOf(Offset(0, 1), Offset(0, -1), Offset(-1, 0), Offset(1, 0))
    }

    private data class Point(val row: Int, val col: Int)
    private data class Offset(val row: Int, val col: Int)

    private data class QueueData(
        val positions: List<Point>,
        val length: Long,
        val heuristic: Int,
    )
}
