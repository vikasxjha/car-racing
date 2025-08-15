package com.example.myapplication

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.MotionEvent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.random.Random

class GameView(context: Context, attrs: AttributeSet? = null) : SurfaceView(context, attrs), SurfaceHolder.Callback, SensorEventListener {
    private lateinit var gameLoop: GameLoop
    private lateinit var soundManager: SoundManager
    private val context = context

    // Road and car rendering variables
    private val roadColor = 0xFF444444.toInt()
    private val laneColor = 0xFFFFFFFF.toInt()
    private val carColor = 0xFF2196F3.toInt()
    private val roadWidthRatio = 0.7f
    private val laneWidth = 10f
    private val laneHeight = 60f
    private val laneGap = 40f
    private var roadScrollY = 0f
    private val roadScrollSpeed = 12f

    // Enemy car and fuel collectible placeholders
    private var enemyCarY = -300f
    private val enemyCarColor = 0xFFD32F2F.toInt()
    private var fuelY = -600f
    private val fuelColor = 0xFFFFEB3B.toInt()
    private val enemyCarSpeed = 14f
    private val fuelSpeed = 12f

    // Player car position and movement
    private var carXOffset = 0f
    private var carTouchStartX = 0f
    private var carMoveStartX = 0f
    private var carMoveMode = "NONE" // NONE, BUTTON, SWIPE, TILT

    // Scoring and fuel
    private var score = 0
    private var fuel = 100
    private val fuelMax = 100
    private val fuelUsageRate = 0.15f

    // Tilt control variables
    private var sensorManager: SensorManager? = null
    private var tiltEnabled = false
    private var tiltValue = 0f

    // Game state
    private var isGameOver = false

    // Multiple enemy cars system
    private val enemyCars = mutableListOf<EnemyCar>()
    private var enemySpawnTimer = 0
    private val enemySpawnInterval = 120 // frames between spawns
    private var gameTime = 0

    init {
        holder.addCallback(this)
        isFocusable = true
        sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        soundManager = SoundManager(context)
    }

    fun enableTiltControl(enable: Boolean) {
        tiltEnabled = enable
        if (enable) {
            sensorManager?.registerListener(this, sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER), SensorManager.SENSOR_DELAY_GAME)
        } else {
            sensorManager?.unregisterListener(this)
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (tiltEnabled && event?.sensor?.type == Sensor.TYPE_ACCELEROMETER) {
            tiltValue = event.values[0] // X axis
        }
    }
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun surfaceCreated(holder: SurfaceHolder) {
        try {
            gameLoop = GameLoop(this, holder)
            gameLoop.running = true
            gameLoop.start()
            soundManager.playBackgroundMusic()
        } catch (e: Exception) {
            // Handle any initialization errors
            e.printStackTrace()
        }
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        gameLoop.running = false
        gameLoop.join()
        soundManager.release()
        AssetManager.release()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        // Load assets when surface dimensions are available
        if (width > 0 && height > 0) {
            val carWidth = (width * roadWidthRatio / 6).toInt()
            val carHeight = (carWidth * 2)
            AssetManager.loadAssets(context, carWidth, carHeight)
        }
    }

    // Collision detection helper
    private fun rectsIntersect(ax: Float, ay: Float, aw: Float, ah: Float, bx: Float, by: Float, bw: Float, bh: Float): Boolean {
        return ax < bx + bw && ax + aw > bx && ay < by + bh && ay + ah > by
    }

    // Difficulty progression system
    private fun getDifficultyLevel(): Int = gameTime / 3600 // Level up every minute (3600 frames at 60fps)

    private fun getAdjustedSpawnInterval(): Int {
        val baseInterval = 120
        val difficultyLevel = getDifficultyLevel()
        return (baseInterval - difficultyLevel * 10).coerceAtLeast(30) // Minimum 0.5 second between spawns
    }

    private fun getAdjustedFuelUsageRate(): Float {
        val baseFuelUsage = 0.15f
        val difficultyLevel = getDifficultyLevel()
        return baseFuelUsage + (difficultyLevel * 0.02f) // Fuel depletes faster at higher levels
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val roadWidth = w * roadWidthRatio
        val roadLeft = (w - roadWidth) / 2
        val roadRight = roadLeft + roadWidth

        // Scroll road
        roadScrollY += roadScrollSpeed
        if (roadScrollY > laneHeight + laneGap) roadScrollY = 0f

        // Draw road
        canvas.drawColor(0xFF222222.toInt()) // background
        val paint = android.graphics.Paint()
        paint.color = roadColor
        canvas.drawRect(roadLeft, 0f, roadRight, h, paint)

        // Draw lane markings
        paint.color = laneColor
        val laneX = w / 2 - laneWidth / 2
        var laneY = -laneHeight + roadScrollY
        while (laneY < h) {
            canvas.drawRect(laneX, laneY, laneX + laneWidth, laneY + laneHeight, paint)
            laneY += laneHeight + laneGap
        }

        // Draw player car with improved graphics
        val carWidth = roadWidth / 6
        val carHeight = carWidth * 2
        var carX = w / 2 - carWidth / 2 + carXOffset
        val carY = h - carHeight - 60f

        AssetManager.getPlayerCarBitmap()?.let { bitmap ->
            val scaledBitmap = Bitmap.createScaledBitmap(bitmap, carWidth.toInt(), carHeight.toInt(), true)
            canvas.drawBitmap(scaledBitmap, carX, carY, null)
        } ?: run {
            // Fallback to rectangle if bitmap not available
            paint.color = carColor
            canvas.drawRect(carX, carY, carX + carWidth, carY + carHeight, paint)
        }

        // Only update game if not over
        if (!isGameOver) {
            gameTime++

            // Spawn enemy cars with dynamic difficulty
            enemySpawnTimer++
            val currentSpawnInterval = getAdjustedSpawnInterval()
            if (enemySpawnTimer >= currentSpawnInterval) {
                spawnEnemyCar(roadWidth, carWidth, carHeight)
                enemySpawnTimer = 0
            }

            // Update and draw enemy cars with improved graphics
            val iterator = enemyCars.iterator()
            while (iterator.hasNext()) {
                val enemyCar = iterator.next()
                enemyCar.update()

                if (enemyCar.y > h) {
                    iterator.remove()
                    continue
                }

                // Draw enemy car with improved graphics
                AssetManager.getEnemyCarBitmap()?.let { bitmap ->
                    val scaledBitmap = Bitmap.createScaledBitmap(bitmap, carWidth.toInt(), carHeight.toInt(), true)
                    canvas.drawBitmap(scaledBitmap, enemyCar.x, enemyCar.y, null)
                } ?: run {
                    // Fallback to rectangle
                    paint.color = enemyCarColor
                    canvas.drawRect(enemyCar.x, enemyCar.y, enemyCar.x + carWidth, enemyCar.y + carHeight, paint)
                }

                // Collision detection with player
                if (rectsIntersect(carX, carY, carWidth, carHeight, enemyCar.x, enemyCar.y, carWidth, carHeight)) {
                    isGameOver = true
                    soundManager.playCrashSound()
                    soundManager.pauseBackgroundMusic()
                    saveHighScore(score)
                }
            }

            // Draw fuel collectible with improved graphics
            val fuelRadius = carWidth / 2.5f
            val fuelX = w / 2 + roadWidth / 4

            AssetManager.getFuelBitmap()?.let { bitmap ->
                val fuelSize = (fuelRadius * 2).toInt()
                val scaledBitmap = Bitmap.createScaledBitmap(bitmap, fuelSize, fuelSize, true)
                canvas.drawBitmap(scaledBitmap, fuelX - fuelRadius, fuelY - fuelRadius, null)
            } ?: run {
                // Fallback to circle
                paint.color = fuelColor
                canvas.drawCircle(fuelX, fuelY, fuelRadius, paint)
            }

            fuelY += fuelSpeed
            if (fuelY > h) fuelY = -600f

            // Collision detection: fuel
            if (rectsIntersect(carX, carY, carWidth, carHeight, fuelX - fuelRadius, fuelY - fuelRadius, fuelRadius * 2, fuelRadius * 2)) {
                fuel = (fuel + 30).coerceAtMost(fuelMax)
                score += 50
                fuelY = -600f
                soundManager.playFuelSound()
            }

            // Check fuel depletion
            if (fuel <= 0) {
                isGameOver = true
                soundManager.playCrashSound()
                soundManager.pauseBackgroundMusic()
                saveHighScore(score)
            }

            // Score and fuel logic with difficulty scaling
            score += 1 + getDifficultyLevel() // More points at higher levels
            val currentFuelUsage = getAdjustedFuelUsageRate()
            fuel = (fuel - currentFuelUsage).toInt().coerceAtLeast(0)
        }

        // Draw score and fuel
        paint.color = 0xFFFFFFFF.toInt()
        paint.textSize = 48f
        canvas.drawText("Score: $score", w / 2 - 100, 60f, paint)
        canvas.drawText("Fuel: $fuel", 40f, 60f, paint)

        // Draw difficulty level indicator
        paint.color = 0xFFFFFFFF.toInt()
        paint.textSize = 36f
        canvas.drawText("Level: ${getDifficultyLevel() + 1}", w - 200, 60f, paint)

        // On-screen left/right buttons
        val buttonWidth = w / 5
        val buttonHeight = 120f
        paint.color = 0xAA000000.toInt()
        canvas.drawRect(0f, h - buttonHeight, buttonWidth, h, paint)
        canvas.drawRect(w - buttonWidth, h - buttonHeight, w, h, paint)
        paint.color = 0xFFFFFFFF.toInt()
        paint.textSize = 60f
        canvas.drawText("<", buttonWidth / 2 - 20, h - buttonHeight / 2 + 20, paint)
        canvas.drawText(">", w - buttonWidth / 2 - 20, h - buttonHeight / 2 + 20, paint)

        // Tilt control
        if (tiltEnabled) {
            carXOffset -= tiltValue * 4f
            val maxOffset = roadWidth/2 - carWidth/2
            carXOffset = carXOffset.coerceIn(-maxOffset, maxOffset)
        }

        // Game Over overlay
        if (isGameOver) {
            paint.color = 0xAA000000.toInt()
            canvas.drawRect(0f, 0f, w, h, paint)
            paint.color = 0xFFFFFFFF.toInt()
            paint.textSize = 80f
            canvas.drawText("Game Over", w / 2 - 180, h / 2 - 80, paint)
            paint.textSize = 48f
            canvas.drawText("Score: $score", w / 2 - 100, h / 2, paint)
            // Draw Restart button
            paint.color = 0xFF2196F3.toInt()
            val btnW = w / 3
            val btnH = 100f
            val btnY = h / 2 + 80
            canvas.drawRect(w / 2 - btnW / 2, btnY, w / 2 + btnW / 2, btnY + btnH, paint)
            paint.color = 0xFFFFFFFF.toInt()
            paint.textSize = 48f
            canvas.drawText("Restart", w / 2 - 70, btnY + 65, paint)
        }
    }

    private fun spawnEnemyCar(roadWidth: Float, carWidth: Float, carHeight: Float) {
        val lanes = 3
        val laneWidth = roadWidth / lanes
        val randomLane = Random.nextInt(0, lanes)
        val carX = (width.toFloat() - roadWidth) / 2 + randomLane * laneWidth + (laneWidth - carWidth) / 2

        // Enhanced difficulty progression
        val difficultyLevel = getDifficultyLevel()
        val baseSpeed = 14f
        val speedIncrease = difficultyLevel * 2f // More aggressive speed increase
        val randomSpeedVariation = Random.nextFloat() * 4f - 2f // Random between -2f and 2f
        val enemySpeed = baseSpeed + speedIncrease + randomSpeedVariation

        val placeholderBitmap = android.graphics.Bitmap.createBitmap(carWidth.toInt(), carHeight.toInt(), android.graphics.Bitmap.Config.ARGB_8888)
        enemyCars.add(EnemyCar(carX, -carHeight, enemySpeed, placeholderBitmap))
    }

    private fun restartGame() {
        isGameOver = false
        score = 0
        fuel = fuelMax
        enemyCarY = -300f
        fuelY = -600f
        carXOffset = 0f
        gameTime = 0
        enemySpawnTimer = 0
        enemyCars.clear()
        soundManager.playBackgroundMusic()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val w = width.toFloat()
        val h = height.toFloat()
        val roadWidth = w * roadWidthRatio
        val carWidth = roadWidth / 6

        // Handle game over button
        if (isGameOver && event.action == MotionEvent.ACTION_DOWN) {
            val btnW = w / 3
            val btnH = 100f
            val btnY = h / 2 + 80
            if (event.x > w / 2 - btnW / 2 && event.x < w / 2 + btnW / 2 && event.y > btnY && event.y < btnY + btnH) {
                restartGame()
                return true
            }
        }

        // Controls if not game over
        if (!isGameOver) {
            val buttonWidth = w / 5
            val buttonHeight = 120f
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    if (event.y > h - buttonHeight) {
                        if (event.x < buttonWidth) {
                            carXOffset -= 30f
                            val maxOffset = roadWidth/2 - carWidth/2
                            carXOffset = carXOffset.coerceIn(-maxOffset, maxOffset)
                            carMoveMode = "BUTTON"
                            return true
                        } else if (event.x > w - buttonWidth) {
                            carXOffset += 30f
                            val maxOffset = roadWidth/2 - carWidth/2
                            carXOffset = carXOffset.coerceIn(-maxOffset, maxOffset)
                            carMoveMode = "BUTTON"
                            return true
                        }
                    }
                    carTouchStartX = event.x
                    carMoveStartX = carXOffset
                    carMoveMode = "SWIPE"
                }
                MotionEvent.ACTION_MOVE -> {
                    if (event.y > h - buttonHeight) {
                        if (event.x < buttonWidth) {
                            carXOffset -= 30f
                            val maxOffset = roadWidth/2 - carWidth/2
                            carXOffset = carXOffset.coerceIn(-maxOffset, maxOffset)
                            carMoveMode = "BUTTON"
                            return true
                        } else if (event.x > w - buttonWidth) {
                            carXOffset += 30f
                            val maxOffset = roadWidth/2 - carWidth/2
                            carXOffset = carXOffset.coerceIn(-maxOffset, maxOffset)
                            carMoveMode = "BUTTON"
                            return true
                        }
                    }
                    if (carMoveMode == "SWIPE") {
                        val dx = event.x - carTouchStartX
                        carXOffset = (carMoveStartX + dx).coerceIn(-roadWidth/2 + carWidth/2, roadWidth/2 - carWidth/2)
                    }
                }
                MotionEvent.ACTION_UP -> {
                    carMoveMode = "NONE"
                }
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun saveHighScore(currentScore: Int) {
        val prefs = context.getSharedPreferences("game_prefs", Context.MODE_PRIVATE)
        val highScore = prefs.getInt("high_score", 0)
        if (currentScore > highScore) {
            prefs.edit().putInt("high_score", currentScore).apply()
        }
    }

    private fun getHighScore(): Int {
        val prefs = context.getSharedPreferences("game_prefs", Context.MODE_PRIVATE)
        return prefs.getInt("high_score", 0)
    }
}
