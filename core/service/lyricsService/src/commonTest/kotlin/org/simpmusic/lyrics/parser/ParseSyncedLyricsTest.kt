package org.simpmusic.lyrics.parser

import kotlin.test.Test
import kotlin.test.assertEquals

class ParseSyncedLyricsTest {
    @Test
    fun centisecondsAreMultipliedByTenAndMultiTimestampsExpanded() {
        val lrc =
            """
            [00:01.99]First line
            [01:02.345]Three digit millis
            [00:15.20][01:30.40]Chorus line
            """.trimIndent()

        val parsed = parseSyncedLyrics(lrc)
        val lines = parsed.lyrics?.lines.orEmpty()

        assertEquals(4, lines.size)
        assertEquals("1990", lines[0].startTimeMs)
        assertEquals("First line", lines[0].words)

        assertEquals("15200", lines[1].startTimeMs)
        assertEquals("Chorus line", lines[1].words)

        assertEquals("62345", lines[2].startTimeMs)
        assertEquals("Three digit millis", lines[2].words)

        assertEquals("90400", lines[3].startTimeMs)
        assertEquals("Chorus line", lines[3].words)
    }
}
