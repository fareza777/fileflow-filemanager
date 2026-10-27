package com.fileflow.app.ui.theme

import android.content.Context
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.fileflow.app.di.ApplicationScope
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val SANS_ASSET = "fonts/archivo.ttf"
private const val MONO_REGULAR_ASSET = "fonts/ibm_plex_mono_regular.ttf"
private const val MONO_MEDIUM_ASSET = "fonts/ibm_plex_mono_medium.ttf"

/**
 * Loads the two bundled families off the main thread.
 *
 * Archivo is a variable font, so one asset covers four weights; IBM Plex Mono
 * is two static files. Building a family opens the asset and reads its tables,
 * which used to cost seconds of blocked frames on a cold start. Both families
 * start as the platform defaults and swap once, together, in the background.
 */
@Singleton
class TypefaceProvider @Inject constructor(
    @ApplicationContext private val context: Context,
    @ApplicationScope private val scope: CoroutineScope,
) {

    private val sansState = mutableStateOf<FontFamily>(FontFamily.Default)
    private val monoState = mutableStateOf<FontFamily>(FontFamily.Monospace)

    val family: State<FontFamily> get() = sansState
    val monoFamily: State<FontFamily> get() = monoState

    private var started = false

    fun warmUp() {
        if (started) return
        started = true
        scope.launch {
            val sans = withContext(Dispatchers.IO) { buildSans() }
            val mono = withContext(Dispatchers.IO) { buildMono() }
            if (sans != FontFamily.Default) sansState.value = sans
            if (mono != FontFamily.Monospace) monoState.value = mono
        }
    }

    private fun buildSans(): FontFamily {
        if (!exists(SANS_ASSET)) return FontFamily.Default
        return runCatching {
            fun weight(value: Int) = Font(
                path = SANS_ASSET,
                assetManager = context.assets,
                weight = FontWeight(value),
                variationSettings = FontVariation.Settings(FontVariation.weight(value)),
            )
            FontFamily(weight(400), weight(500), weight(600), weight(700))
        }.getOrDefault(FontFamily.Default)
    }

    private fun buildMono(): FontFamily {
        if (!exists(MONO_REGULAR_ASSET) || !exists(MONO_MEDIUM_ASSET)) return FontFamily.Monospace
        return runCatching {
            FontFamily(
                Font(
                    path = MONO_REGULAR_ASSET,
                    assetManager = context.assets,
                    weight = FontWeight.Normal,
                ),
                Font(
                    path = MONO_MEDIUM_ASSET,
                    assetManager = context.assets,
                    weight = FontWeight.Medium,
                ),
            )
        }.getOrDefault(FontFamily.Monospace)
    }

    private fun exists(asset: String): Boolean =
        runCatching { context.assets.open(asset).close() }.isSuccess
}
