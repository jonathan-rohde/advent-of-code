package aoc.years.y2026

import aoc.common.Day
import aoc.common.Part
import aoc.common.printResults
import utils.toIntList
import kotlin.collections.set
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
        place(idToPosition, positionToId, corner.id, Point(0, 0))
        place(idToPosition, positionToId, corner.neighours[0], Point(1, 0))
        place(idToPosition, positionToId, corner.neighours[1], Point(0, 1))

        for (y in 0..<gridSize) {
            for (x in 0..<gridSize) {
                val position = Point(x, y)
                if (position in positionToId) continue
                when {
                    position.isInside() -> {
                        val above = positionToId[position.above()]!!
                        val left = positionToId[position.left()]!!
                        val validNeighbour = graph[above]!!.neighours.intersect(graph[left]!!.neighours.toSet())
                            .singleOrNull { it !in idToPosition }
                        require(validNeighbour != null) { "Found no valid neighbour at $position"}
                        place(idToPosition, positionToId, validNeighbour, position)
                    }
                    position.isTopRow() -> {
                        val left = positionToId[position.left()]!!
                        val neighbours = graph[left]!!.neighours
                            .filter { it !in idToPosition }
                        require(neighbours.size == 2) { "Should have two neighbours, but found ${neighbours.size}"}
                        val match = neighbours.minBy { n -> graph[n]!!.neighours.size }
                        place(idToPosition, positionToId, match, position)
                    }
                    position.isFirstColum() -> {
                        val above = positionToId[position.above()]!!
                        val validNeighbour = graph[above]!!.neighours
                            .singleOrNull { it !in idToPosition }
                        require(validNeighbour != null) { "Found no valid neighbour at $position"}
                        place(idToPosition, positionToId, validNeighbour, position)
                    }
                }
            }
        }
        val offsetGrid = idToPosition.align(anchors)

        val position2026 = offsetGrid[params.lookup]!!
        return "${position2026.x},${position2026.y}"
    }
}

private fun place(ids: MutableMap<Int, Point>, positions: MutableMap<Point, Int>, id: Int, position: Point) {
    ids[id] = position
    positions[position] = id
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
        that.alignedOrNull(anchors)?.let { return it }
        that.mirrorDiagonal().alignedOrNull(anchors)?.let { return it }
        that = that.rotate90()
    }

    error("Can't align anchors")
}

private fun Map<Int, Point>.alignedOrNull(anchors: Map<Int, Point>) =
    moveTo(anchors).let { newLocations ->
        newLocations.takeIf { newLocations[2] == anchors[2] && newLocations[3] == anchors[3] }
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