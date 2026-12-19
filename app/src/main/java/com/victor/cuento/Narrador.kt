package com.victor.cuento

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import java.util.Locale

/**
 * Lee el cuento en voz alta con ritmo de narrador:
 * un poco más lento, con pausas entre párrafos.
 */
class Narrador(context: Context) : TextToSpeech.OnInitListener {

    private val tts = TextToSpeech(context.applicationContext, this)
    private var listo = false
    private var pendiente: String? = null

    var activo = true
        set(value) {
            field = value
            if (!value) callar()
        }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) return
        elegirVoz()
        tts.setSpeechRate(0.88f)   // pausado, como un cuentacuentos
        tts.setPitch(1.0f)
        listo = true
        pendiente?.let { leer(it) }
        pendiente = null
    }

    /** Busca la mejor voz en español instalada en el celular. */
    private fun elegirVoz() {
        val voces: Set<Voice> = try { tts.voices ?: emptySet() } catch (e: Exception) { emptySet() }
        val preferidos = listOf("es-AR", "es-US", "es-MX", "es-419", "es-ES")
        val mejor = voces
            .filter { it.locale.language == "es" }
            .filter { !it.features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) }
            .filter { !it.isNetworkConnectionRequired }
            .sortedWith(compareByDescending<Voice> { it.quality }
                .thenBy { v -> preferidos.indexOf(v.locale.toLanguageTag()).let { if (it < 0) 99 else it } })
            .firstOrNull()
        if (mejor != null) {
            tts.voice = mejor
        } else {
            val r = tts.setLanguage(Locale("es", "AR"))
            if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts.setLanguage(Locale("es"))
            }
        }
    }

    fun leer(texto: String) {
        if (!activo) return
        if (!listo) { pendiente = texto; return }
        tts.stop()
        val parrafos = limpiar(texto).split(Regex("\\n+")).map { it.trim() }.filter { it.isNotEmpty() }
        parrafos.forEachIndexed { i, p ->
            if (i > 0) tts.playSilentUtterance(550, TextToSpeech.QUEUE_ADD, "pausa$i")
            tts.speak(p, TextToSpeech.QUEUE_ADD, null, "p$i")
        }
    }

    fun callar() {
        pendiente = null
        if (listo) tts.stop()
    }

    fun cerrar() {
        tts.stop()
        tts.shutdown()
    }

    /** Deja el texto listo para leer: sin emojis, sin rayas, citas bíblicas dichas en palabras. */
    private fun limpiar(t: String): String = t
        .replace(Regex("[\\x{1F000}-\\x{1FAFF}]"), "")    // emojis
        .replace(Regex("[\\p{So}\\uFE0F\\u200D★◇*]"), "")  // otros símbolos
        .replace("N.º", "número")
        .replace(Regex("(\\d+):(\\d+)-(\\d+)"), "capítulo $1, versículos $2 al $3")
        .replace(Regex("(\\d+):(\\d+)"), "capítulo $1, versículo $2")
        .replace("—", "")
        .replace(Regex("[ \\t]+"), " ")
}
