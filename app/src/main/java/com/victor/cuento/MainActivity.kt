package com.victor.cuento

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.concurrent.Executors

/** Pantalla de inicio: lista de cuentos con su portada. */
class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val cuentos = Cuentos.lista(this)
        if (cuentos.isEmpty()) {
            findViewById<View>(R.id.vacio).visibility = View.VISIBLE
            return
        }
        val lista = findViewById<RecyclerView>(R.id.lista)
        lista.layoutManager = LinearLayoutManager(this)
        lista.adapter = CuentosAdapter(cuentos)
    }

    private inner class CuentosAdapter(val cuentos: List<Cuento>) :
        RecyclerView.Adapter<CuentosAdapter.Holder>() {

        inner class Holder(v: View) : RecyclerView.ViewHolder(v) {
            val portada: ImageView = v.findViewById(R.id.portada)
            val titulo: TextView = v.findViewById(R.id.titulo)
            var cargando: String? = null
        }

        private val hilo = Executors.newFixedThreadPool(2)
        private val principal = Handler(Looper.getMainLooper())
        private val ancho = resources.displayMetrics.widthPixels

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
            LayoutInflater.from(parent.context).inflate(R.layout.item_cuento, parent, false)
        )

        override fun getItemCount() = cuentos.size

        override fun onBindViewHolder(h: Holder, position: Int) {
            val c = cuentos[position]
            h.titulo.text = "${c.numero}. ${c.titulo}"
            h.portada.setImageDrawable(null)
            h.cargando = c.portada
            c.portada?.let { ruta ->
                hilo.execute {
                    val bmp = Cuentos.cargarImagen(this@MainActivity, ruta, ancho)
                    principal.post { if (h.cargando == ruta && bmp != null) h.portada.setImageBitmap(bmp) }
                }
            }
            h.itemView.setOnClickListener {
                startActivity(Intent(this@MainActivity, LectorActivity::class.java)
                    .putExtra(LectorActivity.EXTRA_CARPETA, c.carpeta)
                    .putExtra(LectorActivity.EXTRA_TITULO, c.titulo)
                    .putExtra(LectorActivity.EXTRA_NUMERO, c.numero))
            }
        }
    }
}
