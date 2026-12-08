package com.callflow.app.telephony

/** Single source of truth for every MMI code Call Flow sends. */
object MmiCodes {
    /** Disable ALL call forwarding services. Exact code — never substitute. */
    const val DISABLE_ALL_FORWARDING = "##002#"

    /** Ask the network for the current unconditional-forwarding status. */
    const val STATUS_QUERY = "*#21#"

    /** Enable unconditional call forwarding to [number]: **21*<number># */
    fun enableUnconditional(number: String): String {
        val cleaned = number.filter { it.isDigit() || it == '+' }
        require(cleaned.count { it.isDigit() } >= 3) { "Invalid destination number" }
        return "**21*$cleaned#"
    }
}
