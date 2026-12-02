package aoc

import aoc.common.ExecutionSettings
import aoc.common.RunStatus
import aoc.common.Year
import aoc.common.errorPrintln
import aoc.years.y2015.Year2015
import aoc.years.y2016.Year2016
import aoc.years.y2023.Year2023
import aoc.years.y2024.Year2024
import aoc.years.y2025.Year2025
import aoc.years.y2026.Year2026
import utils.toIntList
import java.time.LocalDate
import java.time.Month
import kotlin.system.exitProcess

private val years: Map<Int, () -> Year> = mapOf(
    2015 to ::Year2015,
    2016 to ::Year2016,
    2023 to ::Year2023,
    2024 to ::Year2024,
    2025 to ::Year2025,
    2026 to ::Year2026,
)

private val usage = """
    Usage: Main [options]
      --year <year>     year to run (default: latest AoC year, supported: ${years.keys.joinToString()})
      --day <days>      only run these days, e.g. "1,2,5" (default: all)
      --runs <n>        run each part n times and show min/avg/median/max (default: 1)
      --show-results    show test failure details
      --test-only       only run the sample tests, never load or download the real input
      --verify          compare real-input results with your accepted answers from the puzzle page
      --readme          update this year's results table in README.md (implies --verify)
      --help            show this help
""".trimIndent()

private data class Options(
    val year: Int = latestYear(),
    val days: List<Int> = emptyList(),
    val runs: Int = ExecutionSettings.runs,
    val opaqueResults: Boolean = true,
    val testOnly: Boolean = false,
    val verify: Boolean = false,
    val readme: Boolean = false,
    val help: Boolean = false,
)

fun main(args: Array<String>) {
    val options = runCatching { parseOptions(args) }.getOrElse { error ->
        errorPrintln("${error.message}\n\n$usage")
        exitProcess(1)
    }
    if (options.help) {
        println(usage)
        return
    }

    val year = years[options.year] ?: run {
        errorPrintln("Year ${options.year} is not supported. Supported: ${years.keys.joinToString()}")
        exitProcess(1)
    }

    ExecutionSettings.runs = options.runs
    ExecutionSettings.testOnly = options.testOnly
    ExecutionSettings.verify = options.verify || options.readme
    ExecutionSettings.readme = options.readme
    year().execute(options.days, options.opaqueResults)

    if (RunStatus.failures.isNotEmpty()) {
        errorPrintln("${RunStatus.failures.size} failure(s):\n" + RunStatus.failures.joinToString("\n") { "  - $it" })
        exitProcess(1)
    }
}

private fun parseOptions(args: Array<String>): Options {
    var options = Options()
    val iterator = args.iterator()
    while (iterator.hasNext()) {
        options = when (val arg = iterator.next()) {
            "--year" -> options.copy(year = iterator.intValue(arg))
            "--day" -> options.copy(days = iterator.daysValue(arg))
            "--runs" -> options.copy(runs = iterator.intValue(arg).also { require(it > 0) { "--runs must be at least 1" } })
            "--show-results" -> options.copy(opaqueResults = false)
            "--test-only" -> options.copy(testOnly = true)
            "--verify" -> options.copy(verify = true)
            "--readme" -> options.copy(readme = true)
            "--help", "-h" -> options.copy(help = true)
            else -> throw IllegalArgumentException("Unknown argument: $arg")
        }
    }
    require(!(options.testOnly && options.verify)) { "--test-only and --verify cannot be combined" }
    require(!(options.testOnly && options.readme)) { "--test-only and --readme cannot be combined" }
    return options
}

private fun Iterator<String>.value(option: String): String {
    require(hasNext()) { "$option needs a value" }
    return next()
}

private fun Iterator<String>.intValue(option: String): Int {
    val value = value(option)
    return requireNotNull(value.toIntOrNull()) { "$option needs a number, got \"$value\"" }
}

private fun Iterator<String>.daysValue(option: String): List<Int> {
    val value = value(option)
    return runCatching { value.toIntList() }.getOrElse {
        throw IllegalArgumentException("$option needs a list of days like \"1,2,5\", got \"$value\"")
    }
}

private fun latestYear(): Int = LocalDate.now().let { if (it.month == Month.DECEMBER) it.year else it.year - 1 }
