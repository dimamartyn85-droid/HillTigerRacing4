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
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.graphics.Typeface
import kotlin.math.*

class MainActivity : Activity() {

    private val carNames = listOf("Tiger Buggy", "Monster", "Thunder", "Tiger X")
    private val carPrices = listOf(0, 500, 1000, 2000)
    private val carColors = listOf(
        Color.rgb(244, 145, 35),
        Color.rgb(220, 55, 45),
        Color.rgb(45, 130, 220),
        Color.rgb(35, 35, 42)
    )

    private var coins = 250
    private var selectedCar = 0
    private var selectedWorld = 0
    private var bestDistance = 0

    private val ownedCars = mutableSetOf(0)
    private val engine = IntArray(4)
    private val wheels = IntArray(4)
    private val suspension = IntArray(4)
    private val tank = IntArray(4)

    private lateinit var root: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadProgress()
        showMainMenu()
    }

    private fun loadProgress() {
        val p = getSharedPreferences("hill_tiger_save", Context.MODE_PRIVATE)

        coins = p.getInt("coins", 250)
        bestDistance = p.getInt("best_distance", 0)
        selectedCar = p.getInt("selected_car", 0).coerceIn(0, 3)
        selectedWorld = p.getInt("selected_world", 0).coerceIn(0, 2)

        ownedCars.clear()
        (p.getString("owned_cars", "0") ?: "0")
            .split(",")
            .forEach {
                it.toIntOrNull()?.let { n ->
                    if (n in 0..3) ownedCars.add(n)
                }
            }

        ownedCars.add(0)

        if (selectedCar !in ownedCars) selectedCar = 0

        for (i in 0..3) {
            engine[i] = p.getInt("engine_$i", 0)
            wheels[i] = p.getInt("wheels_$i", 0)
            suspension[i] = p.getInt("suspension_$i", 0)
            tank[i] = p.getInt("tank_$i", 0)
        }
    }

    private fun saveProgress() {
        val e = getSharedPreferences("hill_tiger_save", Context.MODE_PRIVATE).edit()

        e.putInt("coins", coins)
            .putInt("selected_car", selectedCar)
            .putInt("best_distance", bestDistance)
            .putInt("selected_world", selectedWorld)
            .putString("owned_cars", ownedCars.sorted().joinToString(","))

        for (i in 0..3) {
            e.putInt("engine_$i", engine[i])
            e.putInt("wheels_$i", wheels[i])
            e.putInt("suspension_$i", suspension[i])
            e.putInt("tank_$i", tank[i])
        }

        e.apply()
    }

    private fun makeRoot(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(16, 16, 16, 16)
            setBackgroundColor(Color.rgb(15, 27, 43))
        }
    }

    private fun makeText(
        value: String,
        size: Float,
        color: Int = Color.WHITE
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            gravity = Gravity.CENTER
            setTextColor(color)
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
            setPadding(8, 8, 8, 8)
        }
    }

    private fun makeButton(
        value: String,
        action: () -> Unit
    ): Button {
        return Button(this).apply {
            text = value
            textSize = 14f
            isAllCaps = false
            setOnClickListener {
                animate()
                    .scaleX(0.96f)
                    .scaleY(0.96f)
                    .setDuration(70)
                    .withEndAction {
                        animate().scaleX(1f).scaleY(1f).setDuration(100)
                        action()
                    }
            }
        }
    }

    private fun addButton(root: LinearLayout, value: String, action: () -> Unit) {
        root.addView(
            makeButton(value, action),
            LinearLayout.LayoutParams(-1, -2).apply {
                setMargins(4, 5, 4, 5)
            }
        )
    }

    private fun addRow(root: LinearLayout, vararg buttons: Button) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        buttons.forEach {
            row.addView(
                it,
                LinearLayout.LayoutParams(0, -2, 1f).apply {
                    setMargins(3, 3, 3, 3)
                }
            )
        }

        root.addView(row)
    }

    // ГЛАВНОЕ МЕНЮ

    private fun showMainMenu() {
        val screen = makeRoot()

        screen.addView(
            makeText("🐯 HILL TIGER RACING", 30f, Color.rgb(255, 195, 65))
        )

        screen.addView(
            makeText("ЗАВОЮЙ СВОИ ХОЛМЫ!", 16f, Color.LTGRAY)
        )

        val preview = MenuPreviewView(this)
        screen.addView(
            preview,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        screen.addView(
            makeText("🪙 $coins монет     🏆 $bestDistance м", 17f)
        )

        addButton(screen, "🏁  ИГРАТЬ") {
            showWorldSelect()
        }

        addButton(screen, "🔧  ГАРАЖ") {
            showGarage()
        }

        addButton(screen, "ℹ️  ОБ ИГРЕ") {
            Toast.makeText(
                this,
                "Hill Tiger Racing 5.0 — вперёд к новым рекордам!",
                Toast.LENGTH_LONG
            ).show()
        }

        setContentView(screen)
        screen.alpha = 0f
        screen.animate().alpha(1f).setDuration(450).start()
    }

    // ГАРАЖ

    private fun showGarage() {
        val scroll = ScrollView(this)
        val screen = makeRoot()

        screen.addView(makeText("🔧 ГАРАЖ", 29f, Color.rgb(255, 195, 65)))
        screen.addView(makeText("🪙 $coins монет", 18f, Color.YELLOW))

        val preview = GaragePreviewView(this)
        preview.carColor = carColors[selectedCar]

        screen.addView(
            preview,
            LinearLayout.LayoutParams(-1, 210)
        )

        screen.addView(makeText(carNames[selectedCar], 23f))

        val owned = selectedCar in ownedCars

        screen.addView(
            makeText(
                if (owned) {
                    "МАШИНА КУПЛЕНА"
                } else {
                    "Цена: ${carPrices[selectedCar]} монет"
                },
                16f,
                if (owned) Color.GREEN else Color.YELLOW
            )
        )

        screen.addView(
            makeText(
                "Двигатель: ${engine[selectedCar]}/10\n" +
                    "Колёса: ${wheels[selectedCar]}/10\n" +
                    "Подвеска: ${suspension[selectedCar]}/10\n" +
                    "Бак: ${tank[selectedCar]}/10",
                16f,
                Color.LTGRAY
            )
        )

        addRow(
            screen,
            makeButton("◀ Машина") { changeCar(-1) },
            makeButton("Машина ▶") { changeCar(1) }
        )

        if (!owned) {
            addButton(screen, "🪙 КУПИТЬ МАШИНУ") {
                buyCar()
            }
        } else {
            addButton(screen, "✅ ВЫБРАТЬ МАШИНУ") {
                saveProgress()
                Toast.makeText(
                    this,
                    "${carNames[selectedCar]} выбрана!",
                    Toast.LENGTH_SHORT
                ).show()
            }

            addRow(
                screen,
                makeButton("⚙ ДВИГАТЕЛЬ +") { upgrade("engine") },
                makeButton("🛞 КОЛЁСА +") { upgrade("wheels") }
            )

            addRow(
                screen,
                makeButton("ПОДВЕСКА +") { upgrade("suspension") },
                makeButton("⛽ БАК +") { upgrade("tank") }
            )
        }

        addButton(screen, "🏠 ГЛАВНОЕ МЕНЮ") {
            showMainMenu()
        }

        scroll.addView(screen)
        setContentView(scroll)

        screen.alpha = 0f
        screen.animate().alpha(1f).setDuration(300).start()
    }

    private fun changeCar(direction: Int) {
        selectedCar = (selectedCar + direction + 4) % 4
        showGarage()
    }

    private fun buyCar() {
        if (selectedCar in ownedCars) return

        val price = carPrices[selectedCar]

        if (coins < price) {
            Toast.makeText(
                this,
                "Не хватает ${price - coins} монет",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        coins -= price
        ownedCars.add(selectedCar)
        saveProgress()
        showGarage()

        Toast.makeText(this, "Машина куплена! 🏎️", Toast.LENGTH_SHORT).show()
    }

    private fun upgrade(type: String) {
        if (selectedCar !in ownedCars) return

        val level = when (type) {
            "engine" -> engine[selectedCar]
            "wheels" -> wheels[selectedCar]
            "suspension" -> suspension[selectedCar]
            else -> tank[selectedCar]
        }

        if (level >= 10) {
            Toast.makeText(this, "Максимальный уровень!", Toast.LENGTH_SHORT).show()
            return
        }

        val price = 150 + level * 125

        if (coins < price) {
            Toast.makeText(this, "Нужно $price монет", Toast.LENGTH_SHORT).show()
            return
        }

        coins -= price

        when (type) {
            "engine" -> engine[selectedCar]++
            "wheels" -> wheels[selectedCar]++
            "suspension" -> suspension[selectedCar]++
            else -> tank[selectedCar]++
        }

        saveProgress()
        showGarage()

        Toast.makeText(this, "Улучшение установлено!", Toast.LENGTH_SHORT).show()
    }

    // ВЫБОР МИРА

    private fun showWorldSelect() {
        val screen = makeRoot()

        screen.addView(makeText("🌍 ВЫБЕРИ МИР", 28f, Color.rgb(255, 195, 65)))

        val worlds = listOf(
            "🏜 ПУСТЫНЯ\nПесчаные холмы",
            "❄️ СНЕЖНЫЕ ГОРЫ\nКрутые снежные склоны",
            "🌲 ЗЕЛЁНЫЙ ЛЕС\nДеревья и мосты"
        )

        worlds.forEachIndexed { index, name ->
            val button = makeButton(name) {
                selectedWorld = index
                saveProgress()
                showCarSelect()
            }

            button.textSize = 18f

            screen.addView(
                button,
                LinearLayout.LayoutParams(-1, 0, 1f).apply {
                    setMargins(4, 8, 4, 8)
                }
            )
        }

        addButton(screen, "← НАЗАД") {
            showMainMenu()
        }

        setContentView(screen)
        screen.alpha = 0f
        screen.animate().alpha(1f).setDuration(300).start()
    }

    // ВЫБОР МАШИНЫ

    private fun showCarSelect() {
        val screen = makeRoot()

        screen.addView(makeText("🏎️ ВЫБЕРИ МАШИНУ", 27f, Color.rgb(255, 195, 65)))

        val preview = GaragePreviewView(this)
        preview.carColor = carColors[selectedCar]

        screen.addView(
            preview,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        screen.addView(makeText(carNames[selectedCar], 23f))

        screen.addView(
            makeText(
                if (selectedCar in ownedCars) {
                    "Машина готова к гонке!"
                } else {
                    "Эта машина ещё не куплена.\nЦена: ${carPrices[selectedCar]} монет"
                },
                16f,
                Color.YELLOW
            )
        )

        addRow(
            screen,
            makeButton("◀ НАЗАД") {
                selectedCar = (selectedCar + 3) % 4
                showCarSelect()
            },
            makeButton("ВПЕРЁД ▶") {
                selectedCar = (selectedCar + 1) % 4
                showCarSelect()
            }
        )

        if (selectedCar in ownedCars) {
            addButton(screen, "🔥 НАЧАТЬ ГОНКУ") {
                saveProgress()
                showGame()
            }
        } else {
            addButton(screen, "🔧 ОТКРЫТЬ ГАРАЖ") {
                showGarage()
            }
        }

        addButton(screen, "← ВЫБОР МИРА") {
            showWorldSelect()
        }

        setContentView(screen)
    }

    // ЗАПУСК ГОНКИ

    private fun showGame() {
        val car = selectedCar

        setContentView(
            GameView(
                this,
                carColors[car],
                car,
                selectedWorld,
                engine[car],
                wheels[car],
                suspension[car],
                tank[car]
            ) { earned, distance, tricks ->
                coins += earned
                bestDistance = max(bestDistance, distance)
                saveProgress()

                runOnUiThread {
                    showResults(distance, earned, tricks)
                }
            }
        )
    }

    // РЕЗУЛЬТАТЫ

    private fun showResults(distance: Int, earned: Int, tricks: Int) {
        val screen = makeRoot()

        screen.addView(
            makeText("🏁 ЗАЕЗД ОКОНЧЕН!", 28f, Color.rgb(255, 195, 65))
        )

        screen.addView(
            makeText(
                "\nДистанция: $distance м\n\n" +
                    "Монеты за гонку: +$earned\n\n" +
                    "Сальто: $tricks\n\n" +
                    "Рекорд: $bestDistance м\n\n" +
                    "Всего монет: $coins",
                21f,
                Color.WHITE
            )
        )

        addButton(screen, "🔁 ЕЩЁ ОДНА ГОНКА") {
            showWorldSelect()
        }

        addButton(screen, "🔧 ГАРАЖ") {
            showGarage()
        }

        addButton(screen, "🏠 ГЛАВНОЕ МЕНЮ") {
            showMainMenu()
        }

        setContentView(screen)
    }

    @Deprecated("Deprecated in Android")
    override fun onBackPressed() {
        showMainMenu()
    }
}

// ОБЩИЙ ГРАДИЕНТ

private fun drawGradient(
    c: Canvas,
    p: Paint,
    w: Float,
    h: Float,
    top: Int,
    bottom: Int
) {
    p.shader = LinearGradient(
        0f, 0f, 0f, h,
        top, bottom,
        Shader.TileMode.CLAMP
    )
    c.drawRect(0f, 0f, w, h, p)
    p.shader = null
}

// ФОН ГЛАВНОГО МЕНЮ

private class MenuPreviewView(context: Context) : View(context) {

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private var tick = 0f

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()

        drawGradient(
            c, p, w, h,
            Color.rgb(45, 115, 175),
            Color.rgb(190, 220, 225)
        )

        p.color = Color.YELLOW
        c.drawCircle(w * .82f, h * .17f, 32f, p)

        p.color = Color.rgb(60, 120, 75)

        val hills = Path()
        hills.moveTo(0f, h * .75f)
        hills.cubicTo(
            w * .25f, h * .30f,
            w * .45f, h * .90f,
            w * .70f, h * .52f
        )
        hills.cubicTo(w * .85f, h * .30f, w, h * .75f, w, h)
        hills.lineTo(0f, h)
        hills.close()
        c.drawPath(hills, p)

        c.save()
        c.translate(w * .5f - 85f, h * .56f + sin(tick) * 3f)
        drawPreviewCar(c, p, Color.rgb(244, 145, 35))
        c.restore()

        tick += .04f
        postInvalidateDelayed(35)
    }
}

// МАШИНА В ГАРАЖЕ

private class GaragePreviewView(context: Context) : View(context) {

    var carColor = Color.rgb(244, 145, 35)
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()

        drawGradient(
            c, p, w, h,
            Color.rgb(60, 135, 190),
            Color.rgb(190, 220, 225)
        )

        p.color = Color.rgb(75, 135, 70)
        c.drawOval(-w * .1f, h * .65f, w * .55f, h * 1.1f, p)
        c.drawOval(w * .4f, h * .62f, w * 1.1f, h * 1.1f, p)

        c.save()
        c.translate(w * .5f - 85f, h * .45f)
        drawPreviewCar(c, p, carColor)
        c.restore()
    }
}

private fun drawPreviewCar(c: Canvas, p: Paint, color: Int) {
    p.color = color
    c.drawRoundRect(0f, 30f, 150f, 82f, 14f, 14f, p)

    p.color = Color.rgb(35, 50, 65)
    c.drawRoundRect(35f, 3f, 112f, 48f, 13f, 13f, p)

    p.color = Color.rgb(125, 205, 235)
    c.drawRoundRect(43f, 10f, 104f, 40f, 8f, 8f, p)

    p.color = Color.rgb(25, 27, 30)
    c.drawCircle(30f, 80f, 21f, p)
    c.drawCircle(120f, 80f, 21f, p)

    p.color = Color.LTGRAY
    c.drawCircle(30f, 80f, 10f, p)
    c.drawCircle(120f, 80f, 10f, p)

    p.color = Color.YELLOW
    c.drawCircle(143f, 52f, 6f, p)
}

// ИГРОВОЙ ЭКРАН

private class GameView(
    context: Context,
    private val carColor: Int,
    private val carIndex: Int,
    private val world: Int,
    private val engineLevel: Int,
    private val wheelLevel: Int,
    private val suspensionLevel: Int,
    private val tankLevel: Int,
    private val onFinish: (Int, Int, Int) -> Unit
) : View(context) {

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    private var carX = 150f
    private var cameraX = 0f
    private var carY = 0f

    private var velocity = 0f
    private var verticalVelocity = 0f

    private var angle = 0f
    private var spinSpeed = 0f
    private var airRotation = 0f

    private var airborne = false
    private var distance = 0
    private var earned = 0
    private var tricks = 0

    private var fuel = 100f + tankLevel * 25f
    private val maxFuel = 100f + tankLevel * 25f

    private var nitroFuel = 100f
    private var gas = false
    private var brake = false
    private var nitro = false

    private var finished = false
    private var frame = 0
    private var shake = 0f
    private var fuelMessage = 0

    private val collectedCoins = mutableSetOf<Int>()
    private val collectedCans = mutableSetOf<Int>()

    private data class Particle(
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
        var life: Int,
        val color: Int,
        val radius: Float
    )

    private val particles = mutableListOf<Particle>()

    // ПРОЦЕДУРНЫЙ РЕЛЬЕФ

    private fun noise(index: Int): Float {
        val value = sin(index * 127.1 + world * 311.7) * 43758.5453
        return (value - floor(value)).toFloat()
    }

    private fun smoothNoise(x: Float): Float {
        val index = floor(x).toInt()
        val t = x - index
        val smooth = t * t * (3f - 2f * t)

        return noise(index) * (1f - smooth) +
            noise(index + 1) * smooth
    }

    private fun isBridge(x: Float): Boolean {
        return world == 2 && (x % 3000f) in 1450f..1850f
    }

    private fun groundAt(x: Float, h: Float): Float {
        if (isBridge(x)) return h * .66f

        val waves = when (world) {
            0 -> sin(x / 100f) * 28f +
                sin(x / 43f) * 10f +
                sin(x / 270f) * 24f

            1 -> sin(x / 76f) * 43f +
                sin(x / 34f) * 17f +
                sin(x / 205f) * 29f

            else -> sin(x / 115f) * 25f +
                sin(x / 52f) * 12f +
                sin(x / 245f) * 20f
        }

        val randomHills = (smoothNoise(x / 240f) - .5f) * 45f

        return h * .70f + waves + randomHills
    }

    private fun addParticle(
        x: Float,
        y: Float,
        color: Int,
        amount: Int
    ) {
        repeat(amount) {
            particles.add(
                Particle(
                    x,
                    y,
                    (Math.random().toFloat() - .5f) * 5f,
                    -Math.random().toFloat() * 4f,
                    20 + (Math.random() * 18).toInt(),
                    color,
                    2f + Math.random().toFloat() * 4f
                )
            )
        }
    }

    private fun finish() {
        if (finished) return

        finished = true
        gas = false
        brake = false
        nitro = false

        onFinish(earned + 25, distance, tricks)
    }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)

        val w = width.toFloat()
        val h = height.toFloat()

        if (w <= 0f || h <= 0f || finished) return

        frame++

        if (carY == 0f) {
            carY = groundAt(carX + 60f, h) - 78f
        }

        updatePhysics(w, h)
        updateCollectibles(h)
        drawWorld(c, w, h)
        drawCollectibles(c, w, h)
        drawParticles(c)
        drawCarOnScreen(c)
        drawHud(c, w, h)

        postInvalidateDelayed(25)
    }

    // ФИЗИКА

    private fun updatePhysics(w: Float, h: Float) {
        val baseSpeed = when (carIndex) {
            0 -> 13f
            1 -> 12f
            2 -> 15f
            else -> 16.5f
        }

        val maxSpeed = baseSpeed + engineLevel * 1.5f

        if (gas && fuel > 0f) {
            velocity = min(
                maxSpeed,
                velocity + .23f + engineLevel * .025f
            )

            fuel = max(
                0f,
                fuel - (.035f + velocity * .0014f)
            )
        }

        if (brake) {
            velocity = max(-2f, velocity - .32f)
        }

        if (nitro && nitroFuel > 0f && fuel > 0f) {
            velocity = min(maxSpeed + 9f, velocity + .48f)
            nitroFuel = max(0f, nitroFuel - 1.0f)

            if (frame % 3 == 0) {
                addParticle(
                    carX - cameraX,
                    carY + 65f,
                    Color.CYAN,
                    2
                )
            }
        } else {
            nitroFuel = min(100f, nitroFuel + .09f)
        }

        if (!gas && !brake && !nitro) {
            velocity *= .991f
        }

        if (fuel <= 0f) {
            finish()
            return
        }

        val grip = 1f + wheelLevel * .055f

        carX = max(80f, carX + velocity * grip)

        val ground = (
            groundAt(carX + 25f, h) +
                groundAt(carX + 100f, h)
            ) / 2f - 78f

        val wasAirborne = airborne

        verticalVelocity += .62f
        carY += verticalVelocity

        airborne = carY < ground - 2f

        if (airborne) {
            // Медленное вращение, ближе к Hill Climb Racing.
            if (gas) spinSpeed -= .035f
            if (brake) spinSpeed += .035f

            spinSpeed *= .992f
            angle += spinSpeed
            airRotation += abs(spinSpeed)
        } else if (carY >= ground) {
            carY = ground

            if (wasAirborne) {
                if (airRotation >= Math.PI * 1.65) {
                    tricks++
                    earned += 50
                    fuelMessage = 55

                    addParticle(
                        carX - cameraX + 60f,
                        carY + 70f,
                        Color.YELLOW,
                        20
                    )
                }

                val softness = 1f / (1f + suspensionLevel * .25f)

                if (abs(verticalVelocity) > 3f) {
                    shake = min(abs(verticalVelocity) * softness, 11f)

                    addParticle(
                        carX - cameraX + 35f,
                        ground + 5f,
                        Color.LTGRAY,
                        8
                    )
                }

                airRotation = 0f
                spinSpeed = 0f
            }

            verticalVelocity =
                if (wasAirborne) {
                    -min(
                        abs(verticalVelocity) * .08f /
                            (1f + suspensionLevel * .2f),
                        2f
                    )
                } else {
                    0f
                }

            val slope = atan2(
                groundAt(carX + 100f, h) -
                    groundAt(carX + 25f, h),
                75f
            )

            angle += (slope - angle) * .13f
        }

        val targetCamera = max(0f, carX - w * .36f)
        cameraX += (targetCamera - cameraX) * .13f

        distance = ((carX - 150f) / 10f).toInt().coerceAtLeast(0)

        shake *= .82f
    }

    // МОНЕТЫ И БЕНЗИН

    private fun updateCollectibles(h: Float) {
        val coinStart = 450f
        val coinSpacing = 680f

        val first = max(
            0,
            ((carX - 500f - coinStart) / coinSpacing).toInt()
        )

        for (row in first..first + 4) {
            for (j in 0..5) {
                val id = row * 10 + j
                val coinX = coinStart + row * coinSpacing + j * 38f
                val coinY = groundAt(coinX, h) - 65f

                if (
                    abs(carX + 60f - coinX) < 38f &&
                    abs(carY + 40f - coinY) < 90f &&
                    collectedCoins.add(id)
                ) {
                    earned += 10

                    addParticle(
                        coinX - cameraX,
                        coinY,
                        Color.YELLOW,
                        5
                    )
                }
            }
        }

        val canSpacing = 1600f
        val canFirst = max(0, (carX / canSpacing).toInt() - 1)

        for (i in canFirst..canFirst + 3) {
            val canX = 1000f + i * canSpacing
            val canY = groundAt(canX, h) - 58f

            if (
                abs(carX + 60f - canX) < 48f &&
                abs(carY + 40f - canY) < 100f &&
                collectedCans.add(i)
            ) {
                fuel = maxFuel
                fuelMessage = 100
                earned += 15

                addParticle(
                    canX - cameraX,
                    canY,
                    Color.GREEN,
                    24
                )
            }
        }
    }

    // МИР И РЕЛЬЕФ

    private fun drawWorld(c: Canvas, w: Float, h: Float) {
        when (world) {
            0 -> drawGradient(
                c, p, w, h,
                Color.rgb(240, 155, 75),
                Color.rgb(255, 225, 160)
            )

            1 -> drawGradient(
                c, p, w, h,
                Color.rgb(75, 140, 205),
                Color.rgb(220, 240, 250)
            )

            else -> drawGradient(
                c, p, w, h,
                Color.rgb(65, 155, 205),
                Color.rgb(200, 235, 205)
            )
        }

        p.color = Color.rgb(255, 238, 170)
        c.drawCircle(w * .82f, h * .16f, 32f, p)

        drawBackgroundFeatures(c, w, h)
        drawGround(c, w, h)
        drawBridge(c, w, h)
    }

    private fun drawBackgroundFeatures(c: Canvas, w: Float, h: Float) {
        c.save()
        c.translate(-cameraX * .16f, 0f)

        for (i in -2..12) {
            val x = i * 190f

            if (world == 2) {
                p.color = Color.rgb(35, 105, 65)

                val tree = Path()
                tree.moveTo(x, h * .68f)
                tree.lineTo(x + 40f, h * .25f)
                tree.lineTo(x + 82f, h * .68f)
                tree.close()

                c.drawPath(tree, p)

                p.color = Color.rgb(95, 65, 40)
                c.drawRect(
                    x + 36f, h * .58f,
                    x + 45f, h * .75f,
                    p
                )
            } else {
                p.color =
                    if (world == 1) {
                        Color.rgb(175, 205, 220)
                    } else {
                        Color.rgb(195, 135, 75)
                    }

                val mountain = Path()
                mountain.moveTo(x, h * .68f)
                mountain.lineTo(x + 95f, h * .28f)
                mountain.lineTo(x + 185f, h * .68f)
                mountain.close()

                c.drawPath(mountain, p)

                if (world == 1) {
                    p.color = Color.WHITE
                    val snow = Path()
                    snow.moveTo(x + 70f, h * .39f)
                    snow.lineTo(x + 95f, h * .28f)
                    snow.lineTo(x + 120f, h * .39f)
                    snow.close()
                    c.drawPath(snow, p)
                }
            }
        }

        c.restore()
    }

    private fun drawGround(c: Canvas, w: Float, h: Float) {
        val surface = Path()
        surface.moveTo(0f, groundAt(cameraX, h))

        var x = 0f
        while (x <= w + 10f) {
            surface.lineTo(x, groundAt(cameraX + x, h))
            x += 6f
        }

        surface.lineTo(w, h)
        surface.lineTo(0f, h)
        surface.close()

        p.color = when (world) {
            0 -> Color.rgb(215, 160, 80)
            1 -> Color.rgb(230, 240, 247)
            else -> Color.rgb(85, 165, 75)
        }

        c.drawPath(surface, p)

        val dirt = Path()
        dirt.moveTo(0f, groundAt(cameraX, h) + 22f)

        x = 0f
        while (x <= w + 10f) {
            dirt.lineTo(x, groundAt(cameraX + x, h) + 22f)
            x += 6f
        }

        dirt.lineTo(w, h)
        dirt.lineTo(0f, h)
        dirt.close()

        p.color = when (world) {
            0 -> Color.rgb(155, 100, 50)
            1 -> Color.rgb(165, 190, 205)
            else -> Color.rgb(105, 75, 48)
        }

        c.drawPath(dirt, p)

        // Верхняя линия рельефа
        p.color = when (world) {
            0 -> Color.rgb(245, 190, 105)
            1 -> Color.WHITE
            else -> Color.rgb(115, 195, 85)
        }

        p.strokeWidth = 5f
        c.drawPath(surface, p)
        p.strokeWidth = 1f
    }

    // МОСТЫ В ЛЕСУ

    private fun drawBridge(c: Canvas, w: Float, h: Float) {
        if (world != 2) return

        for (i in -1..3) {
            val start = 1450f + i * 3000f
            val sx = start - cameraX

            if (sx < w + 450f && sx > -450f) {
                val gy = h * .66f

                p.color = Color.rgb(105, 70, 42)

                for (j in 0..11) {
                    val plankX = sx + j * 36f
                    c.drawRect(
                        plankX, gy - 5f,
                        plankX + 32f, gy + 9f,
                        p
                    )
                }

                p.color = Color.rgb(65, 55, 45)
                p.strokeWidth = 4f

                c.drawLine(sx, gy - 55f, sx + 432f, gy - 55f, p)

                for (j in 0..12) {
                    val px = sx + j * 36f
                    c.drawLine(px, gy - 55f, px, gy, p)
                }

                p.strokeWidth = 1f
            }
        }
    }

    // ПРЕДМЕТЫ НА КАРТЕ

    private fun drawCollectibles(c: Canvas, w: Float, h: Float) {
        val firstRow = max(0, (cameraX / 680f).toInt() - 1)

        for (row in firstRow..firstRow + 4) {
            for (j in 0..5) {
                val id = row * 10 + j
                if (id in collectedCoins) continue

                val wx = 450f + row * 680f + j * 38f
                val sx = wx - cameraX

                if (sx !in -30f..w + 30f) continue

                val cy = groundAt(wx, h) - 65f

                p.color = Color.rgb(255, 185, 15)
                c.drawCircle(sx, cy, 13f, p)

                p.color = Color.rgb(255, 240, 130)
                c.drawCircle(sx, cy, 6f, p)
            }
        }

        val firstCan = max(0, (cameraX / 1600f).toInt() - 1)

        for (i in firstCan..firstCan + 4) {
            if (i in collectedCans) continue

            val wx = 1000f + i * 1600f
            val sx = wx - cameraX

            if (sx !in -35f..w + 35f) continue

            val cy = groundAt(wx, h) - 58f

            p.color = Color.rgb(30, 165, 65)
            c.drawRoundRect(
                sx - 13f, cy - 18f,
                sx + 13f, cy + 18f,
                5f, 5f, p
            )

            p.color = Color.YELLOW
            c.drawRect(sx - 7f, cy - 23f, sx + 7f, cy - 17f, p)

            p.color = Color.WHITE
            p.textSize = 14f
            p.textAlign = Paint.Align.CENTER
            c.drawText("F", sx, cy + 5f, p)
            p.textAlign = Paint.Align.LEFT
        }
    }

    // ЧАСТИЦЫ

    private fun drawParticles(c: Canvas) {
        val iterator = particles.iterator()

        while (iterator.hasNext()) {
            val a = iterator.next()

            a.x += a.vx
            a.y += a.vy
            a.vy += .12f
            a.life--

            p.color = a.color
            p.alpha = (a.life * 255 / 38).coerceIn(0, 255)

            c.drawCircle(a.x, a.y, a.radius, p)

            p.alpha = 255

            if (a.life <= 0) iterator.remove()
        }

        if (particles.size > 160) {
            particles.removeAt(0)
        }

        val screenX = carX - cameraX

        if (velocity > 1f && frame % 3 == 0) {
            addParticle(
                screenX + 20f,
                groundAt(carX + 20f, height.toFloat()),
                Color.LTGRAY,
                2
            )
        }
    }

    // МАШИНА

    private fun drawCarOnScreen(c: Canvas) {
        val screenX = carX - cameraX

        c.save()

        c.translate(sin(frame.toFloat()) * shake, 0f)

        c.rotate(
            Math.toDegrees(angle.toDouble()).toFloat(),
            screenX + 65f,
            carY + 40f
        )

        c.translate(screenX, carY)

        // Тень
        p.color = Color.argb(65, 0, 0, 0)
        c.drawOval(5f, 70f, 130f, 86f, p)

        // Корпус
        p.color = carColor
        c.drawRoundRect(0f, 25f, 125f, 69f, 12f, 12f, p)

        // Нижняя часть
        p.color = Color.rgb(45, 45, 50)
        c.drawRoundRect(8f, 56f, 118f, 70f, 5f, 5f, p)

        // Кабина
        p.color = Color.rgb(35, 55, 75)
        c.drawRoundRect(29f, 0f, 94f, 40f, 12f, 12f, p)

        // Стекло
        p.color = Color.rgb(125, 205, 235)
        c.drawRoundRect(36f, 6f, 87f, 33f, 7f, 7f, p)

        // Разделитель стекла
        p.color = Color.rgb(35, 55, 75)
        c.drawRect(59f, 5f, 64f, 34f, p)

        // Фара
        p.color = Color.YELLOW
        c.drawCircle(119f, 43f, 6f, p)

        // Колёса
        drawWheel(c, 25f, 69f)
        drawWheel(c, 99f, 69f)

        c.restore()
    }

    private fun drawWheel(c: Canvas, x: Float, y: Float) {
        c.save()

        c.rotate(
            Math.toDegrees((carX * .025f).toDouble()).toFloat(),
            x, y
        )

        p.color = Color.rgb(25, 27, 30)
        c.drawCircle(x, y, 19f, p)

        p.color = Color.LTGRAY
        c.drawCircle(x, y, 9f, p)

        p.color = Color.DKGRAY
        c.drawCircle(x, y, 4f, p)

        p.color = Color.WHITE

        for (i in 0..3) {
            c.save()
            c.rotate(i * 90f, x, y)
            c.drawLine(x, y - 9f, x, y - 17f, p)
            c.restore()
        }

        c.restore()
    }

    // ИНТЕРФЕЙС ГОНКИ

    private fun drawHud(c: Canvas, w: Float, h: Float) {
        p.color = Color.argb(195, 15, 30, 45)
        c.drawRoundRect(10f, 10f, 245f, 130f, 15f, 15f, p)

        p.color = Color.WHITE
        p.textSize = 20f
        p.typeface = Typeface.DEFAULT_BOLD
        c.drawText("$distance м", 25f, 39f, p)

        p.textSize = 15f
        p.typeface = Typeface.DEFAULT
        c.drawText("Монеты: +$earned", 25f, 65f, p)
        c.drawText("Сальто: $tricks", 25f, 88f, p)

        val worldName = listOf(
            "Пустыня",
            "Снежные горы",
            "Зелёный лес"
        )[world]

        c.drawText(worldName, 25f, 112f, p)

        // Топливная шкала
        p.color = Color.DKGRAY
        c.drawRoundRect(260f, 18f, 425f, 39f, 7f, 7f, p)

        p.color =
            if (fuel / maxFuel > .3f) Color.GREEN else Color.RED

        c.drawRoundRect(
            263f, 21f,
            263f + 159f * (fuel / maxFuel),
            36f,
            5f, 5f, p
        )

        p.color = Color.WHITE
        p.textSize = 13f
        c.drawText("БЕНЗИН ${fuel.toInt()}/${maxFuel.toInt()}", 260f, 57f, p)

        // Нитро
        p.color = Color.DKGRAY
        c.drawRoundRect(260f, 66f, 390f, 81f, 6f, 6f, p)

        p.color = Color.CYAN
        c.drawRoundRect(
            263f, 69f,
            263f + 124f * nitroFuel / 100f,
            78f,
            4f, 4f, p
        )

        p.color = Color.WHITE
        c.drawText("NITRO", 395f, 80f, p)

        // Сообщение о заправке
        if (fuelMessage > 0) {
            fuelMessage--

            p.color = Color.rgb(20, 165, 65)
            c.drawRoundRect(
                w * .18f,
                h * .24f,
                w * .82f,
                h * .24f + 55f,
                15f, 15f, p
            )

            p.color = Color.WHITE
            p.textSize = 19f
            p.textAlign = Paint.Align.CENTER
            c.drawText(
                "БАК ЗАПРАВЛЕН! 100%",
                w * .5f,
                h * .24f + 35f,
                p
            )
            p.textAlign = Paint.Align.LEFT
        }

        // Кнопка гаража
        p.color = Color.argb(200, 20, 35, 50)
        c.drawRoundRect(10f, 145f, 135f, 190f, 10f, 10f, p)

        p.color = Color.WHITE
        p.textSize = 15f
        c.drawText("← ГАРАЖ", 22f, 173f, p)

        drawPedal(c, w * .70f, h * .87f, "ГАЗ", gas)
        drawPedal(c, w * .89f, h * .87f, "ТОРМОЗ", brake)
        drawPedal(c, w * .50f, h * .73f, "NITRO", nitro)
    }

    private fun drawPedal(
        c: Canvas,
        x: Float,
        y: Float,
        label: String,
        pressed: Boolean
    ) {
        p.color = Color.argb(130, 10, 20, 30)
        c.drawRoundRect(
            x - 57f, y - 35f,
            x + 57f, y + 35f,
            14f, 14f, p
        )

        p.color =
            if (pressed) Color.rgb(255, 165, 30)
            else Color.rgb(40, 65, 85)

        c.drawRoundRect(
            x - 53f, y - 31f,
            x + 53f, y + 31f,
            12f, 12f, p
        )

        p.color = Color.WHITE
        p.textSize = 14f
        p.textAlign = Paint.Align.CENTER
        p.typeface = Typeface.DEFAULT_BOLD
        c.drawText(label, x, y + 5f, p)

        p.textAlign = Paint.Align.LEFT
        p.typeface = Typeface.DEFAULT
    }

    // УПРАВЛЕНИЕ

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val w = width.toFloat()
        val h = height.toFloat()

        if (
            e.action == MotionEvent.ACTION_DOWN &&
            e.x < 150f &&
            e.y < 205f
        ) {
            finish()
            return true
        }

        if (
            e.action == MotionEvent.ACTION_UP ||
            e.action == MotionEvent.ACTION_CANCEL
        ) {
            gas = false
            brake = false
            nitro = false
            return true
        }

        gas = false
        brake = false
        nitro = false

        for (i in 0 until e.pointerCount) {
            val x = e.getX(i)
            val y = e.getY(i)

            if (y > h * .72f && x > w * .60f && x < w * .80f) {
                gas = true
            }

            if (y > h * .72f && x >= w * .80f) {
                brake = true
            }

            if (
                y > h * .60f &&
                y < h * .82f &&
                x > w * .38f &&
                x < w * .60f
            ) {
                nitro = true
            }
        }

        return true
    }
}