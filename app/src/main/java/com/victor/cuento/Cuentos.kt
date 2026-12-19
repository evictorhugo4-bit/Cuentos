package com.victor.cuento

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory

data class Cuento(val numero: Int, val carpeta: String, val titulo: String, val portada: String?)

/** Una página del cuento: imagen o texto. */
sealed class Pagina {
    data class Imagen(val ruta: String) : Pagina()
    data class Texto(val texto: String) : Pagina()
}

object Cuentos {
    private val IMAGENES = setOf("jpg", "jpeg", "png", "webp")

    private fun numero(nombre: String) =
        nombre.takeWhile { it.isDigit() }.toIntOrNull() ?: Int.MAX_VALUE

    private val orden = compareBy<String>({ numero(it) }, { it.lowercase() })

    private fun ext(nombre: String) = nombre.substringAfterLast('.', "").lowercase()

    private fun leer(context: Context, ruta: String) =
        context.assets.open(ruta).bufferedReader(Charsets.UTF_8).use { it.readText() }.trim()

    fun lista(context: Context): List<Cuento> {
        val carpetas = (context.assets.list("cuentos") ?: emptyArray())
            .filter { !it.contains('.') }      // solo carpetas
            .sortedWith(orden)
        return carpetas.mapNotNull { carpeta ->
            val archivos = context.assets.list("cuentos/$carpeta") ?: return@mapNotNull null
            if (archivos.isEmpty()) return@mapNotNull null
            val titulo = if ("titulo.txt" in archivos) leer(context, "cuentos/$carpeta/titulo.txt")
            else carpeta.dropWhile { it.isDigit() || it == '-' }.replace('-', ' ')
            val portada = archivos.filter { ext(it) in IMAGENES }.sortedWith(orden).firstOrNull()
            Cuento(numero(carpeta), carpeta, titulo, portada?.let { "cuentos/$carpeta/$it" })
        }
    }

    fun paginas(context: Context, carpeta: String): List<Pagina> {
        val todos = context.assets.list("cuentos/$carpeta") ?: emptyArray()
        val archivos = todos
            .filter { numero(it) != Int.MAX_VALUE }   // ignora titulo.txt y otros sin número
            .sortedWith(orden)
        // cuento.txt: todo el texto en un archivo, cada página separada por una línea "---"
        val texto = if ("cuento.txt" in todos) {
            leer(context, "cuentos/$carpeta/cuento.txt")
                .split(Regex("(?m)^\\s*---\\s*$"))
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { Pagina.Texto(it) }
        } else emptyList()
        return archivos.mapNotNull { a ->
            val ruta = "cuentos/$carpeta/$a"
            when (ext(a)) {
                in IMAGENES -> Pagina.Imagen(ruta)
                "txt" -> Pagina.Texto(leer(context, ruta))
                else -> null
            }
        } + texto
    }

    /** Lee una imagen reducida para que no ocupe más memoria de la necesaria. */
    fun cargarImagen(context: Context, ruta: String, ladoMax: Int): Bitmap? = try {
        val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.assets.open(ruta).use { BitmapFactory.decodeStream(it, null, medidas) }
        var muestra = 1
        while (maxOf(medidas.outWidth, medidas.outHeight) / (muestra * 2) >= ladoMax) muestra *= 2
        val opciones = BitmapFactory.Options().apply { inSampleSize = muestra }
        context.assets.open(ruta).use { BitmapFactory.decodeStream(it, null, opciones) }
    } catch (e: Exception) {
        null
    } catch (e: OutOfMemoryError) {
        null
    }
}
