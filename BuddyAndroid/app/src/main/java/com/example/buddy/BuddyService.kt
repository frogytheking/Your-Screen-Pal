package com.example.buddy

import android.animation.ValueAnimator
import android.app.*
import android.content.*
import android.graphics.*
import android.os.*
import android.view.*

class BuddyService : Service() {
    companion object { var running = false }

    private lateinit var wm: WindowManager
    private lateinit var robot: RobotView
    private lateinit var params: WindowManager.LayoutParams
    private val handler = Handler(Looper.getMainLooper())
    private var walk: ValueAnimator? = null
    private var sizeIndex = 1
    private val sizes = intArrayOf(70, 100, 150)

    private val wander = object : Runnable {
        override fun run() {
            val screen = resources.displayMetrics
            val fromX = params.x
            val fromY = params.y
            val toX = (0..maxOf(0, screen.widthPixels - params.width)).random()
            val toY = (screen.heightPixels / 3..maxOf(screen.heightPixels / 3, screen.heightPixels - params.height * 2)).random()
            walk = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 1500
                addUpdateListener {
                    val f = it.animatedValue as Float
                    params.x = (fromX + (toX - fromX) * f).toInt()
                    params.y = (fromY + (toY - fromY) * f).toInt()
                    wm.updateViewLayout(robot, params)
                }
                start()
            }
            handler.postDelayed(this, 6000)
        }
    }

    private val calm = Runnable { robot.surprised = false; robot.invalidate() }

    override fun onBind(intent: Intent?) = null

    override fun onCreate() {
        super.onCreate()
        running = true
        val channel = NotificationChannel("buddy", "Buddy", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        startForeground(1, Notification.Builder(this, "buddy")
            .setContentTitle("Buddy is awake")
            .setSmallIcon(android.R.drawable.star_big_on)
            .build())

        wm = getSystemService(WindowManager::class.java)
        robot = RobotView(this)
        params = WindowManager.LayoutParams(
            0, 0,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 50; y = 600 }
        applySize()
        listenForTouch()
        wm.addView(robot, params)
        handler.postDelayed(wander, 3000)
    }

    private fun applySize() {
        val px = (sizes[sizeIndex] * resources.displayMetrics.density).toInt()
        params.width = px
        params.height = px
    }

    private fun react() {
        robot.surprised = true
        robot.invalidate()
        handler.removeCallbacks(calm)
        handler.postDelayed(calm, 1200)
    }

    private fun listenForTouch() {
        val gestures = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true
            override fun onDoubleTap(e: MotionEvent): Boolean {
                sizeIndex = (sizeIndex + 1) % sizes.size
                applySize()
                wm.updateViewLayout(robot, params)
                return true
            }
        })
        var startX = 0
        var startY = 0
        var downX = 0f
        var downY = 0f
        robot.setOnTouchListener { _, e ->
            gestures.onTouchEvent(e)
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    handler.removeCallbacks(wander)
                    walk?.cancel()
                    startX = params.x; startY = params.y
                    downX = e.rawX; downY = e.rawY
                    react()
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = startX + (e.rawX - downX).toInt()
                    params.y = startY + (e.rawY - downY).toInt()
                    wm.updateViewLayout(robot, params)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> handler.postDelayed(wander, 4000)
            }
            true
        }
    }

    override fun onDestroy() {
        running = false
        handler.removeCallbacksAndMessages(null)
        walk?.cancel()
        wm.removeView(robot)
        super.onDestroy()
    }
}

class RobotView(context: Context) : View(context) {
    var surprised = false
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(c: Canvas) {
        c.scale(width / 100f, height / 100f)
        fun box(color: String, l: Float, t: Float, r: Float, b: Float, radius: Float) {
            paint.style = Paint.Style.FILL
            paint.color = Color.parseColor(color)
            c.drawRoundRect(l, t, r, b, radius, radius, paint)
        }
        box("#9AA0A6", 48f, 8f, 52f, 22f, 2f)
        box("#EA4335", 43f, 1f, 57f, 15f, 7f)
        box("#FBBC04", 8f, 34f, 20f, 58f, 6f)
        box("#34A853", 80f, 34f, 92f, 58f, 6f)
        box("#4285F4", 30f, 70f, 70f, 92f, 10f)
        box("#FFFFFF", 14f, 18f, 86f, 74f, 26f)
        box("#202124", 23f, 28f, 77f, 63f, 16f)
        if (surprised) {
            box("#8AB4F8", 33f, 36f, 43f, 48f, 5f)
            box("#8AB4F8", 57f, 36f, 67f, 48f, 5f)
            box("#8AB4F8", 45f, 51f, 55f, 60f, 5f)
        } else {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 4f
            paint.strokeCap = Paint.Cap.ROUND
            paint.color = Color.parseColor("#8AB4F8")
            c.drawArc(32f, 39f, 44f, 51f, 180f, 180f, false, paint)
            c.drawArc(56f, 39f, 68f, 51f, 180f, 180f, false, paint)
            c.drawArc(43f, 46f, 57f, 57f, 20f, 140f, false, paint)
        }
    }
}
