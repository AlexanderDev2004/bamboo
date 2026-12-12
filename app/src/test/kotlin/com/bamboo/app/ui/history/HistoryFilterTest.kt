package com.bamboo.app.ui.history

import com.bamboo.app.data.ScanSource
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryFilterTest {

    @Test
    fun eachFilterAcceptsOnlyItsSources() {
        assertTrue(HistoryFilter.Camera.matches(ScanSource.Camera))
        assertFalse(HistoryFilter.Camera.matches(ScanSource.Gallery))
        assertFalse(HistoryFilter.Camera.matches(ScanSource.Lens))
        assertFalse(HistoryFilter.Camera.matches(ScanSource.Text))

        assertTrue(HistoryFilter.Photos.matches(ScanSource.Gallery))
        assertFalse(HistoryFilter.Photos.matches(ScanSource.Camera))

        assertTrue(HistoryFilter.Lens.matches(ScanSource.Lens))
        assertTrue(HistoryFilter.Lens.matches(ScanSource.Text))
        assertFalse(HistoryFilter.Lens.matches(ScanSource.Camera))
    }

    @Test
    fun allAcceptsEverySource() {
        ScanSource.entries.forEach { source ->
            assertTrue(HistoryFilter.All.matches(source))
        }
    }
}
