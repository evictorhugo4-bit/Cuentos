package com.victor.cuento

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.util.concurrent.Executors

class PaginasAdapter(
    private val context: Context,
    private val paginas: List<Pagina>,
    private val alTocar: (Float) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    class HolderImagen(val imagen: ZoomImageView) : RecyclerView.ViewHolder(imagen) {
        var cargando: String? = null
    }

    class HolderTexto(v: View) : RecyclerView.ViewHolder(v) {
        val texto: TextView = v.findViewById(R.id.texto)
    }

    private val hilo = Executors.newFixedThreadPool(2)
    private val principal = Handler(Looper.getMainLooper())
    private val ladoMax = context.resources.displayMetrics.let {
        maxOf(it.widthPixels, it.heightPixels) * 2   // x2 para que el zoom se vea nítido
    }

    override fun getItemViewType(position: Int) =
        if (paginas[position] is Pagina.Imagen) 0 else 1

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == 0) {
            val v = inflater.inflate(R.layout.item_pagina, parent, false) as ZoomImageView
            v.alTocar = alTocar
            HolderImagen(v)
        } else {
            HolderTexto(inflater.inflate(R.layout.item_texto, parent, false))
        }
    }

    override fun getItemCount() = paginas.size

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val p = paginas[position]) {
            is Pagina.Texto -> {
                holder as HolderTexto
                holder.texto.text = p.texto
                holder.itemView.scrollTo(0, 0)
            }
            is Pagina.Imagen -> {
                holder as HolderImagen
                holder.cargando = p.ruta
                holder.imagen.setImageDrawable(null)
                hilo.execute {
                    val bmp = Cuentos.cargarImagen(context, p.ruta, ladoMax)
                    principal.post {
                        if (holder.cargando == p.ruta && bmp != null) holder.imagen.setImageBitmap(bmp)
                    }
                }
            }
        }
    }
}
