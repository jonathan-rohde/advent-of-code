package aoc.years.y2016

import aoc.common.Day
import aoc.common.Part
import aoc.common.printResults
import java.util.PriorityQueue

fun main() {
    Day11().execute().printResults()
}

private val testInput = """
    The first floor contains a hydrogen-compatible microchip and a lithium-compatible microchip.
    The second floor contains a hydrogen generator.
    The third floor contains a lithium generator.
    The fourth floor contains nothing relevant.
""".trimIndent()

class Day11 : Day(
    year = 2016,
    day = 11,
    part1 = Part(test = 11, testInput = testInput),
    part2 = Part(test = null, testInput = testInput),
) {
    override fun part1(input: List<String>): Any {
        return input.parse().solve()

    }

    override fun part2(input: List<String>): Any {
        val items = input.parse().toMutableMap()
        listOf("elerium generator", "elerium-compatible microchip", "dilithium generator", "dilithium-compatible microchip")
            .forEach { items[it] = 1 }
        return items.solve()
    }
}

private fun List<String>.parse(): Map<String, Int> {
    return listOf(1 to this[0].parseFloor() + "E",
        2 to this[1].parseFloor(),
        3 to this[2].parseFloor(),
        4 to this[3].parseFloor()).flatMap { (floor, items) ->
        items.map { item ->
            item to floor
        }
    }.toMap()
}

private fun Map<String, Int>.solve(): Int {
    val items = this
    val queue = PriorityQueue<Pair<Map<String, Int>, Int>>(compareBy { it.second })
    queue.add(items to 0)
    val visited = mutableSetOf<List<Pair<Int, Int>>>()
    visited.add(items.toVisited())

    while (queue.isNotEmpty()) {
        val (state, steps) = queue.remove()

        val elevatorFloor = state.getValue("E")
        val elementsOnFloor = state.filter { it.value == elevatorFloor && it.key != "E" }.map { it.key }
        listOf(1, -1).forEach { direction ->
            elementsOnFloor.forEach { movablePart1 ->
                elementsOnFloor.forEach { movablePart2 ->
                    state.move(direction, movablePart1, movablePart2)?.let {
                        if (it.finished()) return steps + 1

                        if (visited.add(it.toVisited())) {
                            queue.add(it to steps + 1)
                        }
                    }
                }
            }

        }
    }

    error("Unable to solve")
}

private fun Map<String, Int>.move(direction: Int, part1: String, part2: String): Map<String, Int>? {
    val from = getValue("E")
    val to = from + direction
    if (to !in 1..4) return null
    val nextState = map {
        it.key to when (it.key) {
            part1 -> to
            part2 -> to
            "E" -> to
            else -> it.value
        }
    }.toMap()

    return nextState.takeIf { it.isValid() }
}

private fun Map<String, Int>.toVisited(): List<Pair<Int, Int>> {
    return entries.filter { it.key != "E" }.sortedBy { it.key }.windowed(size = 2, step = 2)
        .map { (generator, chip) ->
            generator.value to chip.value
        }.sortedWith(compareBy({it.first }, {it.second})) + (getValue("E") to 0)
}

private fun Map<String, Int>.finished() = all { it.value == 4 }
private fun Map<String, Int>.isValid(): Boolean {
    return entries.filter { it.key.contains("microchip") }
        .all { (item, floor) ->
            val generatorName = item.substringBefore("-compatible microchip") + " generator"
            val otherGeneratorOnFloor = getValue(generatorName)
            if (floor == otherGeneratorOnFloor) true
            else {
                entries.none { it.key.contains("generator") && it.value == floor }
            }
        }
}


private val moduleRegex = "([a-z]+ generator)|([a-z]+-compatible microchip)".toRegex()
private fun String.parseFloor(): List<String> {
    if (contains("nothing relevant")) return listOf()

    val matches = moduleRegex.findAll(this).toList()
    return matches.map { match ->
        match.groupValues.first { it.isNotEmpty() }
    }
}
