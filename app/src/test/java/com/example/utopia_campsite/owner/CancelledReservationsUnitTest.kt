package com.example.utopia_campsite.owner

import com.example.utopia_campsite.user.Reservation
import com.example.utopia_campsite.user.User
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CancelledReservationsUnitTest {
    private val owner = Owner(
        deviceID = "owner_001",
        postedCampsitesId = mutableListOf("camp_001")
    )

    @Test
    fun onlyOwnersCancelledReservationsAreIncluded() {
        val user = User(
            deviceID = "user_001",
            cancelledReservations = mutableListOf(
                Reservation(
                    reservationId = "reservation_001",
                    campsiteId = "camp_001"
                ),
                Reservation(
                    reservationId = "reservation_002",
                    campsiteId = "camp_999"
                )
            )
        )

        val cancellations = user.cancelledReservations.filter {
            it.campsiteId in owner.postedCampsitesId
        }

        assertEquals(1, cancellations.size)
        assertEquals("reservation_001", cancellations[0].reservationId)
    }

    @Test
    fun noCancelledReservationsReturnsEmptyList() {
        val user = User(
            deviceID = "user_002",
            cancelledReservations = mutableListOf()
        )

        val cancellations = user.cancelledReservations.filter {
            it.campsiteId in owner.postedCampsitesId
        }

        assertTrue(cancellations.isEmpty())
    }

    @Test
    fun otherOwnersCancellationsAreExcluded() {
        val user = User(
            deviceID = "user_003",
            cancelledReservations = mutableListOf(
                Reservation(
                    reservationId = "reservation_003",
                    campsiteId = "camp_999"
                )
            )
        )

        val cancellations = user.cancelledReservations.filter {
            it.campsiteId in owner.postedCampsitesId
        }

        assertTrue(cancellations.isEmpty())
    }
}