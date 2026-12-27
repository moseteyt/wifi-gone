package io.github.moseteyt.wifigone

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RulesTest {
    private val rules = Rules(delayMs = 20_000, tellBack = true, tellSwitchedOff = false)
    private val on = State(Phase.ON)

    private fun due(state: State, at: Long, off: Boolean = false, rules: Rules = this.rules) = step(state, Event.Due(at, off), rules)

    @Test
    fun leavingHome() {
        val lost = step(on, Event.Lost(1_000), rules)
        assertEquals(Step(State(Phase.LOST, 1_000), checkAt = 21_000), lost)
        val told = due(lost.state, 21_000)
        assertEquals(Tell.GONE, told.tell)
        assertEquals(Phase.AWAY, told.state.phase)
        assertNull("only once", due(told.state, 90_000).tell)
        assertNull("only once", step(told.state, Event.Lost(91_000), rules).tell)
        val home = step(told.state, Event.Found, rules)
        assertEquals(Step(on, Tell.BACK), home)
        assertNull("and only once", step(home.state, Event.Found, rules).tell)
    }

    @Test
    fun aBriefCutSaysNothing() {
        val lost = step(on, Event.Lost(1_000), rules)
        val found = step(lost.state, Event.Found, rules)
        assertEquals(Step(on), found)
        assertNull("a late check does no harm", due(found.state, 21_000).tell)
    }

    @Test
    fun aCheckThatComesEarlyWaitsForTheRest() {
        assertEquals(21_000L, due(State(Phase.LOST, 1_000), 15_000).checkAt)
        assertNull(due(State(Phase.LOST, 1_000), 15_000).tell)
    }

    @Test
    fun aClockPutBackDoesNotPostponeTheWarning() {
        assertEquals(Tell.GONE, due(State(Phase.LOST, 10_000_000), 1_000).tell)
    }

    @Test
    fun switchingItOffByHand() {
        val quiet = due(State(Phase.LOST, 1_000), 21_000, off = true)
        assertNull(quiet.tell)
        assertEquals(Phase.AWAY, quiet.state.phase)
        assertNull("there was no warning, so nothing to take back", step(quiet.state, Event.Found, rules).tell)
        assertEquals(Tell.GONE, due(State(Phase.LOST, 1_000), 21_000, true, rules.copy(tellSwitchedOff = true)).tell)
    }

    @Test
    fun startingWithoutWifiSaysNothing() {
        val step = step(State(), Event.Lost(1_000), rules)
        assertEquals(Step(State()), step)
    }

    @Test
    fun losingItAgainWhileWaitingKeepsTheFirstMoment() {
        assertEquals(21_000L, step(State(Phase.LOST, 1_000), Event.Lost(9_000), rules).checkAt)
    }

    @Test
    fun neverAtOnceBecauseOfAccessPoints() {
        assertEquals(1_000 + SHORTEST_WAIT_MS, step(on, Event.Lost(1_000), rules.copy(delayMs = 0)).checkAt)
    }

    @Test
    fun nothingWhenBackUnlessAsked() {
        assertNull(step(State(Phase.AWAY, 1, told = true), Event.Found, rules.copy(tellBack = false)).tell)
    }
}
