package com.example.myapplication

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.RectF

class FuelItem(var x: Float, var y: Float, val bitmap: Bitmap) {
    val width = bitmap.width.toFloat()
    val height = bitmap.height.toFloat()
    val rect: RectF
        get() = RectF(x, y, x + width, y + height)

    fun update(speed: Float) {
        y += speed
    }

    fun draw(canvas: Canvas) {
        canvas.drawBitmap(bitmap, x, y, null)
    }
}

