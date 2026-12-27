package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.SortOrder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

enum class StudioThemePreset(
    val displayName: String,
    val isLight: Boolean
) {
    OBSIDIAN_GOLD("Obsidian Gold", false),
    AURORA_CYAN("Aurora Cyan", false),
    CRIMSON_VELVET("Crimson Velvet", false),
    EMERALD_PULSE("Emerald Pulse", false),
    SUNSET_CORAL("Sunset Coral", false),
    MINIMAL_DAYLIGHT("Minimal Daylight", true)
}

enum class SurfaceStyle(val displayName: String) {
    AMBIENT_GLOW("Ambient Glow"),
    MESH_GRADIENT("Mesh Gradient"),
    AMOLED("AMOLED")
}

enum class FontPreset(val displayName: String, val subtitle: String) {
    OUTFIT("Outfit", "Modern Studio"),
    SPACE_GROTESK("Space Grotesk", "Audio Tech"),
    PLAYFAIR("Playfair", "Editorial Serif"),
    HIND_SILIGURI("Hind Siliguri", "বাংলা মডার্ন"),
    JETBRAINS_MONO("JetBrains Mono", "Studio Mono")
}

enum class ListDensity(val labelBn: String) {
    COMPACT("Compact"),
    COMFORTABLE("Comfortable")
}

enum class AudioArtworkStyle(val labelBn: String) {
    VINYL_DISC("Vinyl Disc"),
    ALBUM_CARD("Album Card")
}

enum class EqPreset(val labelBn: String, val bandsDb: List<Int>, val defaultBass: Int) {
    NORMAL("Normal", listOf(0, 0, 0, 0, 0), 0),
    BASS_BOOST("Bass Boost", listOf(5, 4, 1, 0, 1), 650),
    VOCAL("Vocal", listOf(-2, 1, 4, 3, 1), 100),
    ROCK("Rock", listOf(4, 2, -1, 3, 5), 400),
    CINEMA("Cinema", listOf(4, 2, 2, 3, 4), 500),
    CUSTOM("Custom", listOf(0, 0, 0, 0, 0), 0)
}

data class UserPreferences(
    val sortOrder: SortOrder = SortOrder.RECENT_ADDED,
    val themePreset: StudioThemePreset = StudioThemePreset.OBSIDIAN_GOLD,
    val useCustomAccentColor: Boolean = false,
    val customAccentHue: Float = 172f,
    val dynamicTrackAccentTint: Boolean = true,
    val surfaceStyle: SurfaceStyle = SurfaceStyle.AMBIENT_GLOW,
    val cardCornerRadiusDp: Int = 18,
    val cardOpacityPercent: Int = 88,
    val fontPreset: FontPreset = FontPreset.OUTFIT,
    val textScale: Float = 1.0f,
    val showFormatBadges: Boolean = true,
    val listDensity: ListDensity = ListDensity.COMFORTABLE,
    val showHeroBanner: Boolean = true,
    val customBannerTagline: String = "আপনার ব্যক্তিগত FX স্টুডিও",
    val defaultPlaybackSpeed: Float = 1.0f,
    val seekIntervalSeconds: Int = 10,
    val controlsAutoHideSeconds: Int = 4,
    val defaultVideoZoomCrop: Boolean = false,
    val backgroundAudioForVideo: Boolean = false,
    val audioArtworkStyle: AudioArtworkStyle = AudioArtworkStyle.VINYL_DISC,
    val enableVisualizerAnimation: Boolean = true,
    val eqPreset: EqPreset = EqPreset.NORMAL,
    val eqBandsDb: List<Int> = listOf(0, 0, 0, 0, 0),
    val bassBoostStrength: Int = 0
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val USE_CUSTOM_ACCENT = booleanPreferencesKey("use_custom_accent")
        val CUSTOM_ACCENT_HUE = floatPreferencesKey("custom_accent_hue")
        val DYNAMIC_TRACK_TINT = booleanPreferencesKey("dynamic_track_tint")
        val SURFACE_STYLE = stringPreferencesKey("surface_style")
        val CARD_CORNER_DP = intPreferencesKey("card_corner_dp")
        val CARD_OPACITY_PCT = intPreferencesKey("card_opacity_pct")
        val FONT_PRESET = stringPreferencesKey("font_preset")
        val TEXT_SCALE = floatPreferencesKey("text_scale")
        val SHOW_FORMAT_BADGES = booleanPreferencesKey("show_format_badges")
        val LIST_DENSITY = stringPreferencesKey("list_density")
        val SHOW_HERO_BANNER = booleanPreferencesKey("show_hero_banner")
        val CUSTOM_TAGLINE = stringPreferencesKey("custom_tagline")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val SEEK_INTERVAL_SEC = intPreferencesKey("seek_interval_sec")
        val CONTROLS_AUTO_HIDE_SEC = intPreferencesKey("controls_auto_hide_sec")
        val DEFAULT_VIDEO_ZOOM_CROP = booleanPreferencesKey("default_video_zoom_crop")
        val BACKGROUND_AUDIO_FOR_VIDEO = booleanPreferencesKey("bg_audio_for_video")
        val AUDIO_ARTWORK_STYLE = stringPreferencesKey("audio_artwork_style")
        val ENABLE_VISUALIZER = booleanPreferencesKey("enable_visualizer")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_BANDS_CSV = stringPreferencesKey("eq_bands_csv")
        val BASS_BOOST = intPreferencesKey("bass_boost")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val sort = prefs[Keys.SORT_ORDER]?.let {
            runCatching { SortOrder.valueOf(it) }.getOrNull()
        } ?: SortOrder.RECENT_ADDED

        val themePreset = prefs[Keys.THEME_PRESET]?.let {
            runCatching { StudioThemePreset.valueOf(it) }.getOrNull()
        } ?: StudioThemePreset.OBSIDIAN_GOLD

        val surfaceStyle = prefs[Keys.SURFACE_STYLE]?.let {
            runCatching { SurfaceStyle.valueOf(it) }.getOrNull()
        } ?: SurfaceStyle.AMBIENT_GLOW

        val fontPreset = prefs[Keys.FONT_PRESET]?.let {
            runCatching { FontPreset.valueOf(it) }.getOrNull()
        } ?: FontPreset.OUTFIT

        val density = prefs[Keys.LIST_DENSITY]?.let {
            runCatching { ListDensity.valueOf(it) }.getOrNull()
        } ?: ListDensity.COMFORTABLE

        val artStyle = prefs[Keys.AUDIO_ARTWORK_STYLE]?.let {
            runCatching { AudioArtworkStyle.valueOf(it) }.getOrNull()
        } ?: AudioArtworkStyle.VINYL_DISC

        val eqPreset = prefs[Keys.EQ_PRESET]?.let {
            runCatching { EqPreset.valueOf(it) }.getOrNull()
        } ?: EqPreset.NORMAL

        val bands = prefs[Keys.EQ_BANDS_CSV]
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull()?.coerceIn(-6, 6) }
            ?.takeIf { it.size == 5 }
            ?: eqPreset.bandsDb

        UserPreferences(
            sortOrder = sort,
            themePreset = themePreset,
            useCustomAccentColor = prefs[Keys.USE_CUSTOM_ACCENT] ?: false,
            customAccentHue = prefs[Keys.CUSTOM_ACCENT_HUE] ?: 172f,
            dynamicTrackAccentTint = prefs[Keys.DYNAMIC_TRACK_TINT] ?: true,
            surfaceStyle = surfaceStyle,
            cardCornerRadiusDp = prefs[Keys.CARD_CORNER_DP] ?: 18,
            cardOpacityPercent = prefs[Keys.CARD_OPACITY_PCT] ?: 88,
            fontPreset = fontPreset,
            textScale = prefs[Keys.TEXT_SCALE] ?: 1.0f,
            showFormatBadges = prefs[Keys.SHOW_FORMAT_BADGES] ?: true,
            listDensity = density,
            showHeroBanner = prefs[Keys.SHOW_HERO_BANNER] ?: true,
            customBannerTagline = prefs[Keys.CUSTOM_TAGLINE] ?: "আপনার ব্যক্তিগত FX স্টুডিও",
            defaultPlaybackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
            seekIntervalSeconds = prefs[Keys.SEEK_INTERVAL_SEC] ?: 10,
            controlsAutoHideSeconds = prefs[Keys.CONTROLS_AUTO_HIDE_SEC] ?: 4,
            defaultVideoZoomCrop = prefs[Keys.DEFAULT_VIDEO_ZOOM_CROP] ?: false,
            backgroundAudioForVideo = prefs[Keys.BACKGROUND_AUDIO_FOR_VIDEO] ?: false,
            audioArtworkStyle = artStyle,
            enableVisualizerAnimation = prefs[Keys.ENABLE_VISUALIZER] ?: true,
            eqPreset = eqPreset,
            eqBandsDb = bands,
            bassBoostStrength = prefs[Keys.BASS_BOOST] ?: 0
        )
    }

    suspend fun setSortOrder(order: SortOrder) {
        context.dataStore.edit { it[Keys.SORT_ORDER] = order.name }
    }

    suspend fun setThemePreset(preset: StudioThemePreset) {
        context.dataStore.edit { it[Keys.THEME_PRESET] = preset.name }
    }

    suspend fun setUseCustomAccentColor(enabled: Boolean) {
        context.dataStore.edit { it[Keys.USE_CUSTOM_ACCENT] = enabled }
    }

    suspend fun setCustomAccentHue(hue: Float) {
        context.dataStore.edit { it[Keys.CUSTOM_ACCENT_HUE] = hue.coerceIn(0f, 360f) }
    }

    suspend fun setDynamicTrackAccentTint(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_TRACK_TINT] = enabled }
    }

    suspend fun setSurfaceStyle(style: SurfaceStyle) {
        context.dataStore.edit { it[Keys.SURFACE_STYLE] = style.name }
    }

    suspend fun setCardCornerRadiusDp(dp: Int) {
        context.dataStore.edit { it[Keys.CARD_CORNER_DP] = dp.coerceIn(4, 28) }
    }

    suspend fun setCardOpacityPercent(percent: Int) {
        context.dataStore.edit { it[Keys.CARD_OPACITY_PCT] = percent.coerceIn(35, 100) }
    }

    suspend fun setFontPreset(preset: FontPreset) {
        context.dataStore.edit { it[Keys.FONT_PRESET] = preset.name }
    }

    suspend fun setTextScale(scale: Float) {
        context.dataStore.edit { it[Keys.TEXT_SCALE] = scale.coerceIn(0.85f, 1.25f) }
    }

    suspend fun setShowFormatBadges(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_FORMAT_BADGES] = show }
    }

    suspend fun setListDensity(density: ListDensity) {
        context.dataStore.edit { it[Keys.LIST_DENSITY] = density.name }
    }

    suspend fun setShowHeroBanner(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_HERO_BANNER] = show }
    }

    suspend fun setCustomBannerTagline(tagline: String) {
        context.dataStore.edit { it[Keys.CUSTOM_TAGLINE] = tagline.ifBlank { "আপনার ব্যক্তিগত FX স্টুডিও" } }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        context.dataStore.edit { it[Keys.PLAYBACK_SPEED] = speed }
    }

    suspend fun setSeekIntervalSeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.SEEK_INTERVAL_SEC] = seconds }
    }

    suspend fun setControlsAutoHideSeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.CONTROLS_AUTO_HIDE_SEC] = seconds }
    }

    suspend fun setDefaultVideoZoomCrop(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DEFAULT_VIDEO_ZOOM_CROP] = enabled }
    }

    suspend fun setBackgroundAudioForVideo(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BACKGROUND_AUDIO_FOR_VIDEO] = enabled }
    }

    suspend fun setAudioArtworkStyle(style: AudioArtworkStyle) {
        context.dataStore.edit { it[Keys.AUDIO_ARTWORK_STYLE] = style.name }
    }

    suspend fun setEnableVisualizerAnimation(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ENABLE_VISUALIZER] = enabled }
    }

    suspend fun setEqPreset(preset: EqPreset) {
        context.dataStore.edit {
            it[Keys.EQ_PRESET] = preset.name
            if (preset != EqPreset.CUSTOM) {
                it[Keys.EQ_BANDS_CSV] = preset.bandsDb.joinToString(",")
                it[Keys.BASS_BOOST] = preset.defaultBass
            }
        }
    }

    suspend fun setEqBandDb(bandIndex: Int, db: Int) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.EQ_BANDS_CSV]
                ?.split(",")
                ?.mapNotNull { it.trim().toIntOrNull() }
                ?.toMutableList()
                ?.takeIf { it.size == 5 }
                ?: mutableListOf(0, 0, 0, 0, 0)
            if (bandIndex in 0..4) {
                current[bandIndex] = db.coerceIn(-6, 6)
            }
            prefs[Keys.EQ_PRESET] = EqPreset.CUSTOM.name
            prefs[Keys.EQ_BANDS_CSV] = current.joinToString(",")
        }
    }

    suspend fun setBassBoostStrength(strength: Int) {
        context.dataStore.edit {
            it[Keys.BASS_BOOST] = strength.coerceIn(0, 1000)
        }
    }

    suspend fun resetAll() {
        context.dataStore.edit { it.clear() }
    }
}
