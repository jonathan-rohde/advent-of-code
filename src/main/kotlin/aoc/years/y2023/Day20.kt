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

//    override fun part2(input: List<String>): Any {
//        val machine = input.map { Module.fromString(it) }.associate {
//            when (it) {
//                is Module.Broadcast -> "broadcaster" to it
//                is Module.Conjunction -> it.name to it
//                is Module.FlipFlop -> it.name to it
//            }
//        }
//        machine.init()
//
//        return machine.pressButton(Int.MAX_VALUE)
//            .let { it.getValue(Pulse.LOW) to it.getValue(Pulse.HIGH) }
//            .let { (low, high) -> low.toLong() * high.toLong() }
//    }

    private fun Map<String, Module>.pressButton(times: Int): Map<Pulse, Int> {
        val result = mutableMapOf(Pulse.LOW to 0, Pulse.HIGH to 0)

        (1..times).forEach { runs ->
            val queue = ArrayDeque(listOf(Triple("broadcaster", Pulse.LOW, "button")))
            while (queue.isNotEmpty()) {
                val (module, pulse, predecessor) = queue.removeFirst()
                result[pulse] = result.getValue(pulse) + 1
                val current = get(module) ?: run {
                    if (pulse == Pulse.LOW) println(runs)
                    continue
                }
                when (current) {
                    is Module.Broadcast -> {
                        queue.addAll(current.targets.map { Triple(it, pulse, current.name) })
                    }
                    is Module.Conjunction -> {
                        current.memory[predecessor] = pulse
                        if (current.memory.values.all { it == Pulse.HIGH }) {
                            queue.addAll(current.targets.map { Triple(it, Pulse.LOW, current.name) })
                        } else {
                            queue.addAll(current.targets.map { Triple(it, Pulse.HIGH, current.name) })
                        }
                    }
                    is Module.FlipFlop -> {
                        if (pulse == Pulse.LOW) {
                            current.enabled = !current.enabled
                            val sendPulse = if (current.enabled) Pulse.HIGH else Pulse.LOW
                            queue.addAll(current.targets.map { Triple(it, sendPulse, current.name) })
                        }
                    }
                }
            }
        }

        return result
    }

    private fun Map<String, Module>.init() {
        entries.forEach { (key, value) ->
            when (value) {
                is Module.FlipFlop -> {
                    value.targets.forEach { t ->
                        val target = this[t]
                        (target as? Module.Conjunction)?.memory[key] = Pulse.LOW
                    }
                }
                is Module.Conjunction -> {
                    value.targets.forEach { t ->
                        val target = this[t]
                        (target as? Module.Conjunction)?.memory[key] = Pulse.LOW
                    }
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

    private sealed class Module(val name: String) {
        class FlipFlop(var enabled: Boolean = false, n: String, val targets: List<String>) : Module(n)
        class Conjunction(val memory: MutableMap<String, Pulse>, n: String, val targets: List<String>) : Module(n)
        class Broadcast(val targets: List<String>): Module("broadcaster")

        companion object {
            fun fromString(line: String): Module {
                return when {
                    line.startsWith("broadcaster") -> {
                        Broadcast(line.substringAfter("-> ").split(", "))
                    }
                    line.startsWith("&") -> {
                        Conjunction(
                            memory = mutableMapOf<String, Pulse>().withDefault { Pulse.LOW },
                            n = line.parseName(),
                            targets = line.substringAfter("-> ").split(", ")
                        )
                    }
                    line.startsWith("%") -> {
                        FlipFlop(
                            enabled = false,
                            n = line.parseName(),
                            targets = line.substringAfter("-> ").split(", ")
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
