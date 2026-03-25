package com.example.beachchase

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import kotlin.math.max
import kotlin.math.min

/**
 * Lightweight custom game loop for a 2D chase game.
 * Draws everything with Canvas to avoid heavy dependencies and keep performance stable
 * on mid-range devices.
 */
class BeachChaseGameView(context: Context) : SurfaceView(context), Runnable {

    private val holderRef: SurfaceHolder = holder
    @Volatile
    private var running = false
    private var gameThread: Thread? = null

    // 16:9 virtual coordinate system; scaled to actual device in draw pass.
    private val virtualWidth = 1600f
    private val virtualHeight = 900f

    private val runner = CharacterState(250f, 680f, 56f, Color.parseColor("#F4511E"))
    private val chaser = CharacterState(1160f, 680f, 56f, Color.parseColor("#283593"))

    private var leftPressed = false
    private var rightPressed = false
    private var gameOver = false
    private var startedAtMs = System.currentTimeMillis()
    private var survivedMs = 0L
    private var bestMs = 0L

    private val playerSpeed = 540f
    private var chaserSpeed = 350f

    private val uiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 42f
    }

    private val beachSandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F4D28A") }
    private val seaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#3FA7D6") }
    private val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#8BD3FF") }
    private val buttonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#66000000") }
    private val restartPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#AA1B5E20") }

    private val toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 70)

    // Input / UI regions in virtual coordinates.
    private val leftButton = RectF(60f, virtualHeight - 180f, 220f, virtualHeight - 20f)
    private val rightButton = RectF(250f, virtualHeight - 180f, 410f, virtualHeight - 20f)
    private val restartButton = RectF(
        virtualWidth / 2f - 170f,
        virtualHeight / 2f + 30f,
        virtualWidth / 2f + 170f,
        virtualHeight / 2f + 130f
    )

    override fun run() {
        var lastMs = System.currentTimeMillis()
        while (running) {
            if (!holderRef.surface.isValid) continue

            val now = System.currentTimeMillis()
            val deltaSec = ((now - lastMs).coerceAtMost(33L)) / 1000f
            lastMs = now

            update(deltaSec)
            drawFrame()
        }
    }

    private fun update(deltaSec: Float) {
        if (gameOver) return

        // Player movement from touch controls.
        var velocityX = 0f
        if (leftPressed) velocityX -= playerSpeed
        if (rightPressed) velocityX += playerSpeed

        runner.x += velocityX * deltaSec
        runner.x = runner.x.coerceIn(runner.radius, virtualWidth - runner.radius)

        if (leftPressed || rightPressed) {
            toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP2, 20)
        }

        // Chaser AI: move toward runner on X, slight Y correction for smoother pursuit.
        val xDelta = runner.x - chaser.x
        val yDelta = runner.y - chaser.y
        val xStep = xDelta.coerceIn(-1f, 1f) * chaserSpeed * deltaSec
        val yStep = yDelta.coerceIn(-1f, 1f) * (chaserSpeed * 0.45f) * deltaSec
        chaser.x += xStep
        chaser.y += yStep

        // Make game harder over time.
        survivedMs = System.currentTimeMillis() - startedAtMs
        val difficultyBoost = (survivedMs / 1000f) * 2.2f
        chaserSpeed = 350f + min(280f, difficultyBoost)

        // Circle collision check.
        val dx = runner.x - chaser.x
        val dy = runner.y - chaser.y
        val touching = (dx * dx + dy * dy) <= (runner.radius + chaser.radius) * (runner.radius + chaser.radius)
        if (touching) {
            gameOver = true
            bestMs = max(bestMs, survivedMs)
            toneGenerator.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 250)
        }
    }

    private fun drawFrame() {
        val canvas = holderRef.lockCanvas() ?: return
        val scale = min(canvas.width / virtualWidth, canvas.height / virtualHeight)
        val dx = (canvas.width - virtualWidth * scale) / 2f
        val dy = (canvas.height - virtualHeight * scale) / 2f

        canvas.save()
        canvas.translate(dx, dy)
        canvas.scale(scale, scale)

        drawBackground(canvas)
        drawCharacter(canvas, runner, isRunner = true)
        drawCharacter(canvas, chaser, isRunner = false)
        drawControls(canvas)
        drawHud(canvas)

        if (gameOver) drawGameOver(canvas)

        canvas.restore()
        holderRef.unlockCanvasAndPost(canvas)
    }

    private fun drawBackground(canvas: Canvas) {
        canvas.drawRect(0f, 0f, virtualWidth, virtualHeight * 0.45f, skyPaint)
        canvas.drawRect(0f, virtualHeight * 0.45f, virtualWidth, virtualHeight * 0.65f, seaPaint)
        canvas.drawRect(0f, virtualHeight * 0.65f, virtualWidth, virtualHeight, beachSandPaint)

        // Minimal wave decoration.
        val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#99FFFFFF")
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        for (i in 0..10) {
            val startX = i * 160f
            canvas.drawArc(RectF(startX, virtualHeight * 0.60f, startX + 130f, virtualHeight * 0.69f),
                200f, 130f, false, wavePaint)
        }
    }

    private fun drawCharacter(canvas: Canvas, character: CharacterState, isRunner: Boolean) {
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = character.color }
        canvas.drawCircle(character.x, character.y, character.radius, bodyPaint)

        val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val pupilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }

        canvas.drawCircle(character.x - 16f, character.y - 12f, 10f, eyePaint)
        canvas.drawCircle(character.x + 16f, character.y - 12f, 10f, eyePaint)

        val lookDir = if (isRunner) {
            when {
                leftPressed -> -1f
                rightPressed -> 1f
                else -> 0f
            }
        } else {
            (runner.x - chaser.x).coerceIn(-1f, 1f)
        }

        canvas.drawCircle(character.x - 16f + lookDir * 4f, character.y - 12f, 4f, pupilPaint)
        canvas.drawCircle(character.x + 16f + lookDir * 4f, character.y - 12f, 4f, pupilPaint)

        val mouthPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isRunner) Color.BLACK else Color.RED
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawArc(
            RectF(character.x - 20f, character.y + 2f, character.x + 20f, character.y + 25f),
            15f,
            150f,
            false,
            mouthPaint
        )
    }

    private fun drawControls(canvas: Canvas) {
        canvas.drawRoundRect(leftButton, 20f, 20f, buttonPaint)
        canvas.drawRoundRect(rightButton, 20f, 20f, buttonPaint)

        uiPaint.textSize = 48f
        canvas.drawText("◀", leftButton.centerX() - 18f, leftButton.centerY() + 16f, uiPaint)
        canvas.drawText("▶", rightButton.centerX() - 18f, rightButton.centerY() + 16f, uiPaint)
    }

    private fun drawHud(canvas: Canvas) {
        uiPaint.textSize = 40f
        val timeSec = if (gameOver) survivedMs / 1000f else (System.currentTimeMillis() - startedAtMs) / 1000f
        canvas.drawText("Survival: ${"%.1f".format(timeSec)}s", 40f, 60f, uiPaint)
        canvas.drawText("Best: ${"%.1f".format(bestMs / 1000f)}s", 40f, 108f, uiPaint)
        canvas.drawText("Score: ${(timeSec * 10f).toInt()}", 40f, 156f, uiPaint)
    }

    private fun drawGameOver(canvas: Canvas) {
        val overlayPaint = Paint().apply { color = Color.parseColor("#99000000") }
        canvas.drawRect(0f, 0f, virtualWidth, virtualHeight, overlayPaint)

        uiPaint.textSize = 64f
        canvas.drawText("Caught!", virtualWidth / 2f - 115f, virtualHeight / 2f - 20f, uiPaint)

        uiPaint.textSize = 36f
        canvas.drawText(
            "Tap restart to run again",
            virtualWidth / 2f - 165f,
            virtualHeight / 2f + 15f,
            uiPaint
        )

        canvas.drawRoundRect(restartButton, 20f, 20f, restartPaint)
        uiPaint.textSize = 42f
        canvas.drawText("Restart", restartButton.centerX() - 70f, restartButton.centerY() + 15f, uiPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val mapped = mapToVirtual(event.x, event.y)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE, MotionEvent.ACTION_POINTER_DOWN -> {
                updateButtonStates(event)
                if (gameOver && restartButton.contains(mapped.first, mapped.second)) {
                    restartGame()
                }
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                updateButtonStates(event)
                if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
                    leftPressed = false
                    rightPressed = false
                }
            }
        }
        return true
    }

    private fun updateButtonStates(event: MotionEvent) {
        var left = false
        var right = false

        for (i in 0 until event.pointerCount) {
            val (vx, vy) = mapToVirtual(event.getX(i), event.getY(i))
            if (leftButton.contains(vx, vy)) left = true
            if (rightButton.contains(vx, vy)) right = true
        }

        leftPressed = left
        rightPressed = right
    }

    private fun mapToVirtual(screenX: Float, screenY: Float): Pair<Float, Float> {
        val scale = min(width / virtualWidth, height / virtualHeight)
        val dx = (width - virtualWidth * scale) / 2f
        val dy = (height - virtualHeight * scale) / 2f
        return Pair((screenX - dx) / scale, (screenY - dy) / scale)
    }

    private fun restartGame() {
        runner.x = 250f
        runner.y = 680f
        chaser.x = 1160f
        chaser.y = 680f
        gameOver = false
        startedAtMs = System.currentTimeMillis()
        survivedMs = 0L
        chaserSpeed = 350f
        leftPressed = false
        rightPressed = false
    }

    fun resume() {
        if (running) return
        running = true
        gameThread = Thread(this)
        gameThread?.start()
    }

    fun pause() {
        running = false
        try {
            gameThread?.join()
        } catch (_: InterruptedException) {
        }
    }

    data class CharacterState(
        var x: Float,
        var y: Float,
        val radius: Float,
        val color: Int
    )
}
