package app.hadsa

import app.hadsa.domain.Screen
import app.hadsa.domain.backTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NavigationTest {
    @Test fun playGoesBackToMap() {
        assertEquals(Screen.MAP, backTarget(Screen.PLAY, languageChosen = true))
    }

    @Test fun mapGoesBackToHome() {
        assertEquals(Screen.HOME, backTarget(Screen.MAP, languageChosen = true))
    }

    @Test fun homeExitsApp() {
        assertNull(backTarget(Screen.HOME, languageChosen = true))
    }

    @Test fun firstRunPickerExitsApp() {
        assertNull(backTarget(Screen.PICKER, languageChosen = false))
    }

    @Test fun pickerOpenedFromHomeGoesBackToHome() {
        assertEquals(Screen.HOME, backTarget(Screen.PICKER, languageChosen = true))
    }

    @Test fun backChainFromPlayEndsInExit() {
        var screen: Screen? = Screen.PLAY
        val visited = mutableListOf<Screen>()
        while (screen != null) {
            visited += screen
            screen = backTarget(screen, languageChosen = true)
        }
        assertEquals(listOf(Screen.PLAY, Screen.MAP, Screen.HOME), visited)
    }
}
