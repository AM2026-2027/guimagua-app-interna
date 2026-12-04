package pt.guimagua.interna.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EnumMappingTest {

    @Test
    fun firestoreValuesAreLowercaseSnakeCase() {
        // D-07: os valores dos enums no Firestore são minúsculas snake_case.
        val pattern = Regex("^[a-z]+(_[a-z]+)*$")
        val values = UserRole.entries.map { it.firestoreValue } +
            AppointmentStatus.entries.map { it.firestoreValue } +
            ServiceType.entries.map { it.firestoreValue }
        values.forEach { assertTrue("Valor inválido: $it", pattern.matches(it)) }
    }

    @Test
    fun knownValuesRoundTrip() {
        UserRole.entries.forEach { assertEquals(it, UserRole.fromFirestore(it.firestoreValue)) }
        AppointmentStatus.entries.forEach { assertEquals(it, AppointmentStatus.fromFirestore(it.firestoreValue)) }
        ServiceType.entries.forEach { assertEquals(it, ServiceType.fromFirestore(it.firestoreValue)) }
    }

    @Test
    fun matchesDataModelValues() {
        assertEquals(AppointmentStatus.IN_PROGRESS, AppointmentStatus.fromFirestore("in_progress"))
        assertEquals(ServiceType.COMMERCIAL_SURVEY, ServiceType.fromFirestore("commercial_survey"))
        assertEquals(UserRole.TECHNICIAN, UserRole.fromFirestore("technician"))
    }

    @Test
    fun unknownOrMissingValuesReturnNull() {
        assertNull(UserRole.fromFirestore("Technician"))
        assertNull(UserRole.fromFirestore(null))
        assertNull(AppointmentStatus.fromFirestore("done"))
        assertNull(ServiceType.fromFirestore(""))
    }

    @Test
    fun onlyTechniciansAndCommercialsUseTheStaffApp() {
        assertTrue(UserRole.TECHNICIAN.canUseStaffApp)
        assertTrue(UserRole.COMMERCIAL.canUseStaffApp)
        assertFalse(UserRole.ADMIN.canUseStaffApp)
        assertFalse(UserRole.CLIENT.canUseStaffApp)
    }
}
