package com.bamboo.app.character

import org.junit.Assert.assertEquals
import org.junit.Test

class CharacterMetadataTest {

    @Test
    fun parsesStrokesAndRadicalNumbers() {
        val parsed = parseCharacterMetadata(
            sequenceOf(
                "4f60|7|9",
                "5b66|8|39",
                "malformed",
                "zzzz|1|2",
                "4e00|x|1",
            ),
        )

        assertEquals(CharacterMetadata(strokes = 7, radicalNumber = 9), parsed[0x4F60])
        assertEquals(CharacterMetadata(strokes = 8, radicalNumber = 39), parsed[0x5B66])
        assertEquals(2, parsed.size)
    }

    @Test
    fun parsesHskCharacterLevelsIncludingTheCombinedBand() {
        val parsed = parseHskLevels(
            sequenceOf(
                "5b66|1",
                "4e01|7",
                "malformed",
                "zzzz|1",
                "4e00|x",
            ),
        )

        assertEquals(1, parsed[0x5B66])
        assertEquals(7, parsed[0x4E01])
        assertEquals(2, parsed.size)
    }
}
