package com.fileflow.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.fileflow.app.core.model.FileCategory

/**
 * Per-category spine colours, fixed on purpose.
 *
 * They used to be derived by rotating the theme accent, which made the same
 * folder change colour when the user picked a different palette — colour as
 * decoration. A file's kind is data: the same eight hues in every theme, tuned
 * separately for light and dark so a 2dp spine stays legible.
 */
@Immutable
data class AccentPalette(
    val images: Color,
    val videos: Color,
    val audio: Color,
    val documents: Color,
    val archives: Color,
    val apps: Color,
    val code: Color,
    val other: Color,
) {
    fun forCategory(category: FileCategory): Color = when (category) {
        FileCategory.IMAGES -> images
        FileCategory.VIDEOS -> videos
        FileCategory.AUDIO -> audio
        FileCategory.DOCUMENTS -> documents
        FileCategory.ARCHIVES -> archives
        FileCategory.APPS -> apps
        FileCategory.CODE -> code
        FileCategory.OTHER -> other
    }
}

val LightAccents = AccentPalette(
    images = AccentImages,
    videos = AccentVideos,
    audio = AccentAudio,
    documents = AccentDocuments,
    archives = AccentArchives,
    apps = AccentApps,
    code = AccentCode,
    other = AccentOther,
)

val DarkAccents = AccentPalette(
    images = AccentImagesDark,
    videos = AccentVideosDark,
    audio = AccentAudioDark,
    documents = AccentDocumentsDark,
    archives = AccentArchivesDark,
    apps = AccentAppsDark,
    code = AccentCodeDark,
    other = AccentOtherDark,
)

val LocalAccents = staticCompositionLocalOf { LightAccents }
