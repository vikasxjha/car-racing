package com.example.myapplication

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.RectF

class EnemyCar(var x: Float, var y: Float, val speed: Float, val bitmap: Bitmap) {
    val width = bitmap.width.toFloat()
    val height = bitmap.height.toFloat()
    val rect: RectF
        get() = RectF(x, y, x + width, y + height)

    fun update() {
        y += speed
    }

    fun draw(canvas: Canvas) {
        canvas.drawBitmap(bitmap, x, y, null)
    }
}

