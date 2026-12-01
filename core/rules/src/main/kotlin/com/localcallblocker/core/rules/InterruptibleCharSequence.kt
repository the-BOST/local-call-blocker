package com.localcallblocker.core.rules

/** Thrown when a regex exceeds its allowed number of character reads. */
class RegexBudgetExceededException(budget: Long) :
    RuntimeException("Regex exceeded step budget of $budget char reads (possible ReDoS)")

/**
 * A [CharSequence] wrapper that counts every [get] (charAt) call and throws
 * [RegexBudgetExceededException] once a budget is exceeded.
 *
 * java.util.regex has no built-in timeout; catastrophic backtracking re-reads
 * input characters an exponential number of times, so bounding char reads is a
 * cheap, deterministic ReDoS guard. Non-pathological matches on short inputs
 * (phone numbers, SMS bodies) read characters a small, linear number of times
 * and never approach the budget.
 */
internal class InterruptibleCharSequence(
    private val delegate: CharSequence,
    private val budget: Long = DEFAULT_BUDGET,
) : CharSequence {

    private var reads = 0L

    override val length: Int get() = delegate.length

    override fun get(index: Int): Char {
        if (++reads > budget) throw RegexBudgetExceededException(budget)
        return delegate[index]
    }

    override fun subSequence(startIndex: Int, endIndex: Int): CharSequence =
        InterruptibleCharSequence(delegate.subSequence(startIndex, endIndex), budget - reads)

    override fun toString(): String = delegate.toString()

    companion object {
        /** Generous enough for any legitimate match, small enough to trip fast. */
        const val DEFAULT_BUDGET: Long = 100_000
    }
}
