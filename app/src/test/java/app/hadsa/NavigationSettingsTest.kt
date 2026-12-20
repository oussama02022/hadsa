package app.hadsa

import app.hadsa.domain.Screen
import app.hadsa.domain.backTarget
import org.junit.Assert.assertEquals
import org.junit.Test

class NavigationSettingsTest {
    @Test fun settingsGoesBackToHome() = assertEquals(Screen.HOME, backTarget(Screen.SETTINGS, languageChosen = true))
}
