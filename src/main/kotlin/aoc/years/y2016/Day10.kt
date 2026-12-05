package aoc.years.y2016

import aoc.common.Day
import aoc.common.Part
import aoc.common.printResults

fun main() {
    Day10().execute().printResults()
}

private val testInput = """
    value 5 goes to bot 2
    bot 2 gives low to bot 1 and high to bot 0
    value 3 goes to bot 1
    bot 1 gives low to output 1 and high to bot 0
    bot 0 gives low to output 2 and high to output 0
    value 2 goes to bot 2
""".trimIndent()

class Day10 : Day(
    year = 2016,
    day = 10,
    part1 = Part(test = 2, testInput = testInput, testParams = 2 to 5, params = 17 to 61, allowNarrowTypes = true),
    part2 = Part(test = 30, testInput = testInput, allowNarrowTypes = true),
) {
    override fun part1(input: List<String>, limit: Int, params: Any?): Any {
        val commands = input.parseCommands()
        return runCommands(commands) { bots ->
            bots.entries.find { it.value == params }?.key
        }.botIndex!!
    }

    override fun part2(input: List<String>): Any {
        val commands = input.parseCommands()
        val outputs = runCommands(commands).outputs
        return outputs[0]!! * outputs[1]!! * outputs[2]!!
    }
}

private fun runCommands(commands: List<Command>, afterCommand: ((bots: MutableMap<Int, Pair<Int?, Int?>>) -> Int?)? = null): Result {
    val remainingCommands = commands.toMutableList()
    val bots = mutableMapOf<Int, Pair<Int?, Int?>>()
    val outputs = mutableMapOf<Int, Int>()

    while (remainingCommands.isNotEmpty()) {
        val nextCommand = remainingCommands.first { it.canApply(bots, outputs) }
        nextCommand.apply(bots, outputs)
        remainingCommands.remove(nextCommand)

        val match = afterCommand?.invoke(bots)
        if (match != null) {
            return Result.forBot(match)
        }
    }

    if (afterCommand != null) error("After command never matched")
    return Result.forOutput(outputs)
}

private fun List<String>.parseCommands(): List<Command> {
    return map { it.parseCommand() }
}

private val valuePattern = "value (\\d+) goes to bot (\\d+)".toRegex()
private val botPattern = "bot (\\d+) gives low to (bot|output) (\\d+) and high to (bot|output) (\\d+)".toRegex()
private fun String.parseCommand(): Command {
    val valueMatch = valuePattern.matchEntire(this)
    if (valueMatch != null) {
        return Command.Income(value = valueMatch.groupValues[1].toInt(), bot = valueMatch.groupValues[2].toInt())
    }
    val botMatch = botPattern.matchEntire(this)
    if (botMatch != null) {
        val (bot, lowDir, lowValue, highDir, highValue) = botMatch.destructured
        return Command.Handover(
            bot = bot.toInt(),
            low = lowValue.toInt().let {
                if (lowDir == "bot") Direction.Bot(it) else Direction.Output(it)
            },
            high = highValue.toInt().let {
                if (highDir == "bot") Direction.Bot(it) else Direction.Output(it)
            }
        )
    }
    error("Could not parse command: $this")
}

private sealed interface Command {
    fun canApply(bots: MutableMap<Int, Pair<Int?, Int?>>, outputs: MutableMap<Int, Int>): Boolean
    fun apply(bots: MutableMap<Int, Pair<Int?, Int?>>, outputs: MutableMap<Int, Int>)
    class Income(val value: Int, val bot: Int) : Command {
        override fun canApply(bots: MutableMap<Int, Pair<Int?, Int?>>, outputs: MutableMap<Int, Int>): Boolean {
            val (low, high) = bots.initBot(bot)
            return low == null || high == null
        }

        override fun apply(bots: MutableMap<Int, Pair<Int?, Int?>>, outputs: MutableMap<Int, Int>) {
            val oldBotValue = bots.initBot(bot)
            bots[bot] = getNewPair(value, oldBotValue)
        }
    }
    class Handover(val bot: Int, val low: Direction, val high: Direction): Command {
        override fun canApply(bots: MutableMap<Int, Pair<Int?, Int?>>, outputs: MutableMap<Int, Int>): Boolean {
            val (lowBotValue, highBotValue) = bots.initBot(bot)
            if (lowBotValue == null || highBotValue == null) return false
            if (low is Direction.Bot) {
                val (lower, higher) = bots.initBot(low.botId)
                if (lower != null && higher != null) return false
            } else if (low is Direction.Output) {
                if (low.outcomeId in outputs) return false
            }
            if (high is Direction.Bot) {
                val (lower, higher) = bots.initBot(high.botId)
                if (lower != null && higher != null) return false
            } else if (high is Direction.Output) {
                if (high.outcomeId in outputs) return false
            }
            return true
        }

        override fun apply(bots: MutableMap<Int, Pair<Int?, Int?>>, outputs: MutableMap<Int, Int>) {
            val (sourceLow, sourceHigh) = bots.initBot(bot)
            when (low) {
                is Direction.Bot -> {
                    val target = bots.initBot(low.botId)
                    bots[low.botId] = getNewPair(sourceLow!!, target)
                }
                is Direction.Output -> {
                    outputs[low.outcomeId] = sourceLow!!

                }
            }
            when (high) {
                is Direction.Bot -> {
                    val target = bots.initBot(high.botId)
                    bots[high.botId] = getNewPair(sourceHigh!!, target)
                }
                is Direction.Output -> {
                    outputs[high.outcomeId] = sourceHigh!!

                }
            }
            bots[bot] = null to null
        }
    }
}

private sealed interface Direction {
    class Bot(val botId: Int): Direction
    class Output(val outcomeId: Int): Direction
}

private fun MutableMap<Int, Pair<Int?, Int?>>.initBot(botId: Int): Pair<Int?, Int?> {
    return computeIfAbsent(botId) { Pair(null, null) }
}

private fun getNewPair(newValue: Int, oldValues: Pair<Int?, Int?>): Pair<Int?, Int?> {
    val values = ArrayList<Int?>()
    values += newValue
    values += oldValues.first
    values += oldValues.second
    values.sortBy { it }
    require(values[0] == null) { "Something went wrong, got three non-null values: $values" }
    return values[1] to values[2]
}

private data class Result(
    val botIndex: Int?,
    val outputs: Map<Int, Int>
) {
    companion object {
        fun forBot(botId: Int): Result {
            return Result(botId, emptyMap())
        }

        fun forOutput(outputs: Map<Int, Int>): Result {
            return Result(null, outputs)
        }
    }
}