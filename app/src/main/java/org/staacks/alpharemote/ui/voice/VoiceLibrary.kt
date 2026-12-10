package org.staacks.alpharemote.ui.voice

import android.content.Context
import androidx.annotation.StringRes
import org.json.JSONArray
import org.staacks.alpharemote.R
import org.staacks.alpharemote.selfie.SelfieCue
import org.staacks.alpharemote.selfie.SelfieVoice

/** Actor identity and audio naming are independent of the shared script. */
data class VoiceActor(val id: String, val name: String, val resourcePrefix: String) {
    fun resourceName(cue: SelfieCue) = resourcePrefix + cue.clip.removePrefix("kw_")
}

enum class VoiceCategory(val key: String, @StringRes val title: Int) {
    POSE("pose", R.string.voice_category_pose),
    PRAISE("praise", R.string.voice_category_praise),
    FLOW("flow", R.string.voice_category_flow),
    RESULT("result", R.string.voice_category_result),
    EFFECT("effect", R.string.voice_category_effect),
}

data class VoiceLine(val cue: SelfieCue, val text: String, val category: VoiceCategory)
data class VoiceGroup(val category: VoiceCategory, val lines: List<VoiceLine>)

object VoiceLibrary {
    val actors = listOf(VoiceActor("zephyr", "Zephyr", "kw_"))

    /** Bundled readings match the generated audio, including the short endings. No API calls. */
    fun groups(context: Context): List<VoiceGroup> {
        val cues = SelfieVoice.REQUIRED_CLIPS.associateBy { it.clip }
        val script = context.assets.open("voice-lines.json").bufferedReader().use { JSONArray(it.readText()) }
        val lines = (0 until script.length()).map { index ->
            val item = script.getJSONObject(index)
            VoiceLine(cues.getValue(item.getString("id")), item.getString("text"),
                VoiceCategory.entries.first { it.key == item.getString("category") })
        } + VoiceLine(SelfieCue.Shutter, context.getString(R.string.voice_shutter), VoiceCategory.EFFECT)
        return VoiceCategory.entries.map { category -> VoiceGroup(category, lines.filter { it.category == category }) }
    }
}
