package com.example.myapplication

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View

class WorkingGameView(context: Context) : View(context) {
    private val paint = Paint()

    // Game variables
    private var roadScrollY = 0f
    private val roadScrollSpeed = 8f
    private var carXOffset = 0f
    private var score = 0
    private var fuel = 100f
    private var gameTime = 0
    private var isGameOver = false

    // Enemy cars and fuel collectibles
    private val enemyCars = mutableListOf<EnemyCar>()
    private val fuelItems = mutableListOf<FuelItem>()
    private var enemySpawnTimer = 0
    private var fuelSpawnTimer = 0
    private val enemySpawnInterval = 120 // frames
    private val fuelSpawnInterval = 300 // frames

    // Simple enemy car class
    data class EnemyCar(var x: Float, var y: Float, val speed: Float)

    // Simple fuel item class
    data class FuelItem(var x: Float, var y: Float, val speed: Float)

    // Animation thread
    private var isRunning = true
    private val animationThread = Thread {
        while (isRunning) {
            try {
                if (!isGameOver) {
                    // Update game state
                    roadScrollY += roadScrollSpeed
                    if (roadScrollY > 100f) roadScrollY = 0f

                    score += 1
                    fuel = (fuel - 0.05f).coerceAtLeast(0f)
                    gameTime++

                    // Spawn enemy cars
                    enemySpawnTimer++
                    if (enemySpawnTimer >= enemySpawnInterval) {
                        spawnEnemyCar()
                        enemySpawnTimer = 0
                    }

                    // Spawn fuel items
                    fuelSpawnTimer++
                    if (fuelSpawnTimer >= fuelSpawnInterval) {
                        spawnFuelItem()
                        fuelSpawnTimer = 0
                    }

                    // Update enemy cars
                    val enemyIterator = enemyCars.iterator()
                    while (enemyIterator.hasNext()) {
                        val enemy = enemyIterator.next()
                        enemy.y += enemy.speed
                        if (enemy.y > height) {
                            enemyIterator.remove()
                        }
                    }

                    // Update fuel items
                    val fuelIterator = fuelItems.iterator()
                    while (fuelIterator.hasNext()) {
                        val fuelItem = fuelIterator.next()
                        fuelItem.y += fuelItem.speed
                        if (fuelItem.y > height) {
                            fuelIterator.remove()
                        }
                    }

                    // Check game over
                    if (fuel <= 0f) {
                        isGameOver = true
                    }
                }

                // Trigger redraw on UI thread
                post { invalidate() }

                Thread.sleep(16) // ~60 FPS
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    init {
        animationThread.start()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()

        // Draw background
        canvas.drawColor(0xFF222222.toInt())

        // Draw road
        val roadWidth = w * 0.7f
        val roadLeft = (w - roadWidth) / 2
        paint.color = 0xFF444444.toInt()
        canvas.drawRect(roadLeft, 0f, roadLeft + roadWidth, h, paint)

        // Draw lane markings with scrolling
        paint.color = 0xFFFFFFFF.toInt()
        val laneX = w / 2 - 5f
        var laneY = -60f + roadScrollY
        while (laneY < h) {
            canvas.drawRect(laneX, laneY, laneX + 10f, laneY + 40f, paint)
            laneY += 100f
        }

        // Draw player car
        val carWidth = roadWidth / 6
        val carHeight = carWidth * 2
        val carX = w / 2 - carWidth / 2 + carXOffset
        val carY = h - carHeight - 60f
        paint.color = 0xFF2196F3.toInt()
        canvas.drawRect(carX, carY, carX + carWidth, carY + carHeight, paint)

        // Check collisions while drawing
        checkCollisions(carX, carY, carWidth, carHeight)

        // Draw enemy cars (red obstacles)
        paint.color = 0xFFFF0000.toInt()
        for (enemy in enemyCars) {
            canvas.drawRect(enemy.x, enemy.y, enemy.x + carWidth, enemy.y + carHeight, paint)
        }

        // Draw fuel items (yellow circles)
        paint.color = 0xFFFFEB3B.toInt()
        for (fuelItem in fuelItems) {
            val radius = carWidth / 3
            canvas.drawCircle(fuelItem.x + radius, fuelItem.y + radius, radius, paint)
        }

        // Draw UI
        paint.color = 0xFFFFFFFF.toInt()
        paint.textSize = 36f
        canvas.drawText("Score: $score", w / 2 - 80, 50f, paint)
        canvas.drawText("Fuel: ${fuel.toInt()}", 40f, 50f, paint)

        // Draw control buttons
        paint.color = 0xAA000000.toInt()
        val buttonWidth = w / 5
        val buttonHeight = 100f
        canvas.drawRect(0f, h - buttonHeight, buttonWidth, h, paint)
        canvas.drawRect(w - buttonWidth, h - buttonHeight, w, h, paint)

        paint.color = 0xFFFFFFFF.toInt()
        paint.textSize = 48f
        canvas.drawText("<", buttonWidth / 2 - 15, h - buttonHeight / 2 + 15, paint)
        canvas.drawText(">", w - buttonWidth / 2 - 15, h - buttonHeight / 2 + 15, paint)

        // Game over screen
        if (isGameOver) {
            paint.color = 0xAA000000.toInt()
            canvas.drawRect(0f, 0f, w, h, paint)
            paint.color = 0xFFFFFFFF.toInt()
            paint.textSize = 60f
            canvas.drawText("Game Over", w / 2 - 120, h / 2, paint)
            paint.textSize = 36f
            canvas.drawText("Final Score: $score", w / 2 - 100, h / 2 + 60, paint)
            canvas.drawText("Tap to restart", w / 2 - 80, h / 2 + 120, paint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val w = width.toFloat()
        val h = height.toFloat()
        val buttonWidth = w / 5
        val buttonHeight = 100f
        val roadWidth = w * 0.7f
        val carWidth = roadWidth / 6
        val maxOffset = roadWidth / 2 - carWidth / 2

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                if (isGameOver) {
                    // Restart game
                    restartGame()
                    return true
                }

                if (event.y > h - buttonHeight) {
                    if (event.x < buttonWidth) {
                        // Left button
                        carXOffset = (carXOffset - 20f).coerceAtLeast(-maxOffset)
                        return true
                    } else if (event.x > w - buttonWidth) {
                        // Right button
                        carXOffset = (carXOffset + 20f).coerceAtMost(maxOffset)
                        return true
                    }
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (!isGameOver && event.y > h - buttonHeight) {
                    if (event.x < buttonWidth) {
                        carXOffset = (carXOffset - 20f).coerceAtLeast(-maxOffset)
                        return true
                    } else if (event.x > w - buttonWidth) {
                        carXOffset = (carXOffset + 20f).coerceAtMost(maxOffset)
                        return true
                    }
                }
            }
        }
        return super.onTouchEvent(event)
    }

    private fun checkCollisions(carX: Float, carY: Float, carWidth: Float, carHeight: Float) {
        // Check enemy car collisions
        val enemyIterator = enemyCars.iterator()
        while (enemyIterator.hasNext()) {
            val enemy = enemyIterator.next()
            if (carX < enemy.x + carWidth && carX + carWidth > enemy.x &&
                carY < enemy.y + carHeight && carY + carHeight > enemy.y) {
                // Collision with enemy car - game over
                isGameOver = true
                return
            }
        }

        // Check fuel item collisions
        val fuelIterator = fuelItems.iterator()
        while (fuelIterator.hasNext()) {
            val fuelItem = fuelIterator.next()
            val radius = carWidth / 3
            if (carX < fuelItem.x + radius * 2 && carX + carWidth > fuelItem.x &&
                carY < fuelItem.y + radius * 2 && carY + carHeight > fuelItem.y) {
                // Collected fuel
                fuel = (fuel + 20f).coerceAtMost(100f)
                score += 100
                fuelIterator.remove()
            }
        }
    }

    private fun spawnEnemyCar() {
        val roadWidth = width * 0.7f
        val roadLeft = (width - roadWidth) / 2
        val carWidth = roadWidth / 6
        val lanes = 3
        val laneWidth = roadWidth / lanes
        val randomLane = (0 until lanes).random()
        val enemyX = roadLeft + randomLane * laneWidth + (laneWidth - carWidth) / 2

        enemyCars.add(EnemyCar(enemyX, -100f, roadScrollSpeed + 3f))
    }

    private fun spawnFuelItem() {
        val roadWidth = width * 0.7f
        val roadLeft = (width - roadWidth) / 2
        val carWidth = roadWidth / 6
        val fuelX = roadLeft + (Math.random() * (roadWidth - carWidth)).toFloat()

        fuelItems.add(FuelItem(fuelX, -100f, roadScrollSpeed))
    }

    fun stopGame() {
        isRunning = false
    }

    private fun restartGame() {
        isGameOver = false
        score = 0
        fuel = 100f
        carXOffset = 0f
        gameTime = 0
        enemySpawnTimer = 0
        fuelSpawnTimer = 0
        enemyCars.clear()
        fuelItems.clear()
    }
}
