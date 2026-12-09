package pt.guimagua.interna.data.firestore

import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import pt.guimagua.interna.domain.model.AppointmentStatus
import pt.guimagua.interna.domain.model.ConsumableUsage
import pt.guimagua.interna.domain.model.ServiceType
import pt.guimagua.interna.domain.model.UserRole
import java.time.Instant

class DtoMappingTest {

    @Test
    fun userWithoutActiveFlagIsInactive() {
        val user = UserDto(id = "uid-1", role = "technician").toDomain()
        assertEquals(UserRole.TECHNICIAN, user.role)
        assertFalse(user.isActive)
        assertFalse(user.mustChangePassword)
    }

    @Test
    fun userWithUnknownRoleKeepsNullRole() {
        assertNull(UserDto(role = "manager").toDomain().role)
    }

    @Test
    fun appointmentMapsTimestampsStatusAndConsumables() {
        val date = Instant.parse("2026-12-04T09:00:00Z")
        val dto = AppointmentDto(
            id = "a1",
            date = Timestamp(date.epochSecond, 0),
            status = "in_progress",
            consumablesUsed = listOf(ConsumableUsageDto(consumableId = "c1", quantityUsed = 2.5)),
        )
        val appointment = dto.toDomain()
        assertEquals(date, appointment.date)
        assertNull(appointment.checkinTimestamp)
        assertEquals(AppointmentStatus.IN_PROGRESS, appointment.status)
        assertEquals(listOf(ConsumableUsage("c1", 2.5)), appointment.consumablesUsed)
    }

    @Test
    fun serviceMapsTypeAndDuration() {
        val service = ServiceDto(type = "commercial_survey", defaultDurationMin = 90).toDomain()
        assertEquals(ServiceType.COMMERCIAL_SURVEY, service.type)
        assertEquals(90, service.defaultDurationMin)
    }

    @Test
    fun pricesIncludeVatAndInvalidValuesCountAsUnpriced() {
        assertEquals(12.5, ConsumableDto(unitPrice = 12.5).toDomain().unitPrice!!, 0.0)
        assertNull(ConsumableDto().toDomain().unitPrice)
        assertNull(ConsumableDto(unitPrice = -1.0).toDomain().unitPrice)
        assertEquals(45.0, ServiceDto(basePrice = 45.0).toDomain().basePrice!!, 0.0)
        assertNull(ServiceDto(basePrice = Double.NaN).toDomain().basePrice)
    }
}
