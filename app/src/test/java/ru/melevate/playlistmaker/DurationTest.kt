package ru.melevate.playlistmaker

import org.junit.Assert.assertEquals
import org.junit.Test

class DurationTest {
    @Test fun formatsTrackDurationInMinutesAndSeconds() {
        assertEquals("03:05", formatDuration(185000))
        assertEquals("00:00", formatDuration(0))
        assertEquals("00:00", formatDuration(-1))
    }
}
