package com.fileflow.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.fileflow.app.core.model.FileCategory
import com.fileflow.app.ui.theme.LocalAccents

/**
 * Category colour, and nothing else.
 *
 * The old file-type glyph table lived here. A list of eight Material icons in
 * eight tints reads as decoration; the type code on the spine is the identity
 * now, and folders get the one outline mark.
 */
object FileVisuals {

    @Composable
    fun accentFor(category: FileCategory): Color = LocalAccents.current.forCategory(category)

    /** The four-character type code that replaces a per-format glyph. */
    fun typeLabel(extension: String): String {
        val value = extension.trim().uppercase()
        return when {
            value.isEmpty() -> "FILE"
            value.length <= 4 -> value
            else -> value.take(4)
        }
    }
}
