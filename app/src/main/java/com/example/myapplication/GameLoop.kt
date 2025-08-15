package com.example.myapplication

import android.graphics.Canvas
import android.view.SurfaceHolder

class GameLoop(private val gameView: GameView, private val surfaceHolder: SurfaceHolder) : Thread() {
    var running = false
    private val targetFPS = 60

    override fun run() {
        var startTime: Long
        var timeMillis: Long
        var waitTime: Long
        val targetTime = (1000 / targetFPS).toLong()

        while (running) {
            startTime = System.nanoTime()
            var canvas: Canvas? = null
            try {
                canvas = surfaceHolder.lockCanvas()
                synchronized(surfaceHolder) {
                    if (canvas != null) {
                        gameView.draw(canvas)
                    }
                }
            } finally {
                if (canvas != null) {
                    surfaceHolder.unlockCanvasAndPost(canvas)
                }
            }
            timeMillis = (System.nanoTime() - startTime) / 1000000
            waitTime = targetTime - timeMillis
            if (waitTime > 0) {
                try {
                    sleep(waitTime)
                } catch (e: Exception) {}
            }
        }
    }
}

