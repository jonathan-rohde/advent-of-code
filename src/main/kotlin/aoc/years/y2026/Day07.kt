package aoc.years.y2026

import aoc.common.Day
import aoc.common.Part
import aoc.common.printResults
import kotlin.collections.contains
import kotlin.collections.forEach

fun main() {
    Day07().execute().printResults()
}

private val testInput = """
    A is at 10606,13707
    B is +17,-161 from A
    C is -91,+60 from D
    E is at 10379,13888
    G is +0,-0 from H
    SHOVEL is between F and C
    F is at 9960,13817
    D is between E and B
""".trimIndent()

class Day07 : Day(
    year = 2026,
    day = 7,
    part1 = Part(test = "10185,13797", testInput = testInput),
    part2 = Part(test = null, testInput = testInput),
) {
    override fun part1(input: List<String>): Any {
        val commands = input.parseCommands()
        return commands.solve("SHOVEL").let {
            "${it.first},${it.second}"
        }
    }

    override fun part2(input: List<String>): Any {
        val commands = input.parseCommands()
        return commands.solve("X").let {
            "${it.first},${it.second}"
        }
    }
}

private fun MutableMap<String, Pair<Int, Int>>.addValueAndCheck(target: String, action: () -> Pair<Int, Int>) {
    val newValue = action()
    printMismatch(target, newValue)
    this[target] = newValue
}

private fun Map<String, List<Command>>.solve(target: String, cache: MutableMap<String, Pair<Int, Int>> = mutableMapOf()): Pair<Int, Int> {
    val queue = ArrayDeque<Pair<String, Command>>()
    queue.addAll(this.entries.flatMap { (key, value) -> value.map { (key to it) } }.flatMap { it.createAllResolutions() })

    var loopDetection: Pair<String, Command>? = null

    while (queue.isNotEmpty()) {
        val (item, command) = queue.removeFirst()
        if (loopDetection == item to command) break
        if (loopDetection == null) loopDetection = item to command

        when (command) {
            is Command.Location -> {
                cache.addValueAndCheck(item) { command.x to command.y }
                loopDetection = null
            }

            is Command.Between -> {
                if (command.a in cache && command.b in cache) {
                    val cacheA = cache[command.a]!!
                    val cacheB = cache[command.b]!!
                    cache.addValueAndCheck(item) {
                        (cacheA.first + ((cacheB.first - cacheA.first) / 2)) to cacheA.second + ((cacheB.second - cacheA.second) / 2)
                    }
                    loopDetection = null
                } else {
                    queue.add(item to command)
                }
            }

            is Command.Distance -> {
                val cacheTarget = cache[command.target]
                if (cacheTarget != null) {
                    cache.addValueAndCheck(item) {
                        cacheTarget.first + command.xOffset to cacheTarget.second + command.yOffset
                    }
                    loopDetection = null
                } else {
                    queue.add(item to command)
                }
            }

            is Command.Mirror -> {
                val cacheA = cache[command.a]
                val cacheB = cache[command.b]
                if (cacheA != null && cacheB != null) {
                    if (item in cache) {
                        loopDetection = null
                        continue
                    }
                    cache.addValueAndCheck(item) {
                        cacheB.first + (cacheB.first - cacheA.first) to cacheB.second + (cacheB.second - cacheA.second)
                    }
                    loopDetection = null
                } else {
                    queue.add(item to command)
                }
            }
        }
    }

    return cache[target]
        ?: if (cache.size > 30) {
            solveForUnknown(target, cache)
        } else 0 to 0
}

private fun Map<String, List<Command>>.createIndex(): MutableMap<String, MutableList<Pair<String, Command>>> {
    val fullMap = mutableMapOf<String, MutableList<Pair<String, Command>>>()
    entries.forEach { (key, commands) ->
        commands.forEach { command ->
            when (command) {
                is Command.Location -> {
                    fullMap.computeIfAbsent(key) { mutableListOf() }
                        .add(key to command)
                }
                is Command.Distance -> {
                    fullMap.computeIfAbsent(key) { mutableListOf() }.add(key to command)
                    fullMap.computeIfAbsent(command.target) { mutableListOf() }.add(key to command)
                }
                is Command.Between -> {
                    fullMap.computeIfAbsent(key) { mutableListOf() }.add(key to command)
                    fullMap.computeIfAbsent(command.a) { mutableListOf() }.add(key to command)
                    fullMap.computeIfAbsent(command.b) { mutableListOf() }.add(key to command)
                }
                is Command.Mirror -> {
                    error("Should not be there")
                }
            }
        }
    }
    return fullMap
}

private class LGS {
    private val unknowns: MutableSet<String> = mutableSetOf<String>()
    private val cache: MutableMap<String, Pair<Int, Int>>
    private val visited: MutableSet<Pair<String, Command>> = mutableSetOf<Pair<String, Command>>()
    private val columnIndex by lazy { unknowns.sorted().mapIndexed { index, variable -> variable to index }.toMap() }

    constructor(target: String, input: MutableMap<String, MutableList<Pair<String, Command>>>, cache: MutableMap<String, Pair<Int, Int>>) {
        this.cache = cache
        val queue = ArrayDeque<String>()
        queue.add(target)

        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (current in cache) continue
            unknowns.add(current)
            val commands = input[current]!!
            commands.forEach { command ->
                if (visited.add(command)) {
                    val relation = command.getRelation()
                    queue.addAll(relation)
                }
            }
        }
    }

    fun init(): Array<EliminationRow> {
        return visited.map {
                (item, command) ->
            when (command) {
                is Command.Between -> {
                    val coefficients = LongArray(unknowns.size) { 0 }

                    val (x, y) = if (item in cache) {
                        coefficients[columnIndex[command.a]!!] = -1
                        coefficients[columnIndex[command.b]!!] = -1
                        -2 * cache[item]!!.first to -2 * cache[item]!!.second
                    } else if (command.a in cache){
                        coefficients[columnIndex[item]!!] = 2
                        coefficients[columnIndex[command.b]!!] = -1
                        cache[command.a]!!.first to cache[command.a]!!.second
                    } else if (command.b in cache) {
                        coefficients[columnIndex[item]!!] = 2
                        coefficients[columnIndex[command.a]!!] = -1
                        cache[command.b]!!.first to cache[command.b]!!.second
                    } else {
                        coefficients[columnIndex[item]!!] = 2
                        coefficients[columnIndex[command.a]!!] = -1
                        coefficients[columnIndex[command.b]!!] = -1
                        0 to 0
                    }

                    EliminationRow(
                        coefficients = coefficients,
                        x = x.toLong(),
                        y = y.toLong()
                    )
                }
                is Command.Distance -> {
                    val coefficients = LongArray(unknowns.size) { 0 }

                    val (x, y) = if (item in cache) {
                        coefficients[columnIndex[command.target]!!] = -1
                        cache[item]!!.let { (x, y) ->
                            command.xOffset - x to command.yOffset - y
                        }
                    } else if (command.target in cache) {
                        coefficients[columnIndex[item]!!] = 1
                        cache[command.target]!!.let { (x, y) ->
                            command.xOffset + x to command.yOffset + y
                        }
                    } else {
                        coefficients[columnIndex[item]!!] = 1
                        coefficients[columnIndex[command.target]!!] = -1
                        command.xOffset to command.yOffset
                    }

                    EliminationRow(
                        coefficients = coefficients,
                        x = x.toLong(),
                        y = y.toLong()
                    )
                }
                is Command.Location -> error("Cannot occur")
                is Command.Mirror -> error("Cannot occur")
            }
        }.toTypedArray()
    }

    fun solve(): Array<EliminationRow> {
        val rows = init()
        var pivotRow = 0
        val freeVariables = mutableListOf<Int>()
        columnIndex.forEach { variable, index ->
            val nonZeroRow = (pivotRow..(rows.lastIndex)).firstOrNull {
                rows[it].coefficients[index] != 0L
            }
            if (nonZeroRow != null) {
                // swap to pivot
                val tmp = rows[pivotRow]
                rows[pivotRow] = rows[nonZeroRow]
                rows[nonZeroRow] = tmp

                //Jordan
                rows.forEachIndexed { rowIndex, row ->
                    if (rowIndex != pivotRow) {
                        row.multiplyPivot(rows[pivotRow], index)

                        val gcd = (row.coefficients.toList() + row.x + row.y).gcd()
                        if (gcd != 0L) {
                            row.coefficients.forEachIndexed { cIndex, lng -> row.coefficients[cIndex] /= gcd }
                            row.x /= gcd
                            row.y /= gcd
                        }
                    }
                }

                pivotRow++
            } else {
                freeVariables += index
            }
        }
        return rows
    }

    fun determine(target: String): Pair<Int, Int> {
        val rows = solve()
        val xColumnIndex = columnIndex[target]!!
        val matchRow = rows.first {
            it.coefficients[xColumnIndex] != 0L
        }
        require(matchRow.coefficients.count { lng ->
            lng != 0L
        } == 1)

        val coefficient = matchRow.coefficients[xColumnIndex]
        return ((matchRow.x / coefficient).toInt() to (matchRow.y / coefficient).toInt()).takeIf { (x, y) ->
            x * coefficient == matchRow.x && y * coefficient == matchRow.y
        } ?: error("Off by a bit")
    }
}

private fun Map<String, List<Command>>.solveForUnknown(target: String, cache: MutableMap<String, Pair<Int, Int>>): Pair<Int, Int> {
    return LGS(target, createIndex(), cache).determine(target)
}

private fun Pair<String, Command>.getRelation(): Set<String> {
    val (item, command) = this
    return when (command) {
        is Command.Between -> setOf(item, command.a, command.b)
        is Command.Distance -> setOf(item, command.target)
        is Command.Location -> emptySet()
        is Command.Mirror -> setOf(item, command.a, command.b)
    }
}

private fun Pair<String, Command>.createAllResolutions(): List<Pair<String, Command>> {
    val (item, command) = this
    return when (command) {
        is Command.Location -> {
            listOf(this)
        }

        is Command.Between -> {
            listOf(
                this,
                command.a to Command.Mirror(command.b, item),
                command.b to Command.Mirror(command.a, item),
            )
        }

        is Command.Distance -> {
            listOf(
                this,
                command.target to Command.Distance(-command.xOffset, -command.yOffset, item)
            )
        }

        is Command.Mirror -> {
            error("Should not happen")
        }
    }
}

private fun Map<String, Pair<Int, Int>>.printMismatch(item: String, value: Pair<Int, Int>) {
    if (item in this) {
        if (value != this[item]) {
            println("Item $item already in cache!!!! with value ${this[item]} and replaced with $value")
        }
    }
}

private fun List<String>.parseCommands(): Map<String, List<Command>> =
    map { it.parseCommand() }.groupBy { it.first }.mapValues { (_, value) -> value.map { it.second } }

private val locationPattern = "([A-Z]+) is at (\\d+),(\\d+)".toRegex()
private val distancePattern = "([A-Z]+) is ([+\\-]\\d+),([+\\-]\\d+) from ([A-Z]+)".toRegex()
private val betweenPattern = "([A-Z]+) is between ([A-Z]+) and ([A-Z]+)".toRegex()
private fun String.parseCommand(): Pair<String, Command> {
    return when {
        this.contains("is at") -> {
            locationPattern.matchEntire(this)!!.destructured.let { (item, x, y) ->
                item to Command.Location(x.toInt(), y.toInt())
            }
        }

        this.contains("from") -> {
            distancePattern.matchEntire(this)!!.destructured.let { (item, offsetX, offsetY, target) ->
                item to Command.Distance(offsetX.toInt(), offsetY.toInt(), target)
            }
        }

        this.contains("between") -> {
            betweenPattern.matchEntire(this)!!.destructured.let { (item, a, b) ->
                item to Command.Between(a, b)
            }
        }

        else -> error("Unknown command")
    }
}

private sealed interface Command {
    data class Location(val x: Int, val y: Int) : Command
    data class Distance(val xOffset: Int, val yOffset: Int, val target: String) : Command
    data class Between(val a: String, val b: String) : Command
    data class Mirror(val a: String, val b: String): Command
}

private data class Result(
    val part1: Pair<Int, Int>,
    val part2: Pair<Int, Int>
)

private data class EliminationRow(
    val coefficients: LongArray,
    var x: Long,
    var y: Long
)

private fun EliminationRow.multiplyPivot(pivot: EliminationRow, column: Int) {
    require(coefficients.size == pivot.coefficients.size)
    val p = pivot.coefficients[column]
    val f = coefficients[column]
    if (f != 0L) {
        coefficients.forEachIndexed { index, lng ->
            coefficients[index] = p * lng - f * pivot.coefficients[index]
        }
        this.x =  p * this.x - f * pivot.x
        this.y =  p * this.y - f * pivot.y
    }
}


private fun List<Long>.gcd(): Long {
    require(isNotEmpty()) { "List must not be empty" }
    var result = this[0]
    for (i in 1..lastIndex) {
        var num1 = result
        var num2 = this[i]
        while (num2 != 0L) {
            val temp = num2
            num2 = num1 % num2
            num1 = temp
        }
        result = num1
    }
    return result
}
