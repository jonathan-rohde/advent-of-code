package aoc.years.y2026

import aoc.common.Day
import aoc.common.Part
import aoc.common.printResults

fun main() {
    Day05().execute().printResults()
}

private val testInput = """
    [9] [*9] [/2] [1->9] [oct] [bksp]
""".trimIndent()

class Day05 : Day(
    year = 2026,
    day = 5,
    part1 = Part(test = 4268, testInput = testInput, allowNarrowTypes = true),
    part2 = Part(test = 35332647, testInput = testInput, allowNarrowTypes = true),
) {
    override fun part1(input: List<String>): Any {
        val buttons = input.first().parseButtons()
        return solve(buttons, maxPresses = 3).sum()
    }

    override fun part2(input: List<String>): Any {
        val buttons = input.first().parseButtons()
        return solve(buttons, maxDisplay = 9999).sum()
    }
}

private fun solve(buttons: List<Button>, maxDisplay: Int = Int.MAX_VALUE, maxPresses: Int = Int.MAX_VALUE): Set<Int> {
    val queue = ArrayDeque<Pair<Int, Int>>()
    queue.add(0 to 0)
    val result = mutableSetOf<Int>()
    result.add(0)
    while (queue.isNotEmpty()) {
        val (display, press) = queue.removeFirst()
        if (press >= maxPresses) continue
        buttons.forEach { button ->
            val newDisplay = button.press(display)
            if (newDisplay <= maxDisplay && result.add(newDisplay)) {
                queue.add(newDisplay to press + 1)
            }
        }
    }
    return result
}

private val appendNumber = "^[0-9]$".toRegex()
private val swapNumbers = "^([0-9])->([0-9])$".toRegex()
private val buttonPattern = "\\[([0-9*\\->/bkspoct]+)]".toRegex()
private fun String.parseButtons(): List<Button> {
    val matches = buttonPattern.findAll(this)
    return matches.map { it.groupValues[1].parseButton() }.toList()
}

private fun String.parseButton(): Button {
    return when {
        matches(appendNumber) -> Button.Append(toInt())
        startsWith("*") -> Button.Multiply(drop(1).toInt())
        startsWith("/") -> drop(1).toInt().let {
            require(it != 0) { "Divisor should not be 0" }
            Button.Divide(it)
        }
        this == "oct" -> Button.Octal
        this == "bksp" -> Button.Backspace
        else -> {
            val swapMatch = swapNumbers.matchEntire(this)
            if (swapMatch != null) {
                Button.Swap(swapMatch.groupValues[1], swapMatch.groupValues[2])
            } else {
                error("Invalid button: $this")
            }

        }
    }
}

private sealed interface Button {

    fun press(display: Int): Int

    data class Append(val digit: Int) : Button {
        override fun press(display: Int) = display * 10 + digit
    }

    data class Multiply(val factor: Int) : Button {
        override fun press(display: Int) = display * factor
    }

    data class Divide(val divisor: Int) : Button {
        override fun press(display: Int) = display / divisor
    }

    data class Swap(val source: String, val target: String) : Button {
        override fun press(display: Int) = display.toString().replace(source, target).toInt()
    }

    data object Octal : Button {
        override fun press(display: Int) = display.toString(8).toInt()
    }

    data object Backspace : Button {
        override fun press(display: Int) = display / 10
    }
}
