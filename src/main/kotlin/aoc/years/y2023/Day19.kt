package aoc.years.y2023

import aoc.common.Day
import aoc.common.Part
import aoc.common.printResults
import kotlin.math.max
import kotlin.math.min

private val testInput = """
    px{a<2006:qkq,m>2090:A,rfg}
    pv{a>1716:R,A}
    lnx{m>1548:A,A}
    rfg{s<537:gd,x>2440:R,A}
    qs{s>3448:A,lnx}
    qkq{x<1416:A,crn}
    crn{x>2662:A,R}
    in{s<1351:px,qqz}
    qqz{s>2770:qs,m<1801:hdj,R}
    gd{a>3333:R,R}
    hdj{m>838:A,pv}

    {x=787,m=2655,a=1222,s=2876}
    {x=1679,m=44,a=2067,s=496}
    {x=2036,m=264,a=79,s=2244}
    {x=2461,m=1339,a=466,s=291}
    {x=2127,m=1623,a=2188,s=1013}
""".trimIndent()

class Day19 : Day(
    year = 2023,
    day = 19,
    part1 = Part(test = 19114L, testInput = testInput),
    part2 = Part(test = 167409079868000L, testInput = testInput),
) {
    override fun part1(input: List<String>): Any {
        val (map, list) = input.parse()

        return list.map {
            it to (map.handle("in", it) == 1L)
        }.filter { it.second }.sumOf { it.first.score() }

    }

    override fun part2(input: List<String>): Any {
        val (map, _) = input.parse()

        return map.handle("in", MetalPart(1..4000, 1..4000, 1..4000, 1..4000))
    }
}

fun main() {
    Day19().execute().printResults()
}


private fun Map<String, List<Rule>>.handle(start: String, part: MetalPart): Long {
    val follows = this.getValue(start).process(part)
    var result = 0L
    follows.forEach { (subPart, target) ->
        if (target != "A" && target != "R") {
            result += handle(target, subPart)
        }
        if (target == "A") {
            result += subPart.countCombinations()
        }
    }
    return result
}

private val compareRegex = "([xmas])([><])([0-9]+):([a-zA-Z]+)".toRegex()
private val nextRegex = "[a-zA-Z]+".toRegex()

private sealed interface Rule {
    fun move(part: MetalPart): MoveResult

    class DirectRule(val target: String) : Rule {
        override fun move(part: MetalPart): MoveResult {
            return MoveResult(matched = part to target, notMatched = null)
        }
    }

    class ComparisonRule(val accessor: (MetalPart) -> IntRange, val range: IntRange, val target: String, val source: String) : Rule {


        override fun move(part: MetalPart): MoveResult {
            val partRange = accessor(part)

            val (overlap, disjunct) = partRange.splitBy(range)
            val part1 = part.replace(source, overlap)
            val part2 = part.replace(source, disjunct)

            return MoveResult(
                matched = part1 to target, notMatched = part2
            )
        }

    }
}

private data class MoveResult(
    val matched: Pair<MetalPart, String>, val notMatched: MetalPart?
)

private fun IntRange.splitBy(range: IntRange) = IntRangeSplit(
    overlap = overlap(range), disjunct = overlap(range.opposite())
)

private fun IntRange.opposite() = if (first == 1) last + 1..4000 else 1..<first
private fun IntRange.overlap(range: IntRange) = max(first, range.first)..min(last, range.last)

private data class IntRangeSplit(
    val overlap: IntRange, val disjunct: IntRange
)

private fun List<Rule>.process(part: MetalPart): List<Pair<MetalPart, String>> {
    val result = mutableListOf<Pair<MetalPart, String>>()
    var leftOver = part
    forEach { rule ->
        val (matched, notMatched) = rule.move(leftOver)
        if (matched.first.countCombinations() != 0L) {
            result.add(matched)
        }
        if (notMatched != null) {
            leftOver = notMatched
        }
    }
    return result
}

private data class MetalPart(val x: IntRange, val m: IntRange, val a: IntRange, val s: IntRange) {
    fun score(): Long {
        return x.first.toLong() + m.first + a.first + s.first
    }

    fun countCombinations(): Long {
        return x.count().toLong() * m.count() * a.count() * s.count()
    }

    fun replace(attribute: String, range: IntRange): MetalPart {
        return when (attribute) {
            "x" -> copy(x = range)
            "m" -> copy(m = range)
            "a" -> copy(a = range)
            "s" -> copy(s = range)
            else -> error("Invalid attribute")
        }
    }
}

private fun List<String>.parse(): Pair<Map<String, List<Rule>>, List<MetalPart>> {
    val rules = takeWhile { it.isNotBlank() }
    val inputs = takeLastWhile { it.isNotBlank() }.map { line ->
            val parts = line.drop(1).dropLast(1).split(",")
            val x = parts.first { it[0] == 'x' }.removePrefix("x=").toInt()
            val m = parts.first { it[0] == 'm' }.removePrefix("m=").toInt()
            val a = parts.first { it[0] == 'a' }.removePrefix("a=").toInt()
            val s = parts.first { it[0] == 's' }.removePrefix("s=").toInt()
            MetalPart(x = x.toRange(), m = m.toRange(), a = a.toRange(), s = s.toRange())
        }

    val map = rules.associate { line ->
        val key = line.takeWhile { it != '{' }
        val value = line.dropLast(1).takeLastWhile { it != '{' }.split(",").map { rule -> rule.parseRule() }
        key to value
    }

    return map to inputs
}

private fun Int.toRange(): IntRange = this..this

private fun String.parseRule(): Rule {
    if (matches(nextRegex)) {
        return Rule.DirectRule(this)
    }
    val matcher = compareRegex.findAll(this).first()
    val variable = matcher.groupValues[1]
    val comp = matcher.groupValues[2]
    val value = matcher.groupValues[3].toInt()
    val target = matcher.groupValues[4]
    val content = when (variable) {
        "x" -> MetalPart::x
        "m" -> MetalPart::m
        "a" -> MetalPart::a
        "s" -> MetalPart::s
        else -> throw IllegalArgumentException("Unknown variable $variable")
    }

    val comparator = when (comp) {
        "<" -> (1 until value)
        ">" -> (value + 1..4000)
        else -> IntRange.EMPTY
    }

    return Rule.ComparisonRule(
        content, comparator, target, variable
    )
}
