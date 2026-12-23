package id.my.cryptbrn.edgeflow.domain.rules

import id.my.cryptbrn.edgeflow.domain.model.AppRuleMode
import id.my.cryptbrn.edgeflow.domain.model.AppSettings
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
    fun switchedOffMeansPausedEverywhere() {
        val off = AppSettings(enabled = false)
        assertTrue(isPaused(off, Situation()))
        assertFalse(isPaused(AppSettings(), Situation()))
    }

    @Test
    fun theLockScreenPausesOnlyWhenAsked() {
        val situation = Situation(keyguardLocked = true)
        assertTrue(isPaused(AppSettings(), situation))
        assertFalse(isPaused(AppSettings(pauseOnLockScreen = false), situation))
    }

    @Test
    fun immersiveAndKeyboardPauseOnlyWhenAsked() {
        val immersive = Situation(immersive = true)
        val keyboard = Situation(keyboardOpen = true)
        assertFalse(isPaused(AppSettings(), immersive))
        assertTrue(isPaused(AppSettings(pauseInImmersiveMode = true), immersive))
        assertFalse(isPaused(AppSettings(), keyboard))
        assertTrue(isPaused(AppSettings(pauseWithKeyboard = true), keyboard))
    }

    @Test
    fun theListOfAppsOnlyMattersForItsMode() {
        val pauseIn = AppSettings(appRuleMode = AppRuleMode.PauseInList, listedApps = setOf(bank))
        assertTrue(isPaused(pauseIn, Situation(foregroundPackage = bank)))
        assertFalse(isPaused(pauseIn, Situation(foregroundPackage = game)))

        val onlyIn = AppSettings(appRuleMode = AppRuleMode.OnlyInList, listedApps = setOf(bank))
        assertFalse(isPaused(onlyIn, Situation(foregroundPackage = bank)))
        assertTrue(isPaused(onlyIn, Situation(foregroundPackage = game)))

        val everywhere = AppSettings(appRuleMode = AppRuleMode.Everywhere, listedApps = setOf(bank))
        assertFalse(isPaused(everywhere, Situation(foregroundPackage = bank)))
    }

    @Test
    fun withoutAForegroundAppTheListIsIgnored() {
        val onlyIn = AppSettings(appRuleMode = AppRuleMode.OnlyInList)
        assertFalse(isPaused(onlyIn, Situation(foregroundPackage = null)))
    }

    @Test
    fun permissionDialogsAndInstallersAlwaysPause() {
        val situation = Situation(foregroundPackage = "com.android.permissioncontroller")
        assertTrue(isPaused(AppSettings(), situation))
        val allowed =
            AppSettings(
                appRuleMode = AppRuleMode.OnlyInList,
                listedApps = setOf("com.android.permissioncontroller"),
            )
        assertTrue(isPaused(allowed, situation))
    }

    @Test
    fun onlyTheSystemChromeIsNeverTheForegroundApp() {
        assertNull(foregroundPackageOf(null))
        assertNull(foregroundPackageOf("com.android.systemui"))
        assertNull(foregroundPackageOf("android"))
        assertEquals(bank, foregroundPackageOf(bank))
    }

    @Test
    fun thisAppCountsAsTheAppInFront() {
        assertEquals(me, foregroundPackageOf(me))
        assertFalse(
            isPaused(
                AppSettings(appRuleMode = AppRuleMode.OnlyInList, listedApps = setOf(me)),
                Situation(foregroundPackage = me),
            ),
        )
        assertTrue(
            isPaused(
                AppSettings(appRuleMode = AppRuleMode.PauseInList, listedApps = setOf(me)),
                Situation(foregroundPackage = me),
            ),
        )
    }
}
