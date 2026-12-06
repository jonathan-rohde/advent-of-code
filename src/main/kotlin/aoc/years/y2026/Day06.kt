package aoc.years.y2026

import aoc.common.Day
import aoc.common.Part
import aoc.common.printResults
import utils.toIntList
import kotlin.math.abs
import kotlin.math.sqrt

fun main() {
    Day06().execute().printResults()
}

private val testInput = """
    7-8
    6-9,8
    1-4,6
    5-7,6,2
    9-2,4
    3-1
    8-3
""".trimIndent()

class Day06 : Day(
    year = 2026,
    day = 6,
    part1 = Part(test = 6, testInput = testInput, allowNarrowTypes = true),
    part2 = Part(
        test = "12,22", testInput = testInput,
        testParams = RunParam(7, mapOf(1 to Point(11, 20), 2 to Point(10, 22), 3 to Point(12, 20))),
        params = RunParam(2026, mapOf(1 to Point(47, 30), 2 to Point(29, 59), 3 to Point(56, 35)))
    ),
) {
    override fun part1(input: List<String>): Any {
        val graph = input.parseGraph().values.toMutableList()
        while (graph.size != 1) {
            graph.removeBorders()
        }
        return graph.first().id
    }

    override fun part2(input: List<String>, limit: Int, params: Any?): Any {
        val anchors = (params as RunParam).anchors
        val graph = input.parseGraph()
        val gridSize = sqrt(graph.size.toDouble()).toInt()
        require(gridSize * gridSize == graph.size)

        val idToPosition = mutableMapOf<Int, Point>()
        val positionToId = mutableMapOf<Point, Int>()

        val corner = graph.getAnyCorner()
        idToPosition[corner.id] = Point(0, 0)
        positionToId[Point(0, 0)] = corner.id

        idToPosition[corner.neighours[0]] = Point(1, 0)
        positionToId[Point(1, 0)] = corner.neighours[0]

        idToPosition[corner.neighours[1]] = Point(0, 1)
        positionToId[Point(0, 1)] = corner.neighours[1]

        for (y in 0..<gridSize) {
            for (x in 0..<gridSize) {
                val position = Point(x, y)
                if (position in positionToId) continue
                when {
                    position.isInside() -> {
                        val above = positionToId[position.above()]!!
                        val left = positionToId[position.left()]!!
                        val validNeighbour = graph.values.filter { it.neighours.containsAll(listOf(above, left)) }
                            .firstOrNull { it.id !in idToPosition }
                        require(validNeighbour != null) { "Found no valid neighbour at $position"}
                        idToPosition[validNeighbour.id] = position
                        positionToId[position] = validNeighbour.id
                    }
                    position.isTopRow() -> {
                        val left = positionToId[position.left()]!!
                        val neighbours = graph.values.filter { it.neighours.contains(left) }
                            .filter { it.id !in idToPosition }
                        require(neighbours.size == 2) { "Should have two neighbours, but found ${neighbours.size}"}
                        val match = neighbours.minBy { (_, n) -> n.size }

                        idToPosition[match.id] = position
                        positionToId[position] = match.id
                    }
                    position.isFirstColum() -> {
                        val above = positionToId[position.above()]!!
                        val validNeighbour = graph.values.filter { it.neighours.contains(above) }
                            .firstOrNull { it.id !in idToPosition }
                        require(validNeighbour != null) { "Found no valid neighbour at $position"}
                        idToPosition[validNeighbour.id] = position
                        positionToId[position] = validNeighbour.id
                    }
                }
            }
        }

        val rotatedGrid = idToPosition.align(anchors)
        val offsetGrid = rotatedGrid.moveTo(anchors)

        val position2026 = offsetGrid[params.lookup]!!
        return "${position2026.x},${position2026.y}"
    }
}

private fun Map<Int, Node>.getAnyCorner(): Node {
    return entries.first { it.value.neighours.size == 2 }.value
}

private fun List<String>.parseGraph(): MutableMap<Int, Node> {
    val graph = map { it.parseNode() }
        .associateBy { it.id }
        .toMutableMap()
    graph.values.flatMap { it.neighours }.toMutableList()
        .forEach { graph.computeIfAbsent(it) { Node(it, emptyList()) } }
    graph.entries.forEach { (id, node) ->
        node.neighours.forEach { neighbour ->
            graph[neighbour]!!.neighours += id
            graph[neighbour]!!.neighours = graph[neighbour]!!.neighours.distinct()
        }
    }
    return graph
}

private fun String.parseNode(): Node {
    val (id, list) = split("-")
    return Node(id = id.toInt(), neighours = list.toIntList())
}

private fun MutableList<Node>.removeBorders() {
    val candidates = filter { it.neighours.size < 4 }
    require(candidates.isNotEmpty())
    val candidateIds = candidates.map { it.id }.toSet()
    removeAll(candidates)
    forEach { node ->
        node.neighours = node.neighours.minus(candidateIds).distinct()
    }
}

private fun Map<Int, Point>.align(anchors: Map<Int, Point>): Map<Int, Point> {
    var that = this
    (0..3).forEach { _ ->
        if (that.isAligned(anchors)) return that
        val mirrored = that.mirrorDiagonal()
        if (mirrored.isAligned(anchors)) return mirrored
        that = that.rotate90()
    }

    error("Can't align anchors")
}

private fun Map<Int, Point>.isAligned(anchors: Map<Int, Point>): Boolean {
    val origin1 = this[1]
    val target1 = anchors[1]

    val offsetX = target1!!.x - origin1!!.x
    val offsetY = target1.y - origin1.y

    val point2 = this[2]!!.let {
        Point(it.x + offsetX, it.y + offsetY)
    }
    val point3 = this[3]!!.let {
        Point(it.x + offsetX, it.y + offsetY)
    }

    return point2 == anchors[2] && point3 == anchors[3]
}

private fun Map<Int, Point>.rotate90(): Map<Int, Point> {
    return mapValues { (_, value) ->
        Point(size - value.y, value.x)
    }
}

private fun Map<Int, Point>.mirrorDiagonal(): Map<Int, Point> {
    return mapValues { (_, value) ->
        Point(value.y, value.x)
    }
}

private fun Map<Int, Point>.moveTo(anchors: Map<Int, Point>): Map<Int, Point> {
    val origin1 = this[1]
    val target1 = anchors[1]

    val offsetX = target1!!.x - origin1!!.x
    val offsetY = target1.y - origin1.y
    return mapValues { (_, value) ->
        Point(value.x + offsetX, value.y + offsetY)
    }
}

private data class Node(
    val id: Int,
    var neighours: List<Int>
)

private data class Point(val x: Int, val y: Int) {
    fun above() = Point(x, y - 1)
    fun left() = Point(x - 1, y)
    fun isInside(): Boolean = x > 0 && y > 0
    fun isTopRow(): Boolean = y == 0
    fun isFirstColum(): Boolean = x == 0
}

private data class RunParam(
    val lookup: Int,
    val anchors: Map<Int, Point>
)