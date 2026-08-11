package com.wordtranslator.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.wordtranslator.app.ui.theme.isArabic

/**
 * Renders a list of translations. Flips the layout direction to RTL whenever the
 * content contains Arabic script, so words are right-aligned and spacing is correct.
 */
@Composable
fun TranslationLines(
    translations: List<String>,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    itemSpacing: Dp = 8.dp
) {
    CompositionLocalProvider(
        LocalLayoutDirection provides
            if (translations.any { isArabic(it) }) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        Column(modifier = modifier) {
            translations.forEach { meaning ->
                Text(
                    text = meaning,
                    style = style,
                    color = color,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = itemSpacing)
                )
            }
        }
    }
}
