package aoc.years.y2024

import aoc.common.Day
import aoc.common.Part
import aoc.common.printResults

private val testInput = """
    ....#.....
    .........#
    ..........
    ..#.......
    .......#..
    ..........
    .#..^.....
    ........#.
    #.........
    ......#...
""".trimIndent()

class Day06 : Day(
    year = 2024,
    day = 6,
    part1 = Part(test = 41L, testInput = testInput),
    part2 = Part(test = 6L, testInput = testInput),
) {
    override fun part1(input: List<String>): Long {
        val map = parseMap(input)
        return map.solve()
    }

    override fun part2(input: List<String>): Long {
        val map = parseMap(input)
        val original = map.copy()
        map.solve()
        val possiblePlacements = map.flatMapIndexed { y, points ->
            List(points.size) { x ->
                Pair(x, y)
            }
        }.toList()
        return possiblePlacements.filter { map[it.second][it.first].state != GuardTile.EMPTY }.parallelStream().map { (x, y) ->
            val replacement = original.copy()
            if (replacement[y][x].state == GuardTile.EMPTY) {
                replacement[y][x].state = GuardTile.OBSTACLE
                val solution = replacement.solve()
                if (solution == -1L) {
                    return@map 1L
                }
            }
            return@map 0L
        }.reduce(0L) { a, b -> a + b }
    }
}

fun main() {
    Day06().execute().printResults()
}

private fun List<MutableList<Point>>.copy(): List<MutableList<Point>> {
    val copy = mutableListOf<MutableList<Point>>()
    forEach { row ->
        val newRow = mutableListOf<Point>()
        row.forEach { point ->
            newRow.add(point.copy(visitedDirections = mutableListOf()))
        }
        copy.add(newRow)
    }
    return copy.toList()
}

private fun parseMap(input: List<String>): List<MutableList<Point>> {
    return input.map {
        it.map { Point.fromChar(it) }.toMutableList()
    }
}

private fun List<List<Point>>.findPlayer(): Pair<Int, Int> {
    for (y in this.indices) {
        for (x in this[y].indices) {
            if (this[y][x].state == GuardTile.PLAYER) {
                return Pair(x, y)
            }
        }
    }
    throw IllegalArgumentException("Player not found")
}

private fun next(x: Int, y: Int, direction: Direction): Pair<Int, Int> {
    val newPositions = when (direction) {
        Direction.NORTH -> Pair(x, y - 1)
        Direction.EAST -> Pair(x + 1, y)
        Direction.SOUTH -> Pair(x, y + 1)
        Direction.WEST -> Pair(x - 1, y)
    }

    return newPositions
}

private fun List<MutableList<Point>>.solve(): Long {
    val map = this.toMutableList()
    var (x, y) = map.findPlayer()
    var direction = map[y][x].direction ?: throw IllegalArgumentException("Direction not found")
    var visited = 1L
    map[y][x].state = GuardTile.VISITED

    while (true) {
        if (map[y][x].visitedDirections.contains(direction)) {
            return -1
        } else {
            map[y][x].visitedDirections.add(direction)
        }
        val next = next(x, y, direction)
        if (!validate(next.first, next.second, map)) {
            break
        }
        if (map[next.second][next.first].state == GuardTile.OBSTACLE) {
            direction = direction.turn()
        } else {
            x = next.first
            y = next.second
            visited += if (map[y][x].state != GuardTile.VISITED) 1 else 0
            map[y][x].state = GuardTile.VISITED
        }
    }

    return visited
}

private fun validate(x: Int, y: Int, map: List<List<Point>>): Boolean {
    return !(y !in map.indices || x !in map[y].indices)
}

enum class Direction {
    NORTH, EAST, SOUTH, WEST;

    fun turn(): Direction = when (this) {
        NORTH -> EAST
        EAST -> SOUTH
        SOUTH -> WEST
        WEST -> NORTH
    }

    companion object {
        fun fromChar(char: Char): Direction = when (char) {
            '^' -> NORTH
            '>' -> EAST
            'v' -> SOUTH
            '<' -> WEST
            else -> throw IllegalArgumentException("Unknown direction: $char")
        }
    }
}

data class Point(
    var state: GuardTile,
    var direction: Direction? = null,
    var visitedDirections: MutableList<Direction> = mutableListOf(),
) {
    companion object {
        fun fromChar(char: Char): Point = when (char) {
            '.' -> Point(GuardTile.EMPTY)
            '#' -> Point(GuardTile.OBSTACLE)
            '<', '^', '>', 'v' -> Point(GuardTile.PLAYER, Direction.fromChar(char))
            else -> throw IllegalArgumentException("Unknown tile: $char")
        }
    }

    override fun toString(): String {
        return when (state) {
            GuardTile.EMPTY -> "."
            GuardTile.OBSTACLE -> "#"
            GuardTile.VISITED -> "X"
            GuardTile.PLAYER -> direction.toString()
        }
    }
}

enum class GuardTile {
    EMPTY,
    OBSTACLE,
    VISITED,
    PLAYER;
}
