package aoc.years.y2016

import aoc.common.Day
import aoc.common.Part
import aoc.common.printResults
import kotlin.collections.getValue

fun main() {
    Day12().execute().printResults()
}

private val testInput = """
    cpy 41 a
    inc a
    inc a
    dec a
    jnz a 2
    dec a
""".trimIndent()

class Day12 : Day(
    year = 2016,
    day = 12,
    part1 = Part(test = 42, testInput = testInput, allowNarrowTypes = true),
    part2 = Part(test = null, testInput = testInput, allowNarrowTypes = true),
) {
    override fun part1(input: List<String>): Any {
        val program = input.parse()
        return createRegisters().runProgram(program)[0]
    }

    override fun part2(input: List<String>): Any {
        val program = input.parse()
        val registers = createRegisters()
        registers[2] = 1
        return registers.runProgram(program)[0]
    }
}

private fun createRegisters(): IntArray {
    return IntArray(4) { 0 }
}

private fun IntArray.runProgram(program: List<Instruction>): IntArray {
    var pointer = 0
    while (pointer in program.indices) {
        val instruction = program[pointer]
        when (instruction) {
            is Instruction.Copy -> {
                this[instruction.registerY] = this[instruction.registerX]
                pointer++
            }
            is Instruction.CopyConstant -> {
                this[instruction.registerY] = instruction.value
                pointer++
            }
            is Instruction.Inc -> {
                this[instruction.register] += 1
                pointer++
            }
            is Instruction.Dec -> {
                this[instruction.register] -= 1
                pointer++
            }
            is Instruction.Jump -> {
                if (this[instruction.registerX] == 0) {
                    pointer++
                } else {
                    pointer += instruction.value
                }
            }
            is Instruction.JumpConstant -> {
                if (instruction.constant == 0) {
                    pointer++
                } else {
                    pointer += instruction.value
                }
            }
        }
    }
    return this
}

private fun List<String>.parse() = map { it.parse() }

private fun String.parse(): Instruction {
    return when {
        startsWith("cpy") -> {
            val (x, y) = substring(4).trim().split(" ")
            x.toIntOrNull()
                ?.let {
                    Instruction.CopyConstant(it, y[0] - 'a')
                }
                ?: Instruction.Copy(x[0] - 'a', y[0] - 'a')

        }
        startsWith("inc") -> {
            Instruction.Inc(substring(4).trim()[0] - 'a')
        }
        startsWith("dec") -> {
            Instruction.Dec(substring(4).trim()[0] - 'a')
        }
        startsWith("jnz") -> {
            val (x, y) = substring(4).split(" ")
            x.toIntOrNull()
                ?.let {
                    Instruction.JumpConstant(it, y.toInt())
                }
                ?: Instruction.Jump(x[0] - 'a', y.toInt())
        }
        else -> error("Unable to parse")
    }
}

private sealed interface Instruction {
    data class Copy(val registerX: Int, val registerY: Int): Instruction
    data class CopyConstant(val value: Int, val registerY: Int): Instruction
    data class Inc(val register: Int): Instruction
    data class Dec(val register: Int): Instruction
    data class Jump(val registerX: Int, val value: Int): Instruction
    data class JumpConstant(val constant: Int, val value: Int): Instruction
}