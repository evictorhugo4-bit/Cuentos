package com.victor.cuento

import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.TextView
import androidx.viewpager2.widget.ViewPager2
import kotlin.math.abs

/** Muestra un cuento página por página. */
class LectorActivity : Activity() {

    companion object {
        const val EXTRA_CARPETA = "carpeta"
        const val EXTRA_TITULO = "titulo"
        const val EXTRA_NUMERO = "numero"
    }

    private lateinit var pager: ViewPager2
    private lateinit var contador: TextView
    private var total = 0
    private lateinit var narrador: Narrador
    private lateinit var botonVoz: TextView
    private var paginas: List<Pagina> = emptyList()
    private var titulo = ""
    private var numero = 0
    private val prefs by lazy { getSharedPreferences("cuento", MODE_PRIVATE) }
    private val ocultarContador = Runnable { contador.animate().alpha(0f).setDuration(400) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lector)

        pager = findViewById(R.id.pager)
        contador = findViewById(R.id.contador)

        val carpeta = intent.getStringExtra(EXTRA_CARPETA) ?: run { finish(); return }
        paginas = Cuentos.paginas(this, carpeta)
        total = paginas.size
        titulo = intent.getStringExtra(EXTRA_TITULO) ?: ""
        numero = intent.getIntExtra(EXTRA_NUMERO, 0)

        narrador = Narrador(this)
        narrador.activo = prefs.getBoolean("voz", true)
        botonVoz = findViewById(R.id.botonVoz)
        actualizarBotonVoz()
        botonVoz.setOnClickListener {
            narrador.activo = !narrador.activo
            prefs.edit().putBoolean("voz", narrador.activo).apply()
            actualizarBotonVoz()
            if (narrador.activo) leerPagina(pager.currentItem)
        }

        if (total == 0) {
            findViewById<View>(R.id.vacio).visibility = View.VISIBLE
            contador.visibility = View.GONE
            return
        }

        pager.adapter = PaginasAdapter(this, paginas) { x ->
            when {
                x < 0.25f -> irA(pager.currentItem - 1)   // toque en el borde izquierdo
                x > 0.75f -> irA(pager.currentItem + 1)   // toque en el borde derecho
                else -> mostrarContador()                  // toque al medio
            }
        }
        pager.offscreenPageLimit = 1
        pager.setPageTransformer(EfectoLibro())

        val clave = "pagina_$carpeta"
        pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                contador.text = "${position + 1} / $total"
                mostrarContador()
                prefs.edit().putInt(clave, position).apply()
                leerPagina(position)
            }
        })

        // Abre en la última página que se estaba mirando de este cuento
        val ultima = prefs.getInt(clave, 0).coerceIn(0, total - 1)
        pager.setCurrentItem(ultima, false)
        contador.text = "${ultima + 1} / $total"
        mostrarContador()
        leerPagina(ultima)
    }

    /** Lee en voz alta la página que se está mirando. */
    private fun leerPagina(pos: Int) {
        if (!::narrador.isInitialized) return
        when (val p = paginas.getOrNull(pos)) {
            is Pagina.Texto -> narrador.leer(p.texto)
            is Pagina.Imagen ->
                if (pos == 0 && titulo.isNotEmpty()) {
                    val n = if (numero > 0) "Cuento número $numero.\n" else ""
                    narrador.leer(n + titulo)
                } else narrador.callar()
            null -> narrador.callar()
        }
    }

    private fun actualizarBotonVoz() {
        botonVoz.text = if (narrador.activo) "🔊" else "🔇"
    }

    override fun onStop() {
        super.onStop()
        if (::narrador.isInitialized) narrador.callar()
    }

    override fun onDestroy() {
        if (::narrador.isInitialized) narrador.cerrar()
        super.onDestroy()
    }

    private fun irA(pos: Int) {
        if (pos in 0 until total) pager.setCurrentItem(pos, true)
    }

    private fun mostrarContador() {
        contador.removeCallbacks(ocultarContador)
        contador.animate().alpha(1f).setDuration(150)
        contador.postDelayed(ocultarContador, 2000)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) pantallaCompleta()
    }

    @Suppress("DEPRECATION")
    private fun pantallaCompleta() {
        if (Build.VERSION.SDK_INT >= 30) {
            window.insetsController?.let {
                it.hide(WindowInsets.Type.systemBars())
                it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN)
        }
    }

    /** Efecto al pasar: la página nueva aparece desde atrás y la anterior se desliza encima. */
    private class EfectoLibro : ViewPager2.PageTransformer {
        override fun transformPage(page: View, position: Float) {
            when {
                position <= -1f || position >= 1f -> page.alpha = 0f
                position <= 0f -> {
                    page.alpha = 1f
                    page.translationX = 0f
                    page.translationZ = 0f
                    page.scaleX = 1f
                    page.scaleY = 1f
                }
                else -> {
                    page.alpha = 1f - position * 0.6f
                    page.translationX = page.width * -position
                    page.translationZ = -1f
                    val s = 0.85f + 0.15f * (1f - abs(position))
                    page.scaleX = s
                    page.scaleY = s
                }
            }
        }
    }
}
