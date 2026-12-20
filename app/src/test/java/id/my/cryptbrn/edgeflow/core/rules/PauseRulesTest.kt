package id.my.cryptbrn.edgeflow.core.rules

import id.my.cryptbrn.edgeflow.core.model.AppRuleMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PauseRulesTest {
    private val bank = "id.bank.app"
    private val game = "id.game.app"
    private val me = "id.my.cryptbrn.edgeflow"

    @Test
    fun disabledMeansPausedEverywhere() {
        val rules = PauseRules()
        assertTrue(isPaused(rules, Situation(), enabled = false))
        assertFalse(isPaused(rules, Situation(), enabled = true))
    }

    @Test
    fun theLockScreenPausesOnlyWhenAsked() {
        val situation = Situation(keyguardLocked = true)
        assertTrue(isPaused(PauseRules(), situation, enabled = true))
        assertFalse(isPaused(PauseRules(onLockScreen = false), situation, enabled = true))
    }

    @Test
    fun immersiveAndKeyboardPauseOnlyWhenAsked() {
        val immersive = Situation(immersive = true)
        val keyboard = Situation(keyboardOpen = true)
        assertFalse(isPaused(PauseRules(), immersive, enabled = true))
        assertTrue(isPaused(PauseRules(inImmersiveMode = true), immersive, enabled = true))
        assertFalse(isPaused(PauseRules(), keyboard, enabled = true))
        assertTrue(isPaused(PauseRules(withKeyboard = true), keyboard, enabled = true))
    }

    @Test
    fun theListOfAppsOnlyMattersForItsMode() {
        val rules = PauseRules(appRuleMode = AppRuleMode.PauseInList, listedApps = setOf(bank))
        assertTrue(isPaused(rules, Situation(foregroundPackage = bank), enabled = true))
        assertFalse(isPaused(rules, Situation(foregroundPackage = game), enabled = true))

        val only = PauseRules(appRuleMode = AppRuleMode.OnlyInList, listedApps = setOf(bank))
        assertFalse(isPaused(only, Situation(foregroundPackage = bank), enabled = true))
        assertTrue(isPaused(only, Situation(foregroundPackage = game), enabled = true))

        val everywhere = PauseRules(appRuleMode = AppRuleMode.Everywhere, listedApps = setOf(bank))
        assertFalse(isPaused(everywhere, Situation(foregroundPackage = bank), enabled = true))
    }

    @Test
    fun withoutAForegroundAppTheListIsIgnored() {
        val rules = PauseRules(appRuleMode = AppRuleMode.OnlyInList)
        assertFalse(isPaused(rules, Situation(foregroundPackage = null), enabled = true))
    }

    @Test
    fun permissionDialogsAndInstallersAlwaysPause() {
        val situation = Situation(foregroundPackage = "com.android.permissioncontroller")
        assertTrue(isPaused(PauseRules(), situation, enabled = true))
        val only = PauseRules(appRuleMode = AppRuleMode.OnlyInList, listedApps = setOf("com.android.permissioncontroller"))
        assertTrue(isPaused(only, situation, enabled = true))
    }

    @Test
    fun systemChromeAndThisAppAreNeverTheForegroundApp() {
        assertNull(foregroundPackageOf(null, me))
        assertNull(foregroundPackageOf(me, me))
        assertNull(foregroundPackageOf("com.android.systemui", me))
        assertNull(foregroundPackageOf("android", me))
        assertEquals(bank, foregroundPackageOf(bank, me))
    }

    @Test
    fun theHistoryKeepsTheCurrentAndThePreviousApp() {
        val history = AppHistory()
        assertNull(history.current())
        assertNull(history.previous())

        history.push(bank)
        assertEquals(bank, history.current())
        assertNull(history.previous())

        history.push(game)
        assertEquals(game, history.current())
        assertEquals(bank, history.previous())

        history.push(game)
        assertEquals(bank, history.previous())

        history.push(bank)
        assertEquals(bank, history.current())
        assertEquals(game, history.previous())
    }

    @Test
    fun theHistoryForgetsTheOldestApp() {
        val history = AppHistory()
        for (index in 0 until AppHistory.MAX + 3) {
            history.push("app$index")
        }
        assertEquals(AppHistory.MAX, history.size())
        assertEquals("app${AppHistory.MAX + 2}", history.current())
        assertEquals("app${AppHistory.MAX + 1}", history.previous())

        history.push("app0")
        assertEquals(AppHistory.MAX, history.size())
        assertEquals("app0", history.current())
        assertEquals("app${AppHistory.MAX + 2}", history.previous())
    }
}
