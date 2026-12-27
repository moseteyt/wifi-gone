package io.github.moseteyt.wifigone

/** All the decisions, without Android, so that they can be tested. Times are in milliseconds. */
enum class Phase {
    /** On Wi-Fi. */
    ON,

    /** The Wi-Fi has just gone; it may come back on its own. */
    LOST,

    /** Without Wi-Fi: already told, or it was like this from the start. */
    AWAY,
}

data class State(val phase: Phase = Phase.AWAY, val lostAt: Long = 0, val told: Boolean = false)

data class Rules(val delayMs: Long, val tellBack: Boolean, val tellSwitchedOff: Boolean)

sealed interface Event {
    data object Found : Event
    data class Lost(val at: Long) : Event

    /** The wait is over. [switchedOff]: the Wi-Fi of the phone is off, as when somebody turns it off by hand. */
    data class Due(val at: Long, val switchedOff: Boolean) : Event
}

enum class Tell { GONE, BACK }

data class Step(val state: State, val tell: Tell? = null, val checkAt: Long? = null)

fun step(state: State, event: Event, rules: Rules): Step = when (event) {
    Event.Found -> Step(State(Phase.ON), if (state.told && rules.tellBack) Tell.BACK else null)

    is Event.Lost ->
        if (state.phase == Phase.ON) Step(State(Phase.LOST, event.at), checkAt = event.at + rules.wait())
        else Step(state, checkAt = pending(state, rules))

    is Event.Due -> when {
        state.phase != Phase.LOST -> Step(state)
        // The clock of the phone can be put back meanwhile: then it is due now, not in hours.
        event.at in state.lostAt until state.lostAt + rules.wait() -> Step(state, checkAt = pending(state, rules))
        event.switchedOff && !rules.tellSwitchedOff -> Step(State(Phase.AWAY, state.lostAt))
        else -> Step(State(Phase.AWAY, state.lostAt, told = true), Tell.GONE)
    }
}

private fun pending(state: State, rules: Rules) = if (state.phase == Phase.LOST) state.lostAt + rules.wait() else null

/** Going from one access point to the next also drops the Wi-Fi for a moment, so never less than this. */
const val SHORTEST_WAIT_MS = 3_000L

private fun Rules.wait() = delayMs.coerceAtLeast(SHORTEST_WAIT_MS)
