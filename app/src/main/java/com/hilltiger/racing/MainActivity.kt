
package com.hilltiger.racing

import android.app.Activity
import android.os.Bundle
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.LinearGradient
import android.graphics.Shader
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import kotlin.math.*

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
    private var bestDistance = 0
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
        bestDistance = prefs.getInt("best_distance", 0)

        selectedCar = prefs.getInt("selected_car", 0)
            .coerceIn(0, carNames.lastIndex)

        val saved = prefs.getString("owned_cars", "0") ?: "0"

        ownedCars.clear()

        saved.split(",").forEach {
            it.toIntOrNull()?.let { index ->
                if (index in carNames.indices) ownedCars.add(index)
            }
        }

        ownedCars.add(0)

        if (selectedCar !in ownedCars) selectedCar = 0
    }

    private fun saveProgress() {
        getSharedPreferences("hill_tiger_save", Context.MODE_PRIVATE)
            .edit()
            .putInt("coins", coins)
            .putInt("selected_car", selectedCar)
            .putInt("best_distance", bestDistance)
            .putString("owned_cars", ownedCars.sorted().joinToString(","))
            .apply()
    }

    private fun showGarage() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(20, 12, 20, 12)
            setBackgroundColor(Color.rgb(18, 30, 48))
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
            setTextColor(Color.rgb(255, 215, 75))
            gravity = Gravity.CENTER
        }

        root.addView(statusText, matchWrap())

        carPreview = CarPreviewView(this)

        val previewParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            0,
            1f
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

        root.addView(
            controls,
            LinearLayout.LayoutParams(-1, -2)
        )

        setContentView(root)
        refreshGarage()
    }

    private fun weightedButton(): LinearLayout.LayoutParams {
        val params = LinearLayout.LayoutParams(0, -2, 1f)
        params.setMargins(3, 3, 3, 3)
        return params
    }

    private fun matchWrap() = LinearLayout.LayoutParams(-1, -2)

    private fun changeCar(direction: Int) {
        selectedCar =
            (selectedCar + direction + carNames.size) % carNames.size
        refreshGarage()
    }

    private fun buyOrSelectCar() {
        if (selectedCar in ownedCars) {
            saveProgress()
            Toast.makeText(
                this,
                "Выбрана ${carNames[selectedCar]}",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            val price = carPrices[selectedCar]

            if (coins < price) {
                Toast.makeText(
                    this,
                    "Не хватает монет: нужно $price",
                    Toast.LENGTH_SHORT
                ).show()
                return
            }

            coins -= price
            ownedCars.add(selectedCar)

            saveProgress()
            refreshGarage()

            Toast.makeText(
                this,
                "Машина куплена!",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun refreshGarage() {
        statusText.text =
            "🪙 $coins монет     🏆 Рекорд: $bestDistance м"

        carNameText.text = carNames[selectedCar]

        carInfoText.text = carDescriptions[selectedCar] +
            if (selectedCar in ownedCars) " • В гараже"
            else " • Цена: ${carPrices[selectedCar]} монет"

        carPreview.carColor = carColors[selectedCar]
        carPreview.invalidate()

        buyButton.text =
            if (selectedCar in ownedCars) "ВЫБРАТЬ"
            else "КУПИТЬ"
    }

    private fun showGame() {
        setContentView(
            GameView(this, carColors[selectedCar]) { earned, distance ->
                coins += earned
                bestDistance = max(bestDistance, distance)
                saveProgress()

                runOnUiThread {
                    Toast.makeText(
                        this,
                        "Заезд окончен! +$earned монет",
                        Toast.LENGTH_LONG
                    ).show()

                    showGarage()
                }
            }
        )
    }

    @Deprecated("Deprecated in Android")
    override fun onBackPressed() {
        showGarage()
    }
}

private fun gradient(
    canvas: Canvas,
    paint: Paint,
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    topColor: Int,
    bottomColor: Int
) {
    paint.shader = LinearGradient(
        0f, top, 0f, bottom,
        topColor, bottomColor,
        Shader.TileMode.CLAMP
    )
    canvas.drawRect(left, top, right, bottom, paint)
    paint.shader = null
}

private class CarPreviewView(context: Context) : View(context) {

    var carColor: Int = Color.rgb(244, 145, 35)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()

        gradient(
            canvas, paint, 0f, 0f, w, h,
            Color.rgb(65, 155, 220),
            Color.rgb(205, 235, 245)
        )

        paint.color = Color.WHITE
        canvas.drawCircle(w * .78f, h * .18f, h * .09f, paint)

        paint.color = Color.rgb(105, 145, 175)

        val mountains = Path().apply {
            moveTo(0f, h * .72f)
            lineTo(w * .18f, h * .28f)
            lineTo(w * .34f, h * .72f)
            lineTo(w * .58f, h * .34f)
            lineTo(w * .85f, h * .72f)
            lineTo(w, h * .48f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }

        canvas.drawPath(mountains, paint)

        paint.color = Color.rgb(85, 155, 75)
        canvas.drawOval(-w * .15f, h * .64f, w * .55f, h * 1.15f, paint)
        canvas.drawOval(w * .35f, h * .62f, w * 1.15f, h * 1.15f, paint)

        canvas.save()
        canvas.translate(w * .5f - 85f, h * .52f)
        canvas.scale(1.45f, 1.45f)

        paint.color = carColor
        canvas.drawRoundRect(0f, 30f, 125f, 75f, 12f, 12f, paint)

        paint.color = Color.rgb(35, 55, 75)
        canvas.drawRoundRect(32f, 4f, 91f, 43f, 12f, 12f, paint)

        paint.color = Color.rgb(135, 205, 235)
        canvas.drawRoundRect(39f, 10f, 84f, 36f, 7f, 7f, paint)

        paint.color = Color.BLACK
        canvas.drawCircle(25f, 74f, 18f, paint)
        canvas.drawCircle(98f, 74f, 18f, paint)

        paint.color = Color.LTGRAY
        canvas.drawCircle(25f, 74f, 8f, paint)
        canvas.drawCircle(98f, 74f, 8f, paint)

        canvas.restore()
    }
}

private class GameView(
    context: Context,
    private val carColor: Int,
    private val onFinish: (Int, Int) -> Unit
) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private var carWorldX = 150f
    private var cameraX = 0f

    private var velocity = 0f
    private var distance = 0

    private var carY = 0f
    private var verticalVelocity = 0f
    private var carAngle = 0f
    private var angularVelocity = 0f
    private var physicsStarted = false

    private var gasPressed = false
    private var brakePressed = false

    private var fuel = 100f
    private var earnedCoins = 0
    private var finished = false

    private var wheelRotation = 0f
    private var shake = 0f
    private var frame = 0

    private val collectedCoins = mutableSetOf<Int>()

    private fun groundAt(worldX: Float, h: Float): Float {
        return h * .70f +
            sin(worldX / 100f) * 22f +
            sin(worldX / 47f) * 9f +
            sin(worldX / 230f) * 18f
    }

    private fun finishGame() {
        if (finished) return
        finished = true
        gasPressed = false
        brakePressed = false

        onFinish(earnedCoins + 25, distance)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()

        frame++

        if (!physicsStarted) {
            carY = (
                groundAt(carWorldX + 25f, h) +
                    groundAt(carWorldX + 99f, h)
                ) / 2f - 88f

            physicsStarted = true
        }

        if (finished) return

        // Двигатель
        if (gasPressed && fuel > 0f) {
            velocity = min(velocity + .22f, 12f)
            fuel = max(0f, fuel - .055f)
        }

        if (brakePressed) {
            velocity = max(velocity - .35f, -3f)
        }

        if (!gasPressed && !brakePressed) {
            velocity *= .985f
        }

        if (fuel <= 0f) {
            finishGame()
            return
        }

        carWorldX = max(80f, carWorldX + velocity)
        wheelRotation += velocity * .08f

        val rearGround = groundAt(carWorldX + 25f, h)
        val frontGround = groundAt(carWorldX + 99f, h)
        val targetCarY = (rearGround + frontGround) / 2f - 88f

        // Гравитация и подвеска
        verticalVelocity += .75f
        carY += verticalVelocity

        if (carY >= targetCarY) {
            val impact = verticalVelocity
            carY = targetCarY

            if (impact > 3f) {
                verticalVelocity = -min(impact * .30f, 8f)
                shake = min(impact * 1.5f, 12f)
            } else {
                verticalVelocity = 0f
            }
        }

        val slopeAngle = atan2(
            frontGround - rearGround,
            74f
        )

        val airborne = carY < targetCarY - 2f

        if (airborne) {
            if (gasPressed) angularVelocity -= .0018f
            if (brakePressed) angularVelocity += .0025f

            angularVelocity *= .99f
            carAngle += angularVelocity
        } else {
            angularVelocity *= .85f
            carAngle += (slopeAngle - carAngle) * .16f
        }

        carAngle = carAngle.coerceIn(-.65f, .65f)

        shake *= .82f

        val cameraTarget = max(0f, carWorldX - w * .38f)
        cameraX += (cameraTarget - cameraX) * .12f

        distance = ((carWorldX - 150f) / 10f)
            .toInt().coerceAtLeast(0)

        // Сбор монет
        val coinIndex = ((carWorldX - 500f) / 280f).toInt()

        for (i in max(0, coinIndex - 1)..coinIndex + 1) {
            val coinX = 500f + i * 280f

            if (
                abs(carWorldX - coinX) < 48f &&
                collectedCoins.add(i)
            ) {
                earnedCoins += 10
            }
        }

        // Небо
        gradient(
            canvas, paint, 0f, 0f, w, h,
            Color.rgb(65, 160, 230),
            Color.rgb(195, 230, 245)
        )

        // Солнце
        paint.color = Color.rgb(255, 238, 140)
        canvas.drawCircle(w * .82f, h * .17f, 38f, paint)

        // Облака
        canvas.save()
        canvas.translate(-cameraX * .06f, 0f)

        for (i in -1..3) {
            val offset = i * w
            drawCloud(canvas, offset + w * .17f, h * .18f)
            drawCloud(canvas, offset + w * .65f, h * .25f)
        }

        canvas.restore()

        // Горы
        canvas.save()
        canvas.translate(-cameraX * .18f, 0f)

        for (i in -1..3) {
            val offset = i * w

            paint.color = Color.rgb(115, 155, 185)

            val mountains = Path().apply {
                moveTo(offset, h * .65f)
                lineTo(offset + w * .16f, h * .30f)
                lineTo(offset + w * .34f, h * .64f)
                lineTo(offset + w * .57f, h * .34f)
                lineTo(offset + w * .83f, h * .66f)
                lineTo(offset + w, h * .42f)
                lineTo(offset + w, h)
                lineTo(offset, h)
                close()
            }

            canvas.drawPath(mountains, paint)
        }

        canvas.restore()

        // Земля
        val groundPath = Path().apply {
            moveTo(0f, groundAt(cameraX, h))

            var x = 0f
            while (x <= w + 10f) {
                lineTo(x, groundAt(cameraX + x, h))
                x += 10f
            }

            lineTo(w, h)
            lineTo(0f, h)
            close()
        }

        paint.color = Color.rgb(115, 180, 75)
        canvas.drawPath(groundPath, paint)

        // Почва
        val dirt = Path().apply {
            moveTo(0f, groundAt(cameraX, h) + 22f)

            var x = 0f
            while (x <= w + 10f) {
                lineTo(x, groundAt(cameraX + x, h) + 22f)
                x += 10f
            }

            lineTo(w, h)
            lineTo(0f, h)
            close()
        }

        paint.color = Color.rgb(125, 80, 48)
        canvas.drawPath(dirt, paint)

        // Трава
        paint.color = Color.rgb(55, 135, 55)

        for (i in 0..28) {
            val x = i * (w / 28f)
            val y = groundAt(cameraX + x, h)

            canvas.drawLine(x, y, x - 4f, y - 10f, paint)
            canvas.drawLine(x + 3f, y, x + 7f, y - 8f, paint)
        }

        // Монеты на трассе
        for (i in 0..(distance / 28 + 3)) {
            val coinX = 500f + i * 280f
            val screenX = coinX - cameraX

            if (
                screenX in -30f..(w + 30f) &&
                i !in collectedCoins
            ) {
                val coinY = groundAt(coinX, h) - 65f

                paint.color = Color.rgb(255, 190, 25)
                canvas.drawCircle(screenX, coinY, 13f, paint)

                paint.color = Color.rgb(255, 240, 120)
                canvas.drawCircle(screenX, coinY, 8f, paint)

                paint.color = Color.rgb(190, 115, 10)
                paint.textSize = 13f
                canvas.drawText("$", screenX - 4f, coinY + 5f, paint)
            }
        }

        val screenCarX = carWorldX - cameraX

        // Пыль при езде и приземлении
        if (velocity > 1f || shake > 2f) {
            paint.color = Color.argb(110, 220, 205, 175)

            val dustY = groundAt(carWorldX + 20f, h)

            canvas.drawCircle(
                screenCarX - 8f,
                dustY - 5f,
                7f + (frame % 4),
                paint
            )

            canvas.drawCircle(
                screenCarX - 20f,
                dustY - 13f,
                5f,
                paint
            )
        }

        // Машина с вращением кузова и колёс
        canvas.save()

        val shakeX = sin(frame.toFloat()) * shake
        canvas.translate(shakeX, 0f)

        canvas.rotate(
            Math.toDegrees(carAngle.toDouble()).toFloat(),
            screenCarX + 66f,
            carY + 40f
        )

        drawCar(canvas, screenCarX, carY)

        canvas.restore()

        // Панель дистанции
        paint.color = Color.argb(190, 20, 35, 50)
        canvas.drawRoundRect(12f, 12f, 250f, 115f, 16f, 16f, paint)

        paint.color = Color.WHITE
        paint.textSize = 20f
        paint.isFakeBoldText = true
        canvas.drawText("🏁 $distance м", 27f, 40f, paint)

        paint.textSize = 15f
        paint.isFakeBoldText = false
        canvas.drawText("🪙 +$earnedCoins", 27f, 66f, paint)
        canvas.drawText("🏆 Рекорд: $distance м", 27f, 91f, paint)

        // Индикатор топлива
        paint.color = Color.DKGRAY
        canvas.drawRoundRect(270f, 20f, 430f, 42f, 8f, 8f, paint)

        paint.color = if (fuel > 30f) {
            Color.rgb(70, 205, 90)
        } else {
            Color.rgb(235, 65, 45)
        }

        canvas.drawRoundRect(
            273f, 23f,
            273f + 154f * fuel / 100f, 39f,
            6f, 6f, paint
        )

        paint.color = Color.WHITE
        paint.textSize = 13f
        canvas.drawText("⛽ БЕНЗИН ${fuel.toInt()}%", 270f, 60f, paint)

        // Кнопка гаража
        paint.color = Color.argb(190, 20, 35, 50)
        canvas.drawRoundRect(12f, 125f, 130f, 168f, 12f, 12f, paint)

        paint.color = Color.WHITE
        paint.textSize = 16f
        canvas.drawText("← ГАРАЖ", 27f, 153f, paint)

        // Педали
        drawPedal(canvas, w * .72f, h * .87f, "ГАЗ", gasPressed)
        drawPedal(canvas, w * .90f, h * .87f, "ТОРМОЗ", brakePressed)

        postInvalidateDelayed(30)
    }

    private fun drawCloud(canvas: Canvas, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)

        paint.color = Color.WHITE
        canvas.drawCircle(0f, 0f, 19f, paint)
        canvas.drawCircle(22f, -8f, 24f, paint)
        canvas.drawCircle(47f, 0f, 18f, paint)
        canvas.drawRoundRect(-8f, 0f, 60f, 17f, 9f, 9f, paint)

        canvas.restore()
    }

    private fun drawCar(canvas: Canvas, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)

        // Корпус
        paint.color = carColor
        canvas.drawRoundRect(0f, 25f, 125f, 69f, 12f, 12f, paint)

        paint.color = Color.rgb(45, 45, 50)
        canvas.drawRoundRect(8f, 56f, 118f, 70f, 5f, 5f, paint)

        // Кабина
        paint.color = Color.rgb(35, 55, 75)
        canvas.drawRoundRect(29f, 0f, 94f, 40f, 12f, 12f, paint)

        paint.color = Color.rgb(125, 205, 235)
        canvas.drawRoundRect(36f, 6f, 87f, 33f, 7f, 7f, paint)

        paint.color = Color.rgb(35, 55, 75)
        canvas.drawRect(59f, 5f, 64f, 34f, paint)

        // Колёса с вращением
        drawWheel(canvas, 25f, 69f)
        drawWheel(canvas, 99f, 69f)

        paint.color = Color.rgb(255, 245, 150)
        canvas.drawCircle(119f, 43f, 6f, paint)

        paint.color = Color.DKGRAY
        canvas.drawRoundRect(112f, 55f, 133f, 62f, 3f, 3f, paint)

        canvas.restore()
    }

    private fun drawWheel(canvas: Canvas, x: Float, y: Float) {
        canvas.save()
        canvas.rotate(
            Math.toDegrees(wheelRotation.toDouble()).toFloat(),
            x, y
        )

        paint.color = Color.rgb(25, 27, 30)
        canvas.drawCircle(x, y, 19f, paint)

        paint.color = Color.rgb(175, 185, 190)
        canvas.drawCircle(x, y, 9f, paint)

        paint.color = Color.rgb(90, 100, 110)
        canvas.drawCircle(x, y, 4f, paint)

        paint.color = Color.LTGRAY
        for (i in 0..3) {
            canvas.save()
            canvas.rotate(i * 90f, x, y)
            canvas.drawLine(x, y - 9f, x, y - 17f, paint)
            canvas.restore()
        }

        canvas.restore()
    }

    private fun drawPedal(
        canvas: Canvas,
        x: Float,
        y: Float,
        label: String,
        pressed: Boolean
    ) {
        paint.color = Color.argb(100, 10, 20, 30)

        canvas.drawRoundRect(
            x - 60f, y - 37f,
            x + 60f, y + 39f,
            17f, 17f, paint
        )

        paint.color = if (pressed) {
            Color.rgb(255, 170, 35)
        } else {
            Color.rgb(40, 65, 85)
        }

        canvas.drawRoundRect(
            x - 56f, y - 34f,
            x + 56f, y + 34f,
            14f, 14f, paint
        )

        paint.color = Color.WHITE
        paint.textSize = 16f
        paint.isFakeBoldText = true
        paint.textAlign = Paint.Align.CENTER

        canvas.drawText(label, x, y + 6f, paint)

        paint.textAlign = Paint.Align.LEFT
        paint.isFakeBoldText = false
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val w = width.toFloat()
        val h = height.toFloat()

        val x = event.x
        val y = event.y

        if (event.action == MotionEvent.ACTION_DOWN &&
            x < 150f && y < 175f
        ) {
            finishGame()
            return true
        }

        gasPressed =
            x > w * .62f &&
            x < w * .81f &&
            y > h * .72f

        brakePressed =
            x >= w * .81f &&
            y > h * .72f

        if (
            event.action == MotionEvent.ACTION_UP ||
            event.action == MotionEvent.ACTION_CANCEL
        ) {
            gasPressed = false
            brakePressed = false
        }

        return true
    }
}
