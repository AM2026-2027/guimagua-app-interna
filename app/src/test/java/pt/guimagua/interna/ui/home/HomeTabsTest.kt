package pt.guimagua.interna.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test
import pt.guimagua.interna.domain.model.UserRole

class HomeTabsTest {

    @Test
    fun technicianSeesTodayAndProfile() {
        assertEquals(listOf(HomeTab.TODAY, HomeTab.PROFILE), tabsFor(UserRole.TECHNICIAN))
    }

    @Test
    fun commercialSeesSurveysAndProfile() {
        assertEquals(listOf(HomeTab.SURVEYS, HomeTab.PROFILE), tabsFor(UserRole.COMMERCIAL))
    }

    @Test
    fun otherRolesOnlySeeProfile() {
        assertEquals(listOf(HomeTab.PROFILE), tabsFor(UserRole.ADMIN))
        assertEquals(listOf(HomeTab.PROFILE), tabsFor(UserRole.CLIENT))
    }
}
