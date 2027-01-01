package cn.cellfloat.monitor

import java.util.Locale

internal object MusicRules {
    private val excluded = Regex("""/(alarms?|notifications?|ringtones?|podcasts?|recordings?|recorders?|voice[ _-]?(recorder|notes?|messages?)|call[ _-]?recordings?|sounds?|sound_recorder|audiobooks?|whatsapp voice notes|录音|通话录音|铃声|微信语音|提示音|有声书)/""")
    private val voice = Regex("""^(通话录音|新录音|语音消息|录音|recording|voice[ _-]?memo|ptt|aud|rec)([ _.-]|\d)""")
    private val punctuation = Regex("""[\p{P}\s]+""")

    @JvmStatic fun exclude(path: String, name: String, ms: Long, system: Boolean) =
        system || ms in 1L..24999L || MusicCatalog.ext(name) == "amr" ||
            excluded.containsMatchIn("/${path.lowercase(Locale.ROOT)}/") || voice.containsMatchIn(name.lowercase(Locale.ROOT))

    @JvmStatic fun key(s: String) = punctuation.replace(s.lowercase(Locale.ROOT), "")

    @JvmStatic fun matches(q: Array<String>, duration: Int, title: String, artist: String?, seconds: Int): Boolean {
        val name = key(q[0])
        return name.isNotEmpty() && seconds > 0 && Math.abs(duration - 1000L * seconds) <= 3000 &&
            name == key(title) && (q[1].isEmpty() || key(q[1]) == key(artist.orEmpty()))
    }
}
