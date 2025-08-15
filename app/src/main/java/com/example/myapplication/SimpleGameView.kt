package com.example.myapplication

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View

class SimpleGameView(context: Context) : View(context) {
    private val paint = Paint()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // Draw a simple test screen to verify rendering works
        canvas.drawColor(0xFF222222.toInt()) // Dark gray background

        paint.color = 0xFFFFFFFF.toInt()
        paint.textSize = 48f
        canvas.drawText("Game Loading...", 100f, 200f, paint)

        // Draw a simple road
        paint.color = 0xFF444444.toInt()
        val roadWidth = width * 0.7f
        val roadLeft = (width - roadWidth) / 2
        canvas.drawRect(roadLeft, 0f, roadLeft + roadWidth, height.toFloat(), paint)

        // Draw lane markings
        paint.color = 0xFFFFFFFF.toInt()
        val laneX = width / 2f - 5f
        for (y in 0 until height step 100) {
            canvas.drawRect(laneX, y.toFloat(), laneX + 10f, y + 60f, paint)
        }

        // Draw a simple car
        paint.color = 0xFF2196F3.toInt()
        val carX = width / 2f - 30f
        val carY = height - 120f
        canvas.drawRect(carX, carY, carX + 60f, carY + 100f, paint)
    }
}
