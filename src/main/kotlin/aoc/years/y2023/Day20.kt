package aoc.years.y2023

import aoc.common.Day
import aoc.common.Part
import aoc.common.printResults

fun main() {
    Day20().execute().printResults()
}

private val testInput = """
    broadcaster -> a, b, c
    %a -> b
    %b -> c
    %c -> inv
    &inv -> a
""".trimIndent()

class Day20 : Day(
    year = 2023,
    day = 20,
    part1 = Part(test = 32000000L, testInput = testInput),
    part2 = Part(test = null, testInput = testInput),
) {
    override fun part1(input: List<String>): Any {
        val machine = input.map { Module.fromString(it) }.associate {
            when (it) {
                is Module.Broadcast -> "broadcaster" to it
                is Module.Conjunction -> it.name to it
                is Module.FlipFlop -> it.name to it
            }
        }
        machine.init()

        return machine.pressButton(1000)
            .let { it.getValue(Pulse.LOW) to it.getValue(Pulse.HIGH) }
            .let { (low, high) -> low.toLong() * high.toLong() }
    }

    override fun part2(input: List<String>): Any {
        return -1L
    }

    private fun Map<String, Module>.pressButton(times: Int): Map<Pulse, Int> {
        val result = mutableMapOf(Pulse.LOW to 0, Pulse.HIGH to 0)

        (1..1000).forEach { _ ->
            var queue = ArrayDeque(listOf("broadcaster"))
            while (queue.isNotEmpty()) {
                val current = getValue(queue.removeFirst())
                when (current) {
                    is Module.Broadcast -> queue.addAll(current.targets)
                    is Module.Conjunction -> TODO()
                    is Module.FlipFlop -> TODO()
                }
            }
        }

        return result
    }

    private fun Map<String, Module>.init() {
        entries.forEach { (key, value) ->
            when (value) {
                is Module.FlipFlop -> {
                    val target = this[value.target]
                    (target as? Module.Conjunction)?.memory[key] = Pulse.LOW
                }
                is Module.Conjunction -> {
                    val target = this[value.target]
                    (target as? Module.Conjunction)?.memory[key] = Pulse.LOW
                }
                is Module.Broadcast -> {
                    value.targets.forEach { t ->
                        val target = this[t]
                        (target as? Module.Conjunction)?.memory[key] = Pulse.LOW
                    }

                }
            }
        }
    }

    private sealed interface Module {
        class FlipFlop(var enabled: Boolean = false, val name: String, val target: String) : Module
        class Conjunction(val memory: MutableMap<String, Pulse>, val name: String, val target: String) : Module
        class Broadcast(val targets: List<String>): Module

        companion object {
            fun fromString(line: String): Module {
                return when {
                    line.startsWith("broadcaster") -> {
                        Broadcast(line.substringAfter("-> ").split(", "))
                    }
                    line.startsWith("&") -> {
                        Conjunction(
                            memory = mutableMapOf<String, Pulse>().withDefault { Pulse.LOW },
                            name = line.parseName(),
                            target = line.parseTarget()
                        )
                    }
                    line.startsWith("%") -> {
                        FlipFlop(
                            enabled = false,
                            name = line.parseName(),
                            target = line.parseTarget()
                        )
                    }
                    else -> error("invalid line")
                }
            }

            private fun String.parseName(): String = drop(1).takeWhile { it != ' ' }
            private fun String.parseTarget(): String = takeLastWhile { it != ' ' }
        }
    }

    private enum class Pulse {
        LOW, HIGH
    }
}
