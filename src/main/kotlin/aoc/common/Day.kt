package aoc.common

import aoc.common.downloader.Answers
import aoc.common.downloader.answerProvider
import aoc.common.downloader.finalDayOf
import aoc.common.downloader.inputDataProvider
import kotlin.time.Duration
import kotlin.time.TimedValue
import kotlin.time.measureTimedValue

data class Part(
    val test: Any? = null,
    val testInput: String = "",
    val testLimit: Int = 0,
    val limit: Int = 0,
    val testParams: Any? = null,
    val params: Any? = null,
    val solvedExternally: Boolean = false,
    val allowNarrowTypes: Boolean = false,
)

internal const val SOLVED_EXTERNALLY = "solved externally"

internal val Part?.isSolvedExternally: Boolean get() = this?.solvedExternally == true

abstract class Day(
    val year: Int,
    val day: Int,
    val test: Pair<Any?, Any?>? = null to null,
    val part1: Part? = null,
    val part2: Part? = null,
) {

    fun execute(runs: Int = ExecutionSettings.runs): Result {
        require(runs > 0) { "runs must be positive, was $runs" }

        val tests = executeTests()

        val input = inputDataProvider.getInputData(year, day)
        val part1Result = if (part1.isSolvedExternally) null else runPart(input, part1?.limit ?: 0, part1?.params, runs, ::part1).also { it.warn(1, part1) }
        val part2Result = if (part2.isSolvedExternally) null else runPart(input, part2?.limit ?: 0, part2?.params, runs, ::part2).also { it.warn(2, part2) }

        val answers = if (ExecutionSettings.verify) answerProvider.getAnswers(year, day) else null

        return Result(
            testPart1 = tests.testPart1,
            testPart2 = tests.testPart2,
            part1 = part1Result,
            part2 = part2Result,
            answerPart1 = answers?.let { expected -> part1Result?.let { checkAnswer(it, expected.part1) } },
            answerPart2 = answers?.let { expected -> part2Result?.let { checkPart2Answer(it, expected) } }
        )
    }

    private fun checkPart2Answer(result: PartResult, answers: Answers): AnswerCheck =
        if (day == finalDayOf(year)) {
            AnswerCheck(if (answers.complete) AnswerStatus.FINAL_STAR_CLAIMED else AnswerStatus.FINAL_STAR_PENDING)
        } else {
            checkAnswer(result, answers.part2)
        }

    private fun checkAnswer(result: PartResult, expected: String?): AnswerCheck {
        val actual = result.value.toString()
        return when {
            expected == null -> AnswerCheck(AnswerStatus.NO_ACCEPTED_ANSWER)
            actual == expected -> AnswerCheck(AnswerStatus.ACCEPTED, expected)
            else -> AnswerCheck(AnswerStatus.MISMATCH, expected, "expected $expected but was $actual")
        }
    }

    fun executeTests(): TestResults = TestResults(
        testPart1 = part1?.takeUnless { it.solvedExternally }?.let { runTest(it, ::part1) },
        testPart2 = part2?.takeUnless { it.solvedExternally }?.let { runTest(it, ::part2) },
    )

    private fun runTest(part: Part, partFunction: (List<String>, Int, Any?) -> Any): TestResult? {
        val expected = part.test ?: return null
        val (value, duration) = measureTimedValue { partFunction(part.testInput.toInputLines(), part.testLimit, part.testParams) }
        val failure = if (value == expected) {
            null
        } else {
            "expected $expected (${expected.typeName()}) but was $value (${value.typeName()})"
        }
        return TestResult(value = value, duration = duration, failure = failure)
    }

    private fun runPart(input: List<String>, limit: Int, params: Any?, runs: Int, partFunction: (List<String>, Int, Any?) -> Any): PartResult =
        List(runs) { measureTimedValue { partFunction(input, limit, params) } }.toPartResult()

    private fun PartResult.warn(part: Int, config: Part?) {
        if (config?.allowNarrowTypes != true) when (value) {
            is Int -> errorPrintln("Day $day, Part $part 🔥 Part returned Int, consider using Long to avoid overflow.")
            is Float -> errorPrintln("Day $day, Part $part 🔥 Part returned Float, consider using Double or BigDecimal to avoid overflow.")
        }
        if (distinct.size > 1) {
            errorPrintln("Day $day, Part $part ⚠️ Part returned ${distinct.size} different results across $runs runs.")
        }
    }

    private fun Any.typeName(): String = this::class.simpleName ?: "unknown type"

    open fun part1(input: List<String>): Any = -1L
    open fun part2(input: List<String>): Any = -1L

    open fun part1(input: List<String>, limit: Int): Any = part1(if (limit > 0) input.take(limit) else input)
    open fun part2(input: List<String>, limit: Int): Any = part2(if (limit > 0) input.take(limit) else input)

    open fun part1(input: List<String>, limit: Int, params: Any?): Any = part1(input, limit)
    open fun part2(input: List<String>, limit: Int, params: Any?): Any = part2(input, limit)
}

data class TestResults(
    val testPart1: TestResult?,
    val testPart2: TestResult?
)

data class TestResult(
    val value: Any,
    val duration: Duration,
    val failure: String?
)

enum class AnswerStatus { ACCEPTED, MISMATCH, NO_ACCEPTED_ANSWER, FINAL_STAR_CLAIMED, FINAL_STAR_PENDING }

data class AnswerCheck(
    val status: AnswerStatus,
    val expected: String? = null,
    val failure: String? = null
)

data class PartResult(
    val runs: Int,
    val min: Duration,
    val max: Duration,
    val avg: Duration,
    val median: Duration,
    val distinct: Set<Any>
) {
    val value: Any get() = distinct.first()

    fun formatTiming(): String =
        if (runs == 1) "$min" else "min $min | avg $avg | median $median | max $max ($runs runs)"
}

private fun List<TimedValue<Any>>.toPartResult(): PartResult {
    val durations = map { it.duration }.sorted()
    val middle = durations.size / 2
    val median = if (durations.size % 2 == 1) durations[middle] else (durations[middle - 1] + durations[middle]) / 2
    return PartResult(
        runs = size,
        min = durations.first(),
        max = durations.last(),
        avg = durations.fold(Duration.ZERO, Duration::plus) / size,
        median = median,
        distinct = mapTo(linkedSetOf()) { it.value }
    )
}

data class Result(
    val testPart1: TestResult?,
    val testPart2: TestResult?,
    val part1: PartResult?,
    val part2: PartResult?,
    val answerPart1: AnswerCheck? = null,
    val answerPart2: AnswerCheck? = null
)

fun Result.printResults() {
    println("""
        -------- Results --------
        Test Part 1: ${if (part1 == null) SOLVED_EXTERNALLY else testPart1.format()}
        Test Part 2: ${if (part2 == null) SOLVED_EXTERNALLY else testPart2.format()}

        Part 1: ${part1.format(answerPart1)}
        Part 2: ${part2.format(answerPart2)}
    """.trimIndent())
}

private fun PartResult?.format(answer: AnswerCheck?): String =
    if (this == null) SOLVED_EXTERNALLY else "$value (${formatTiming()})${answer.format()}"

private fun AnswerCheck?.format(): String = when (this?.status) {
    null -> ""
    AnswerStatus.ACCEPTED -> " [✅ accepted answer]"
    AnswerStatus.MISMATCH -> " [❌ $failure]"
    AnswerStatus.NO_ACCEPTED_ANSWER -> " [no accepted answer]"
    AnswerStatus.FINAL_STAR_CLAIMED -> " [⭐ final day, star claimed]"
    AnswerStatus.FINAL_STAR_PENDING -> " [final day, star not claimed yet]"
}

private fun TestResult?.format(): String = when {
    this == null -> "none"
    failure == null -> "$value ($duration)"
    else -> "$value ($failure) ($duration)"
}
