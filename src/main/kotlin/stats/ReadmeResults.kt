package stats

import aoc.common.AnswerCheck
import aoc.common.AnswerStatus
import aoc.common.PartResult
import aoc.common.Result
import aoc.common.downloader.finalDayOf
import java.io.File
import java.time.LocalDate
import kotlin.io.path.Path
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.time.Duration
import kotlin.time.DurationUnit

data class DayRun(val day: Int, val result: Result?)

object ReadmeResults {
    private val readme = Path("README.md")
    private const val ANCHOR = "<!-- aoc-results -->"
    private const val STAR = "⭐"
    private const val WRONG = "❌"
    private const val FAILED = "💥"
    private const val OPEN = "⚪"
    private const val EXTERNAL = "🧩"
    private const val UNVERIFIED = "❔"
    private const val NO_TIME = "–"

    private data class Row(val day: Int, val part1: String, val part2: String, val time1: String, val time2: String)

    fun update(year: Int, runs: List<DayRun>, runCount: Int) {
        val content = if (readme.exists()) readme.readText() else ""
        val existing = parseRows(blockOf(content, year))
        val executed = runs.associate { it.day to it.toRow() }
        val rows = (1..finalDayOf(year)).map { day ->
            executed[day] ?: existing[day] ?: Row(day, OPEN, OPEN, NO_TIME, NO_TIME)
        }
        readme.writeText(replaceBlock(content, year, render(year, rows, runCount)))
        println("README.md updated for $year")
    }

    private fun DayRun.toRow(): Row {
        val result = result ?: return Row(day, FAILED, FAILED, NO_TIME, NO_TIME)
        return Row(
            day = day,
            part1 = status(result.part1, result.answerPart1),
            part2 = status(result.part2, result.answerPart2),
            time1 = result.part1.time(),
            time2 = result.part2.time(),
        )
    }

    private fun status(part: PartResult?, answer: AnswerCheck?): String = when {
        part == null -> EXTERNAL
        answer == null -> UNVERIFIED
        else -> when (answer.status) {
            AnswerStatus.ACCEPTED, AnswerStatus.FINAL_STAR_CLAIMED -> STAR
            AnswerStatus.MISMATCH -> WRONG
            AnswerStatus.NO_ACCEPTED_ANSWER, AnswerStatus.FINAL_STAR_PENDING -> OPEN
        }
    }

    private fun PartResult?.time(): String = this?.median?.format() ?: NO_TIME

    private fun Duration.format(): String = when {
        this < Duration.parse("1ms") -> toString(DurationUnit.MICROSECONDS, 0)
        this < Duration.parse("1s") -> toString(DurationUnit.MILLISECONDS, 1)
        else -> toString(DurationUnit.SECONDS, 2)
    }

    private fun String.toDurationOrZero(): Duration = Duration.parseOrNull(this) ?: Duration.ZERO

    private fun render(year: Int, rows: List<Row>, runCount: Int): String {
        val stars = rows.sumOf { row -> listOf(row.part1, row.part2).count { it == STAR || it == EXTERNAL } }
        val total = rows.fold(Duration.ZERO) { sum, row -> sum + row.time1.toDurationOrZero() + row.time2.toDurationOrZero() }
        return buildString {
            appendLine(startMarker(year))
            appendLine("### $year")
            appendLine()
            appendLine("| Day | Part 1 | Part 2 | Time part 1 | Time part 2 |")
            appendLine("|----:|:------:|:------:|------------:|------------:|")
            rows.forEach { appendLine("| ${it.day} | ${it.part1} | ${it.part2} | ${it.time1} | ${it.time2} |") }
            appendLine("| **Total** | **$stars/${rows.size * 2} $STAR** | | **${total.format()}** | |")
            appendLine()
            appendLine("_Median of $runCount run${if (runCount == 1) "" else "s"} · ${machine()} · Java ${System.getProperty("java.version")} · updated ${LocalDate.now()}_")
            append(endMarker(year))
        }
    }

    private fun parseRows(block: String?): Map<Int, Row> =
        block.orEmpty().lines().mapNotNull { line ->
            val cells = line.trim().removePrefix("|").removeSuffix("|").split("|").map { it.trim() }
            val day = cells.firstOrNull()?.toIntOrNull() ?: return@mapNotNull null
            if (cells.size < 5) return@mapNotNull null
            Row(day, cells[1], cells[2], cells[3], cells[4])
        }.associateBy { it.day }

    private fun startMarker(year: Int) = "<!-- aoc:$year:start -->"
    private fun endMarker(year: Int) = "<!-- aoc:$year:end -->"

    private fun blockRange(content: String, year: Int): IntRange? {
        val start = content.indexOf(startMarker(year)).takeIf { it >= 0 } ?: return null
        val end = content.indexOf(endMarker(year), start).takeIf { it >= 0 } ?: return null
        return start until end + endMarker(year).length
    }

    private fun blockOf(content: String, year: Int): String? = blockRange(content, year)?.let(content::substring)

    private fun replaceBlock(content: String, year: Int, block: String): String {
        blockRange(content, year)?.let { return content.replaceRange(it, block) }

        val otherYears = Regex("<!-- aoc:(\\d+):start -->").findAll(content)
            .map { it.groupValues[1].toInt() to it.range.first }
            .toList()
        val olderYear = otherYears.filter { it.first < year }.minByOrNull { it.second }
        val newerYearEnd = otherYears.filter { it.first > year }
            .mapNotNull { (other, _) -> blockRange(content, other)?.last }
            .maxOrNull()
        return when {
            olderYear != null -> content.replaceRange(olderYear.second, olderYear.second, "$block\n\n")
            newerYearEnd != null -> content.replaceRange(newerYearEnd + 1, newerYearEnd + 1, "\n\n$block")
            ANCHOR in content -> content.replace(ANCHOR, "$ANCHOR\n\n$block")
            else -> content.trimEnd() + "\n\n## Results\n\n$ANCHOR\n\n$block\n"
        }
    }

    private fun machine(): String =
        System.getenv("AOC_MACHINE")
            ?: cpuName()
            ?: "${System.getProperty("os.name")} ${System.getProperty("os.arch")}"

    private fun cpuName(): String? = runCatching {
        when {
            System.getProperty("os.name").startsWith("Mac") ->
                ProcessBuilder("sysctl", "-n", "machdep.cpu.brand_string").start().inputStream.bufferedReader().readText().trim()
            File("/proc/cpuinfo").exists() ->
                File("/proc/cpuinfo").readLines().firstOrNull { it.startsWith("model name") }?.substringAfter(":")?.trim()
            else -> null
        }
    }.getOrNull()?.takeIf { it.isNotBlank() }
}
