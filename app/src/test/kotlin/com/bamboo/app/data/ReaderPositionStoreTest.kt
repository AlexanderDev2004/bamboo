package com.bamboo.app.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ReaderPositionStoreTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun keepsPositionsPerScanAndClearsThem() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { File(temporaryFolder.root, "reader_positions.preferences_pb") },
        )
        val store = ReaderPositionStore(dataStore)

        assertNull(store.positionFor("first").first())
        store.save("first", ReaderPosition(index = 3, offset = 120))
        store.save("second", ReaderPosition(index = 1, offset = 40))

        assertEquals(ReaderPosition(3, 120), store.positionFor("first").first())
        assertEquals(ReaderPosition(1, 40), store.positionFor("second").first())

        store.clear("first")

        assertNull(store.positionFor("first").first())
        assertEquals(ReaderPosition(1, 40), store.positionFor("second").first())

        store.clearAll()

        assertNull(store.positionFor("second").first())
    }
}
