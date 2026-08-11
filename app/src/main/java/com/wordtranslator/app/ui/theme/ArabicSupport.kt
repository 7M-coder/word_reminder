package com.wordtranslator.app.ui.theme

/** Returns true if the text contains Arabic script characters. */
fun isArabic(text: String): Boolean {
    return text.any { char ->
        when (char.code) {
            in 0x0600..0x06FF,       // Arabic
            in 0x0750..0x077F,       // Arabic Supplement
            in 0x0870..0x089F,       // Arabic Extended-B
            in 0x08A0..0x08FF,       // Arabic Extended-A
            in 0xFB50..0xFDFF,       // Arabic Presentation Forms-A
            in 0xFE70..0xFEFF,       // Arabic Presentation Forms-B
            in 0x1EE00..0x1EEFF      // Arabic Mathematical Alphabetic Symbols
            -> true
            else -> false
        }
    }
}
