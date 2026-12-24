package altera.edu.app.core.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class AlteraNavigationMappingTest {

    @Test
    fun bottomTabsHaveUniqueRoutes() {
        val routes = AlteraDestination.entries.map { it.route }
        assertEquals(routes.size, routes.toSet().size)
    }

    @Test
    fun bottomTabsNavigateToTheirOwnDestination() {
        AlteraDestination.entries.forEach { destination ->
            assertEquals(destination.route, destination.targetRoute)
        }
    }

    @Test
    fun bottomTabsMapToExpectedDestinations() {
        assertEquals("home", AlteraDestination.HOME.route)
        assertEquals("notes", AlteraDestination.NOTES.route)
        assertEquals("study", AlteraDestination.STUDY.route)
        assertEquals("profile", AlteraDestination.PROFILE.route)
    }
}
