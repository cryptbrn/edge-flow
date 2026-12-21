package id.my.cryptbrn.edgeflow.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InstalledAppTest {
    private val chrome = InstalledApp("com.android.chrome", "Chrome", null)
    private val bank = InstalledApp("id.bank.app", "My Bank", null)
    private val apps = listOf(bank, chrome)

    @Test
    fun aBlankSearchMatchesEveryApp() {
        assertEquals(apps, apps.matching(""))
        assertEquals(apps, apps.matching("   "))
    }

    @Test
    fun aSearchLooksAtTheNameAndThePackage() {
        assertEquals(listOf(bank), apps.matching("bank"))
        assertEquals(listOf(chrome), apps.matching("chrome"))
        assertEquals(listOf(chrome), apps.matching("Chrome"))
        assertEquals(listOf(bank), apps.matching("ID.BANK"))
    }

    @Test
    fun aSearchIgnoresTheSpacesAroundIt() {
        assertEquals(listOf(bank), apps.matching("  bank "))
    }

    @Test
    fun aSearchNothingMatchesFindsNothing() {
        assertEquals(emptyList<InstalledApp>(), apps.matching("firefox"))
    }

    @Test
    fun anAppIsFoundByItsPackage() {
        assertEquals(chrome, apps.withPackage("com.android.chrome"))
        assertNull(apps.withPackage("org.mozilla.firefox"))
    }
}
