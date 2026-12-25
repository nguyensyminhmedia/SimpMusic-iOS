package com.maxrave.domain.extension

import com.maxrave.domain.data.model.metadata.Line

private val VIETNAMESE_DIACRITIC_CHARS: Set<Char> =
    setOf(
        'à', 'á', 'ạ', 'ả', 'ã', 'â', 'ầ', 'ấ', 'ậ', 'ẩ', 'ẫ', 'ă', 'ằ', 'ắ', 'ặ', 'ẳ', 'ẵ',
        'è', 'é', 'ẹ', 'ẻ', 'ẽ', 'ê', 'ề', 'ế', 'ệ', 'ể', 'ễ',
        'ì', 'í', 'ị', 'ỉ', 'ĩ',
        'ò', 'ó', 'ọ', 'ỏ', 'õ', 'ô', 'ồ', 'ố', 'ộ', 'ổ', 'ỗ', 'ơ', 'ờ', 'ớ', 'ợ', 'ở', 'ỡ',
        'ù', 'ú', 'ụ', 'ủ', 'ũ', 'ư', 'ừ', 'ứ', 'ự', 'ử', 'ữ',
        'ỳ', 'ý', 'ỵ', 'ỷ', 'ỹ',
        'đ',
    )

/**
 * Returns true when [text] contains at least one Vietnamese diacritic character,
 * distinguishing Vietnamese titles/lyrics from pure ASCII/English text.
 */
fun containsVietnameseDiacritics(text: String?): Boolean {
    if (text.isNullOrBlank()) return false
    for (ch in text) {
        if (ch.lowercaseChar() in VIETNAMESE_DIACRITIC_CHARS) return true
    }
    return false
}

/**
 * Returns true when at least one lyric line (two if there are 4+ lines) contains Vietnamese
 * diacritics, filtering out English translations accidentally uploaded as primary lyrics.
 */
fun containsVietnameseLyrics(lines: List<Line>?): Boolean {
    if (lines.isNullOrEmpty()) return false
    val matches = lines.count { containsVietnameseDiacritics(it.words) }
    val required = if (lines.size >= 4) 2 else 1
    return matches >= required
}
