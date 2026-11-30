package com.example.utopia_campsite.user

import com.example.utopia_campsite.owner.Campsites
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for hasMapLocation in CampsiteMapScreen.kt, which decides whether a campsite
 * can be shown on the map (and whether "View on map" is offered)
 */
class CampsiteMapLocationTest {

    private fun campsiteAt(latitude: Double, longitude: Double) =
        Campsites(id = "test_1", name = "Test Campsite", latitude = latitude, longitude = longitude)

    //real locations
    @Test
    fun realLocation_canBeShown() {
        // Banff, Alberta
        assertTrue(hasMapLocation(campsiteAt(51.1784, -115.5708)))
    }

    @Test
    fun southernAndEasternHemispheres_canBeShown() {
        // Sydney, Australia: negative latitude, positive longitude
        assertTrue(hasMapLocation(campsiteAt(-33.8688, 151.2093)))
    }

    @Test
    fun onlyLatitudeZero_canBeShown() {
        // on the equator, e.g. Quito area: still a real place
        assertTrue(hasMapLocation(campsiteAt(0.0, -78.4678)))
    }

    @Test
    fun onlyLongitudeZero_canBeShown() {
        // on the prime meridian, e.g. Greenwich: still a real place
        assertTrue(hasMapLocation(campsiteAt(51.4779, 0.0)))
    }

    @Test
    fun edgesOfTheValidRange_canBeShown() {
        assertTrue(hasMapLocation(campsiteAt(90.0, 180.0)))
        assertTrue(hasMapLocation(campsiteAt(-90.0, -180.0)))
    }

    //no location
    @Test
    fun zeroZero_isTreatedAsNoLocation() {
        // the default when the owner entered no address
        assertFalse(hasMapLocation(campsiteAt(0.0, 0.0)))
    }

    @Test
    fun defaultCampsite_hasNoLocation() {
        assertFalse(hasMapLocation(Campsites()))
    }

    //bad data
    @Test
    fun latitudeOutOfRange_isRejected() {
        assertFalse(hasMapLocation(campsiteAt(90.1, -113.5)))
        assertFalse(hasMapLocation(campsiteAt(-90.1, -113.5)))
    }

    @Test
    fun longitudeOutOfRange_isRejected() {
        assertFalse(hasMapLocation(campsiteAt(53.5, 180.1)))
        assertFalse(hasMapLocation(campsiteAt(53.5, -180.1)))
    }

    @Test
    fun notANumber_isRejected() {
        assertFalse(hasMapLocation(campsiteAt(Double.NaN, -113.5)))
        assertFalse(hasMapLocation(campsiteAt(53.5, Double.NaN)))
    }
}