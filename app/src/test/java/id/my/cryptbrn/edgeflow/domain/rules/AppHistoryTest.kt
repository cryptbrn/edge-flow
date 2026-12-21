package id.my.cryptbrn.edgeflow.domain.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppHistoryTest {
    private val bank = "id.bank.app"
    private val game = "id.game.app"

    @Test
    fun theFirstAppHasNoPreviousOne() {
        val history = AppHistory()
        assertNull(history.previous())
        history.push(bank)
        assertNull(history.previous())
    }

    @Test
    fun thePreviousAppIsTheOneBeforeTheCurrent() {
        val history = AppHistory()
        history.push(bank)
        history.push(game)
        assertEquals(bank, history.previous())
    }

    @Test
    fun openingTheSameAppAgainChangesNothing() {
        val history = AppHistory()
        history.push(bank)
        history.push(game)

        history.push(game)
        assertEquals(bank, history.previous())
    }

    @Test
    fun anAppThatComesBackMakesTheOtherOneThePrevious() {
        val history = AppHistory()
        history.push(bank)
        history.push(game)

        history.push(bank)
        assertEquals(game, history.previous())
    }
}
