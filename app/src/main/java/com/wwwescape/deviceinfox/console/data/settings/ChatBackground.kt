package com.wwwescape.deviceinfox.console.data.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.wwwescape.deviceinfox.R

/** The bundled chat wallpapers (`res/drawable-nodpi/chat_bg_*.webp`, 1440×3200). [key] is what
 * gets persisted, so it must never change once shipped; reorder or rename the enum freely. */
enum class ChatBackgroundPreset(
    val key: String,
    @param:DrawableRes val drawableRes: Int,
    @param:StringRes val labelRes: Int,
) {
    GENERIC_DOODLES("generic_01", R.drawable.chat_bg_generic_01_doodles, R.string.console_chat_bg_generic_doodles),
    GENERIC_PAPER("generic_02", R.drawable.chat_bg_generic_02_paper_dots, R.string.console_chat_bg_generic_paper),
    GENERIC_WAVES("generic_03", R.drawable.chat_bg_generic_03_calm_waves, R.string.console_chat_bg_generic_waves),
    GENERIC_GRAPHITE("generic_04", R.drawable.chat_bg_generic_04_graphite, R.string.console_chat_bg_generic_graphite),
    ROMANTIC_HEARTS("romantic_01", R.drawable.chat_bg_romantic_01_little_hearts, R.string.console_chat_bg_romantic_hearts),
    ROMANTIC_PATHS("romantic_02", R.drawable.chat_bg_romantic_02_two_paths, R.string.console_chat_bg_romantic_paths),
    CHRISTMAS_EVERGREEN("christmas_01", R.drawable.chat_bg_christmas_01_evergreen, R.string.console_chat_bg_christmas_evergreen),
    CHRISTMAS_ORNAMENTS("christmas_02", R.drawable.chat_bg_christmas_02_ornaments, R.string.console_chat_bg_christmas_ornaments),
    DIWALI_DIYAS("diwali_01", R.drawable.chat_bg_diwali_01_diya_glow, R.string.console_chat_bg_diwali_diyas),
    DIWALI_RANGOLI("diwali_02", R.drawable.chat_bg_diwali_02_rangoli, R.string.console_chat_bg_diwali_rangoli),
    BIRTHDAY_CONFETTI("birthday_01", R.drawable.chat_bg_birthday_01_confetti, R.string.console_chat_bg_birthday_confetti),
    BIRTHDAY_BALLOONS("birthday_02", R.drawable.chat_bg_birthday_02_balloons, R.string.console_chat_bg_birthday_balloons),
    SUMMER("summer_01", R.drawable.chat_bg_summer_01_horizon, R.string.console_chat_bg_summer),
    WINTER("winter_01", R.drawable.chat_bg_winter_01_first_snow, R.string.console_chat_bg_winter),
    RAIN("rain_01", R.drawable.chat_bg_rain_01_drizzle, R.string.console_chat_bg_rain),
    NIGHT("night_01", R.drawable.chat_bg_night_01_moonlit, R.string.console_chat_bg_night),
    ;

    companion object {
        fun fromKey(key: String): ChatBackgroundPreset? = entries.firstOrNull { it.key == key }
    }
}

/** What's drawn behind the conversation. [Custom.filePath] is the app-private re-encoded copy
 * made by [ChatBackgroundStorage], never the picker's original content Uri. */
sealed interface ChatBackground {
    data object None : ChatBackground
    data class Preset(val preset: ChatBackgroundPreset) : ChatBackground
    data class Custom(val filePath: String) : ChatBackground
}
