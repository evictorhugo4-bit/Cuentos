package com.victor.cuento

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Matrix
import android.graphics.RectF
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.widget.ImageView
import kotlin.math.min

/**
 * Imagen con zoom: pellizcar o doble toque.
 * Sin zoom deja que el ViewPager pase de pagina; con zoom permite mover la imagen.
 */
@SuppressLint("AppCompatCustomView")
class ZoomImageView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : ImageView(context, attrs) {

    /** Se llama con la posicion X del toque (0.0 = borde izquierdo, 1.0 = borde derecho). */
    var alTocar: ((Float) -> Unit)? = null

    private val matriz = Matrix()
    private var zoom = 1f
    private val zoomMax = 5f

    val conZoom: Boolean get() = zoom > 1.01f

    private val detectorEscala = ScaleGestureDetector(context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(d: ScaleGestureDetector): Boolean {
                zoomPor(d.scaleFactor, d.focusX, d.focusY)
                return true
            }
        })

    private val detectorGestos = GestureDetector(context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true

            override fun onDoubleTap(e: MotionEvent): Boolean {
                if (conZoom) reiniciar() else zoomPor(2.5f, e.x, e.y)
                return true
            }

            override fun onScroll(e1: MotionEvent?, e2: MotionEvent, dx: Float, dy: Float): Boolean {
                if (conZoom) {
                    matriz.postTranslate(-dx, -dy)
                    acomodar()
                    imageMatrix = matriz
                }
                return true
            }

            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                if (width > 0) alTocar?.invoke(e.x / width)
                return true
            }
        })

    init {
        scaleType = ScaleType.MATRIX
    }

    fun reiniciar() {
        val d = drawable ?: return
        if (width == 0 || height == 0 || d.intrinsicWidth <= 0) return
        val dw = d.intrinsicWidth.toFloat()
        val dh = d.intrinsicHeight.toFloat()
        val s = min(width / dw, height / dh)
        matriz.reset()
        matriz.setScale(s, s)
        matriz.postTranslate((width - dw * s) / 2f, (height - dh * s) / 2f)
        zoom = 1f
        imageMatrix = matriz
    }

    private fun zoomPor(factor: Float, fx: Float, fy: Float) {
        val nuevo = (zoom * factor).coerceIn(1f, zoomMax)
        val real = nuevo / zoom
        zoom = nuevo
        matriz.postScale(real, real, fx, fy)
        acomodar()
        imageMatrix = matriz
    }

    /** Evita que la imagen se salga de la pantalla. */
    private fun acomodar() {
        val d = drawable ?: return
        val r = RectF(0f, 0f, d.intrinsicWidth.toFloat(), d.intrinsicHeight.toFloat())
        matriz.mapRect(r)
        val dx = when {
            r.width() <= width -> (width - r.width()) / 2f - r.left
            r.left > 0 -> -r.left
            r.right < width -> width - r.right
            else -> 0f
        }
        val dy = when {
            r.height() <= height -> (height - r.height()) / 2f - r.top
            r.top > 0 -> -r.top
            r.bottom < height -> height - r.bottom
            else -> 0f
        }
        matriz.postTranslate(dx, dy)
    }

    override fun setImageBitmap(bm: android.graphics.Bitmap?) {
        super.setImageBitmap(bm)
        post { reiniciar() }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        reiniciar()
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        detectorEscala.onTouchEvent(event)
        detectorGestos.onTouchEvent(event)
        // Con zoom (o con dos dedos) el ViewPager no se lleva el gesto
        parent?.requestDisallowInterceptTouchEvent(conZoom || event.pointerCount > 1)
        return true
    }
}
