package aoc.years.y2026

import aoc.common.Day
import aoc.common.Part
import aoc.common.printResults
import java.util.*

fun main() {
    Day12().execute().printResults()
}

private val testInput = """
    Room "T":

    92tt9
    2929t
    TTt2T
    ttt29
    99t9t

    ##.##
    ##..#
    ..#..
    #...#
    ##.##


    Room "t":

    t9tt9
    9t2tt
    t9t9t
    tt22t
    9tt29

    ##.##
    ##..#
    ..#..
    #..##
    ##.##


    Room "9":

    92229
    ttt9t
    t2ttt
    t9t29
    9tt9t

    ##.##
    ###.#
    ..#..
    #.###
    ##.##


    Room "2":

    92299
    222t2
    222t2
    9t222
    29229

    ##.##
    #..##
    ..#..
    ##..#
    ##.##
""".trimIndent()

class Day12 : Day(
    year = 2026,
    day = 12,
    part1 = Part(test = 19472200L, testInput = testInput),
    part2 = Part(test = null, testInput = testInput),
) {
    override fun part1(input: List<String>): Any {
        return input.parseRooms().solve(8)
    }

    private fun Map<Char, Room>.solve(recursionLevel: Int): Long {
        val roomT = getValue('T')
        val tables = mapValues { (_, value) -> value.distances }
        val startNodes = roomT.recursiveTemplate.indices.map {
            Node(row = it, col = 0, orientation = Orientation.LEFT)
        }
        val result = (1..recursionLevel).fold(tables) { sublevel, _ ->
            computeLevel(sublevel)
        }

        val distances = findDistance(roomT.recursiveTemplate, result, startNodes)
        return roomT.recursiveTemplate.indices.mapNotNull {
            distances.exitCosts(
                it, roomT.recursiveTemplate.lastIndex,
                Orientation.RIGHT, roomT.recursiveTemplate, result
            )
        }.min()
    }

    private fun computeBlock(recursiveTemplate: List<String>, tablesPerRoomType: DoorMapsByRoom): DoorMap {
        val result = mutableMapOf<DoorPair, Long>()
        Orientation.entries.forEach { orientation ->
            val (row, col) = orientation.coords(recursiveTemplate.size)
            val start = Node(
                row = row,
                col = col,
                orientation = orientation
            )
            val distance = findDistance(recursiveTemplate, tablesPerRoomType, listOf(start))
            Orientation.entries.filter { it != orientation }.forEach { others ->
                val (edgeRow, edgeCol) = others.coords(recursiveTemplate.size)
                distance.exitCosts(
                    row = edgeRow,
                    column = edgeCol,
                    side = others,
                    recursiveTemplate = recursiveTemplate,
                    tablesPerRoomType = tablesPerRoomType
                )?.let {result[getKey(orientation, others)] = it }
            }
        }
        return result
    }

    private fun Map<Char, Room>.computeLevel(tablesPerRoomType: DoorMapsByRoom): DoorMapsByRoom {
        return mapValues { (_, room) ->
            computeBlock(
                recursiveTemplate = room.recursiveTemplate,
                tablesPerRoomType = tablesPerRoomType
            )
        }
    }

    private fun findDistance(
        recursiveTemplate: List<String>,
        tablesPerRoomType: DoorMapsByRoom,
        startNodes: List<Node>
    ): Map<Node, Long> {
        val result = mutableMapOf<Node, Long>()

        val queue = PriorityQueue<Pair<Node, Long>>(compareBy { it.second })
        val visited = mutableSetOf<Node>()
        queue.addAll(
            startNodes.map { it to 0L }
        )
        while (queue.isNotEmpty()) {
            val (node, length) = queue.remove()
            if (!visited.add(node)) continue
            result[node] = length
            val (row, col, side) = node

            val type = recursiveTemplate[row][col]
            val costs = tablesPerRoomType.getValue(type)
            Orientation.entries.forEach { direction ->
                val cost = costs[getKey(side, direction)]
                if (cost != null) {
                    val newNode = when (direction) {
                        Orientation.LEFT -> node.copy(col = col - 1, orientation = Orientation.RIGHT)
                        Orientation.RIGHT -> node.copy(col = col + 1, orientation = Orientation.LEFT)
                        Orientation.TOP -> node.copy(row = row - 1, orientation = Orientation.BOTTOM)
                        Orientation.BOTTOM -> node.copy(row = row + 1, orientation = Orientation.TOP)
                    }
                    if (newNode.row in recursiveTemplate.indices && newNode.col in recursiveTemplate.indices) {
                        queue.add(newNode to length + cost + 1)
                    }
                }
            }
        }

        return result
    }

    private fun Map<Node, Long>.exitCosts(
        row: Int,
        column: Int,
        side: Orientation,
        recursiveTemplate: List<String>,
        tablesPerRoomType: DoorMapsByRoom,
    ): Long? {

        val type = recursiveTemplate[row][column]
        val costs = tablesPerRoomType.getValue(type)

        val result = mutableListOf<Long>()
        Orientation.entries.forEach { o ->
            val node = Node(row = row, col = column, orientation = o)
            val costKey = getKey(side, o)
            val nodeCost = this[node] ?: return@forEach
            val nextCosts = costs[costKey] ?: return@forEach
            result.add(nextCosts + nodeCost)
        }
        return result.minOrNull()
    }

    private data class Node(
        val row: Int,
        val col: Int,
        val orientation: Orientation
    )

    private fun List<String>.parseRooms(): Map<Char, Room> {
        val chunks = mutableListOf<List<String>>()
        var input = this
        while (input.isNotEmpty()) {
            val chunk = input.takeWhile { it.isNotEmpty() }
            if (chunk.isNotEmpty()) chunks.add(chunk)
            input = input.drop(chunk.size + 1)
        }

        return chunks.chunked(3).map { (name, rec, mund) ->
            val distances = mund.calculateShortestPaths()
            Room(
                name = name.first().parseRoomName(),
                recursiveTemplate = rec,
                mundaneTemplate = mund,
                distances = distances
            )
        }.associateBy { it.name }
    }

    private fun List<String>.calculateShortestPaths(): DoorMap {
        val result = mutableMapOf<DoorPair, Long>()
        Orientation.entries.forEach { orientation ->
            Orientation.entries.filter { it != orientation }.forEach { targetOrientation ->
                val key = getKey(orientation, targetOrientation)
                if (key !in result) {
                    val shortestPath = calculateShortestPath(
                        from = orientation.coords(size),
                        to = targetOrientation.coords(size)
                    )
                    if (shortestPath != -1L) {
                        result[key] = shortestPath
                    }
                }
            }
        }

        return result
    }

    private fun getKey(orientation: Orientation, other: Orientation): DoorPair {
        return listOf(orientation, other).sortedBy { it.ordinal }.let { it[0] to it[1] }
    }

    private fun List<String>.calculateShortestPath(from: Coords, to: Coords): Long {
        val queue = PriorityQueue<QueueData>(compareBy { it.length })
        queue.add(QueueData(location = from, length = 0))
        val visited = mutableSetOf<Coords>()
        while (queue.isNotEmpty()) {
            val (location, length) = queue.remove()
            if (!visited.add(location)) continue
            if (location == to) return length
            if (this[location.row][location.col] == '.') {
                Orientation.entries.forEach { newDirection ->
                    val newCoords = when (newDirection) {
                        Orientation.LEFT -> location.copy(col = location.col - 1)
                        Orientation.RIGHT -> location.copy(col = location.col + 1)
                        Orientation.TOP -> location.copy(row = location.row - 1)
                        Orientation.BOTTOM -> location.copy(row = location.row + 1)
                    }
                    if (newCoords.withinBounds(size)) queue.add(
                        QueueData(
                            location = newCoords,
                            length = length + 1
                        )
                    )
                }
            }
        }
        return -1
    }

    private fun Coords.withinBounds(size: Int): Boolean {
        return col in 0..<size && row in 0..<size
    }

    private fun String.parseRoomName() = this[6]
    private data class Room(
        val name: Char,
        val recursiveTemplate: List<String>,
        val mundaneTemplate: List<String>,
        val distances: DoorMap
    )

    private enum class Orientation {
        LEFT {
            override fun coords(gridSize: Int) = Coords(row = gridSize / 2, col = 0)
        },
        RIGHT {
            override fun coords(gridSize: Int) = Coords(row = gridSize / 2, col = gridSize - 1)
        },
        TOP {
            override fun coords(gridSize: Int) = Coords(row = 0, col = gridSize / 2)
        },
        BOTTOM {
            override fun coords(gridSize: Int) = Coords(row = gridSize - 1, col = gridSize / 2)
        };

        abstract fun coords(gridSize: Int): Coords
    }

    private data class QueueData(
        val location: Coords,
        val length: Long
    )

    private data class Coords(
        val row: Int,
        val col: Int
    )

    private typealias DoorMapsByRoom = Map<Char, DoorMap>
    private typealias DoorMap = Map<DoorPair, Long>
    private typealias DoorPair = Pair<Orientation, Orientation>
}