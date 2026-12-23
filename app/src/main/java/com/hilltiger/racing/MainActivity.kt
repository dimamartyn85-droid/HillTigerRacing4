package com.hilltiger.racing

import android.app.Activity
import android.os.Bundle
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.content.Context
import kotlin.math.max
import kotlin.math.min

class MainActivity : Activity() {
    private val carNames = listOf("Tiger Buggy", "Monster", "Thunder", "Tiger X")
    private val carPrices = listOf(0, 500, 1000, 2000)
    private val carDescriptions = listOf(
        "Стартовая машина",
        "Мощный двигатель",
        "Быстрая и лёгкая",
        "Самая мощная машина"
    )
    private val carColors = listOf(
        Color.rgb(244, 145, 35),
        Color.rgb(220, 55, 45),
        Color.rgb(45, 130, 220),
        Color.rgb(35, 35, 42)
    )

    private var coins = 250
    private var selectedCar = 0
    private val ownedCars = mutableSetOf(0)
    private lateinit var statusText: TextView
    private lateinit var carNameText: TextView
    private lateinit var carInfoText: TextView
    private lateinit var carPreview: CarPreviewView
    private lateinit var buyButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadProgress()
        showGarage()
    }

    private fun loadProgress() {
        val prefs = getSharedPreferences("hill_tiger_save", Context.MODE_PRIVATE)
        coins = prefs.getInt("coins", 250)
        selectedCar = prefs.getInt("selected_car", 0).coerceIn(0, carNames.lastIndex)
        val saved = prefs.getString("owned_cars", "0") ?: "0"
        ownedCars.clear()
        saved.split(",").forEach { value ->
            value.toIntOrNull()?.let {
                if (it in carNames.indices) ownedCars.add(it)
            }
        }
        ownedCars.add(0)
        if (selectedCar !in ownedCars) selectedCar = 0
    }

    private fun saveProgress() {
        getSharedPreferences("hill_tiger_save", Context.MODE_PRIVATE).edit()
            .putInt("coins", coins)
            .putInt("selected_car", selectedCar)
            .putString("owned_cars", ownedCars.sorted().joinToString(","))
            .apply()
    }

    private fun showGarage() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(20, 12, 20, 12)
            setBackgroundColor(Color.rgb(25, 35, 45))
        }

        val title = TextView(this).apply {
            text = "🐯 HILL TIGER RACING"
            textSize = 26f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        root.addView(title, matchWrap())

        statusText = TextView(this).apply {
            textSize = 17f
            setTextColor(Color.rgb(255, 220, 90))
            gravity = Gravity.CENTER
        }
        root.addView(statusText, matchWrap())

        carPreview = CarPreviewView(this)
        val previewParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        )
        previewParams.setMargins(0, 8, 0, 8)
        root.addView(carPreview, previewParams)

        carNameText = TextView(this).apply {
            textSize = 22f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        root.addView(carNameText, matchWrap())

        carInfoText = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }
        root.addView(carInfoText, matchWrap())

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        val prev = Button(this).apply {
            text = "◀"
            setOnClickListener { changeCar(-1) }
        }

        val next = Button(this).apply {
            text = "▶"
            setOnClickListener { changeCar(1) }
        }

        buyButton = Button(this).apply {
            setOnClickListener { buyOrSelectCar() }
        }

        val play = Button(this).apply {
            text = "ИГРАТЬ"
            setOnClickListener { showGame() }
        }

        controls.addView(prev, weightedButton())
        controls.addView(buyButton, weightedButton())
        controls.addView(next, weightedButton())
        controls.addView(play, weightedButton())

        root.addView(controls, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        setContentView(root)
        refreshGarage()
    }

    private fun weightedButton(): LinearLayout.LayoutParams {
        val params = LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
        )
        params.setMargins(3, 3, 3, 3)
        return params
    }

    private fun matchWrap() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    )

    private fun changeCar(direction: Int) {
        selectedCar = (selectedCar + direction + carNames.size) % carNames.size
        refreshGarage()
    }

    private fun buyOrSelectCar() {
        if (selectedCar in ownedCars) {
            saveProgress()
            Toast.makeText(this, "Выбрана ${carNames[selectedCar]}", Toast.LENGTH_SHORT).show()
        } else {
            val price = carPrices[selectedCar]
            if (coins < price) {
                Toast.makeText(this, "Не хватает монет: нужно $price", Toast.LENGTH_SHORT).show()
                return
            }
            coins -= price
            ownedCars.add(selectedCar)
            saveProgress()
            refreshGarage()
            Toast.makeText(this, "Машина куплена!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun refreshGarage() {
        statusText.text = "Монеты: $coins     Машин: ${ownedCars.size}/${carNames.size}"
        carNameText.text = carNames[selectedCar]
        carInfoText.text = carDescriptions[selectedCar] +
            if (selectedCar in ownedCars) " • В гараже"
            else " • Цена: ${carPrices[selectedCar]} монет"

        carPreview.carColor = carColors[selectedCar]
        carPreview.invalidate()
        buyButton.text = if (selectedCar in ownedCars) "ВЫБРАТЬ" else "КУПИТЬ"
    }

    private fun showGame() {
        setContentView(GameView(this, carColors[selectedCar]) {
            coins += 25
            saveProgress()
            runOnUiThread {
                Toast.makeText(this, "+25 монет за заезд!", Toast.LENGTH_SHORT).show()
                showGarage()
            }
        })
    }

    @Deprecated("Deprecated in Android")
    override fun onBackPressed() {
        showGarage()
    }
}

private class CarPreviewView(context: Context) : View(context) {
    var carColor: Int = Color.rgb(244, 145, 35)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()

        canvas.drawColor(Color.rgb(105, 175, 215))

        paint.color = Color.rgb(85, 145, 75)
        canvas.drawCircle(w * 0.18f, h * 0.9f, h * 0.45f, paint)
        canvas.drawCircle(w * 0.78f, h * 0.95f, h * 0.55f, paint)

        paint.color = carColor
        canvas.drawRoundRect(
            w * 0.28f, h * 0.43f, w * 0.73f, h * 0.72f,
            24f, 24f, paint
        )

        paint.color = Color.rgb(35, 45, 55)
        canvas.drawRoundRect(
            w * 0.42f, h * 0.27f, w * 0.65f, h * 0.49f,
            16f, 16f, paint
        )

        paint.color = Color.BLACK
        canvas.drawCircle(w * 0.38f, h * 0.74f, h * 0.12f, paint)
        canvas.drawCircle(w * 0.65f, h * 0.74f, h * 0.12f, paint)

        paint.color = Color.LTGRAY
        canvas.drawCircle(w * 0.38f, h * 0.74f, h * 0.055f, paint)
        canvas.drawCircle(w * 0.65f, h * 0.74f, h * 0.055f, paint)
    }
}

private class GameView(
    context: Context,
    private val carColor: Int,
    private val onFinish: () -> Unit
) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var carX = 150f
    private var velocity = 0f
    private var distance = 0
    private var gasPressed = false
    private var brakePressed = false

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()

        canvas.drawColor(Color.rgb(130, 195, 235))

        paint.color = Color.rgb(245, 245, 255)
        canvas.drawCircle(w * 0.82f, h * 0.17f, 34f, paint)

        paint.color = Color.rgb(95, 155, 80)
        val ground = h * 0.72f

        val path = android.graphics.Path().apply {
            moveTo(0f, ground + 30f)
            lineTo(w * 0.25f, ground - 20f)
            lineTo(w * 0.48f, ground + 15f)
            lineTo(w * 0.72f, ground - 55f)
            lineTo(w, ground - 10f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }

        canvas.drawPath(path, paint)

        if (gasPressed) velocity = min(velocity + 0.22f, 12f)
        if (brakePressed) velocity = max(velocity - 0.35f, -3f)
        if (!gasPressed && !brakePressed) velocity *= 0.985f

        carX += velocity

        if (carX > w + 60f) {
            distance += 100
            carX = 100f
        }

        carX = max(80f, carX)
        drawCar(canvas, carX, ground - 55f)

        paint.color = Color.BLACK
        paint.textSize = 22f
        canvas.drawText("Дистанция: $distance м", 20f, 35f, paint)
        canvas.drawText("← ГАРАЖ", 20f, 68f, paint)

        drawPedal(canvas, w * 0.72f, h * 0.87f, "ГАЗ", gasPressed)
        drawPedal(canvas, w * 0.9f, h * 0.87f, "ТОРМОЗ", brakePressed)

        postInvalidateDelayed(30)
    }

    private fun drawCar(canvas: Canvas, x: Float, y: Float) {
        paint.color = carColor
        canvas.drawRoundRect(
            x, y, x + 110f, y + 48f,
            12f, 12f, paint
        )

        paint.color = Color.rgb(40, 50, 60)
        canvas.drawRoundRect(
            x + 28f, y - 25f, x + 82f, y + 8f,
            10f, 10f, paint
        )

        paint.color = Color.BLACK
        canvas.drawCircle(x + 25f, y + 48f, 17f, paint)
        canvas.drawCircle(x + 85f, y + 48f, 17f, paint)

        paint.color = Color.LTGRAY
        canvas.drawCircle(x + 25f, y + 48f, 7f, paint)
        canvas.drawCircle(x + 85f, y + 48f, 7f, paint)
    }

    private fun drawPedal(
        canvas: Canvas,
        x: Float,
        y: Float,
        label: String,
        pressed: Boolean
    ) {
        paint.color = if (pressed)
            Color.rgb(255, 190, 60)
        else
            Color.rgb(55, 65, 75)

        canvas.drawRoundRect(
            x - 58f, y - 35f, x + 58f, y + 35f,
            14f, 14f, paint
        )

        paint.color = Color.WHITE
        paint.textSize = 16f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(label, x, y + 6f, paint)
        paint.textAlign = Paint.Align.LEFT
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val w = width.toFloat()
        val h = height.toFloat()
        val x = event.x
        val y = event.y

        if (event.action == MotionEvent.ACTION_DOWN && x < 150f && y < 100f) {
            onFinish()
            return true
        }

        gasPressed = x > w * 0.62f && x < w * 0.81f && y > h * 0.72f
        brakePressed = x >= w * 0.81f && y > h * 0.72f

        if (event.action == MotionEvent.ACTION_UP ||
            event.action == MotionEvent.ACTION_CANCEL
        ) {
            gasPressed = false
            brakePressed = false
        }

        return true
    }
}
