package com.example.myapplication

import android.content.Context
import android.graphics.*

object AssetManager {
    private var playerCarBitmap: Bitmap? = null
    private var enemyCarBitmap: Bitmap? = null
    private var fuelBitmap: Bitmap? = null

    fun loadAssets(context: Context, carWidth: Int, carHeight: Int) {
        playerCarBitmap = createPlayerCarBitmap(carWidth, carHeight)
        enemyCarBitmap = createEnemyCarBitmap(carWidth, carHeight)
        fuelBitmap = createFuelBitmap(carWidth / 2)
    }

    private fun createPlayerCarBitmap(width: Int, height: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Car body (blue)
        paint.color = 0xFF2196F3.toInt()
        canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), 8f, 8f, paint)

        // Car windows (darker blue)
        paint.color = 0xFF1565C0.toInt()
        canvas.drawRoundRect(RectF(width * 0.1f, height * 0.2f, width * 0.9f, height * 0.6f), 4f, 4f, paint)

        // Car lights (white)
        paint.color = 0xFFFFFFFF.toInt()
        canvas.drawCircle(width * 0.2f, height * 0.1f, width * 0.08f, paint)
        canvas.drawCircle(width * 0.8f, height * 0.1f, width * 0.08f, paint)

        return bitmap
    }

    private fun createEnemyCarBitmap(width: Int, height: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Car body (red)
        paint.color = 0xFFD32F2F.toInt()
        canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), 8f, 8f, paint)

        // Car windows (darker red)
        paint.color = 0xFFB71C1C.toInt()
        canvas.drawRoundRect(RectF(width * 0.1f, height * 0.4f, width * 0.9f, height * 0.8f), 4f, 4f, paint)

        // Car lights (white)
        paint.color = 0xFFFFFFFF.toInt()
        canvas.drawCircle(width * 0.2f, height * 0.9f, width * 0.08f, paint)
        canvas.drawCircle(width * 0.8f, height * 0.9f, width * 0.08f, paint)

        return bitmap
    }

    private fun createFuelBitmap(size: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Fuel container (yellow circle)
        paint.color = 0xFFFFEB3B.toInt()
        canvas.drawCircle(size / 2f, size / 2f, size / 2f - 2, paint)

        // Fuel symbol (black)
        paint.color = 0xFF000000.toInt()
        paint.textSize = size * 0.6f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("F", size / 2f, size * 0.7f, paint)

        return bitmap
    }

    fun getPlayerCarBitmap(): Bitmap? = playerCarBitmap
    fun getEnemyCarBitmap(): Bitmap? = enemyCarBitmap
    fun getFuelBitmap(): Bitmap? = fuelBitmap

    fun release() {
        playerCarBitmap?.recycle()
        enemyCarBitmap?.recycle()
        fuelBitmap?.recycle()
        playerCarBitmap = null
        enemyCarBitmap = null
        fuelBitmap = null
    }
}
