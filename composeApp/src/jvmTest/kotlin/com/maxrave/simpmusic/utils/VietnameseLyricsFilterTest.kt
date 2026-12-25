package com.maxrave.simpmusic.utils

import com.maxrave.domain.data.model.metadata.Line
import com.maxrave.domain.extension.containsVietnameseDiacritics
import com.maxrave.domain.extension.containsVietnameseLyrics
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VietnameseLyricsFilterTest {
    private fun line(text: String) =
        Line(
            endTimeMs = "0",
            startTimeMs = "1000",
            syllables = emptyList(),
            words = text,
        )

    @Test
    fun detectsVietnameseSongTitlesAndIgnoresEnglishTitles() {
        assertTrue(containsVietnameseDiacritics("bài hát này dành riêng cho mình em"))
        assertTrue(containsVietnameseDiacritics("để dành cho em"))
        assertTrue(containsVietnameseDiacritics("3 Phải 6 Đừng"))
        assertTrue(containsVietnameseDiacritics("Người Im Lặng Gặp Người Hay Nói"))
        assertFalse(containsVietnameseDiacritics("All I Want for Christmas Is You"))
        assertFalse(containsVietnameseDiacritics("Exit Sign"))
    }

    @Test
    fun rejectsEnglishSubtitleLyricsUploadedUnderVietnameseSong() {
        val englishLines =
            listOf(
                line("If you need another shoulder to lean on"),
                line("Or a love that feels newer than me right now"),
                line("Just don't turn me into a fool"),
                line("You're the one who's changed"),
            )
        assertFalse(containsVietnameseLyrics(englishLines))
    }

    @Test
    fun acceptsGenuineVietnameseLyricsIncludingMixedEnglishPhrases() {
        val vietnameseLines =
            listOf(
                line("Nếu em cần một bờ vai khác"),
                line("Hay cần một tình yêu mới hơn bây giờ"),
                line("Mặc kệ sự sợ hãi, everything will be alright baby"),
                line("Đừng biến anh thành kẻ khờ"),
            )
        assertTrue(containsVietnameseLyrics(vietnameseLines))
    }
}
