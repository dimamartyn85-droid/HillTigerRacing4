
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
    private val carColors = listOf(
        Color.rgb(244,145,35), Color.rgb(220,55,45),
        Color.rgb(45,130,220), Color.rgb(35,35,42)
    )

    private var coins = 250
    private var selectedCar = 0
    private var bestDistance = 0
    private var selectedWorld = 0
    private val ownedCars = mutableSetOf(0)

    // Прокачка отдельно для каждой машины
    private val engine = IntArray(4)
    private val wheels = IntArray(4)
    private val suspension = IntArray(4)
    private val tank = IntArray(4)

    private lateinit var statusText: TextView
    private lateinit var carNameText: TextView
    private lateinit var carInfoText: TextView
    private lateinit var buyButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadProgress()
        showGarage()
    }

    private fun loadProgress() {
        val p = getSharedPreferences("hill_tiger_save", Context.MODE_PRIVATE)
        coins = p.getInt("coins", 250)
        bestDistance = p.getInt("best_distance", 0)
        selectedCar = p.getInt("selected_car", 0).coerceIn(0, 3)
        selectedWorld = p.getInt("selected_world", 0).coerceIn(0, 2)

        ownedCars.clear()
        (p.getString("owned_cars", "0") ?: "0").split(",").forEach {
            it.toIntOrNull()?.let { n -> if (n in 0..3) ownedCars.add(n) }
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

    private fun makeButton(text: String, action: () -> Unit): Button {
        return Button(this).apply {
            this.text = text
            textSize = 12f
            setOnClickListener { action() }
        }
    }

    private fun addRow(root: LinearLayout, vararg buttons: Button) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        buttons.forEach {
            val lp = LinearLayout.LayoutParams(0, -2, 1f)
            lp.setMargins(2, 2, 2, 2)
            row.addView(it, lp)
        }
        root.addView(row, LinearLayout.LayoutParams(-1, -2))
    }

    private fun showGarage() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(18,30,48))
        }

        root.addView(TextView(this).apply {
            text = "🐯 HILL TIGER RACING"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        })

        statusText = TextView(this).apply {
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(255,215,75))
        }
        root.addView(statusText)

        val preview = CarPreviewView(this)
        root.addView(preview, LinearLayout.LayoutParams(-1, 0, 1f))

        carNameText = TextView(this).apply {
            textSize = 21f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        }
        root.addView(carNameText)

        carInfoText = TextView(this).apply {
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(Color.LTGRAY)
        }
        root.addView(carInfoText)

        addRow(root,
            makeButton("◀ МАШИНА") { changeCar(-1) },
            makeButton("КУПИТЬ / ВЫБРАТЬ") { buyOrSelectCar() },
            makeButton("МАШИНА ▶") { changeCar(1) }
        )

        addRow(root,
            makeButton("⚙ ДВИГАТЕЛЬ +") { upgrade("engine") },
            makeButton("🛞 КОЛЁСА +") { upgrade("wheels") }
        )
        addRow(root,
            makeButton("ПОДВЕСКА +") { upgrade("suspension") },
            makeButton("⛽ БАК +") { upgrade("tank") }
        )

        root.addView(makeButton("🌍 ВЫБРАТЬ МИР И ИГРАТЬ") {
            showWorldSelect()
        })

        setContentView(root)
        refreshGarage(preview)
    }

    private fun refreshGarage(preview: CarPreviewView? = null) {
        statusText.text = "🪙 $coins монет     🏆 Рекорд: $bestDistance м"
        carNameText.text = carNames[selectedCar]
        carInfoText.text =
            if (selectedCar in ownedCars) {
                "Двигатель ${engine[selectedCar]} • Колёса ${wheels[selectedCar]} • " +
                "Подвеска ${suspension[selectedCar]} • Бак ${tank[selectedCar]}"
            } else {
                "Цена машины: ${carPrices[selectedCar]} монет"
            }
        preview?.carColor = carColors[selectedCar]
        preview?.invalidate()
    }

    private fun changeCar(d: Int) {
        selectedCar = (selectedCar + d + 4) % 4
        showGarage()
    }

    private fun buyOrSelectCar() {
        if (selectedCar in ownedCars) {
            saveProgress()
            Toast.makeText(this, "Выбрана ${carNames[selectedCar]}", Toast.LENGTH_SHORT).show()
        } else {
            val price = carPrices[selectedCar]
            if (coins < price) {
                Toast.makeText(this, "Не хватает монет: $price", Toast.LENGTH_SHORT).show()
                return
            }
            coins -= price
            ownedCars.add(selectedCar)
            saveProgress()
            showGarage()
            Toast.makeText(this, "Машина куплена!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun upgrade(type: String) {
        if (selectedCar !in ownedCars) {
            Toast.makeText(this, "Сначала купи машину!", Toast.LENGTH_SHORT).show()
            return
        }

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

    private fun showWorldSelect() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(18, 18, 18, 18)
            setBackgroundColor(Color.rgb(18,30,48))
        }

        root.addView(TextView(this).apply {
            text = "ВЫБЕРИ МИР"
            textSize = 27f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        })

        val worlds = listOf(
            "🏜 ПУСТЫНЯ\nПесчаные холмы",
            "❄ СНЕЖНЫЕ ГОРЫ\nКрутые снежные склоны",
            "🌲 ЗЕЛЁНЫЙ ЛЕС\nДеревья и подвесные мосты"
        )

        worlds.forEachIndexed { index, name ->
            val b = makeButton(name) {
                selectedWorld = index
                saveProgress()
                showGame()
            }
            b.textSize = 17f
            root.addView(b, LinearLayout.LayoutParams(-1, 0, 1f))
        }

        root.addView(makeButton("← НАЗАД В ГАРАЖ") { showGarage() })
        setContentView(root)
    }

    private fun showGame() {
        val car = selectedCar
        val world = selectedWorld

        setContentView(GameView(
            this,
            carColors[car],
            car,
            world,
            engine[car],
            wheels[car],
            suspension[car],
            tank[car]
        ) { earned, distance, tricks ->
            coins += earned
            bestDistance = max(bestDistance, distance)
            saveProgress()
            runOnUiThread { showResults(distance, earned, tricks) }
        })
    }

    private fun showResults(distance: Int, earned: Int, tricks: Int) {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24, 24, 24, 24)
            setBackgroundColor(Color.rgb(18,30,48))
        }

        root.addView(TextView(this).apply {
            text = "🏁 ЗАЕЗД ОКОНЧЕН!"
            textSize = 27f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        })

        root.addView(TextView(this).apply {
            text = "\nДистанция: $distance м\n" +
                "Заработано: +$earned монет\n" +
                "Сальто: $tricks\n" +
                "Рекорд: $bestDistance м\n" +
                "Всего монет: $coins"
            textSize = 21f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(255,220,90))
        })

        root.addView(makeButton("🔁 ЕЩЁ ОДИН ЗАЕЗД") { showWorldSelect() })
        root.addView(makeButton("🏠 В ГАРАЖ") { showGarage() })
        setContentView(root)
    }

    @Deprecated("Deprecated in Android")
    override fun onBackPressed() {
        showGarage()
    }
}

private fun gradient(
    canvas: Canvas, paint: Paint,
    left: Float, top: Float, right: Float, bottom: Float,
    c1: Int, c2: Int
) {
    paint.shader = LinearGradient(0f, top, 0f, bottom, c1, c2, Shader.TileMode.CLAMP)
    canvas.drawRect(left, top, right, bottom, paint)
    paint.shader = null
}

private class CarPreviewView(context: Context) : View(context) {
    var carColor = Color.rgb(244,145,35)
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        gradient(c,p,0f,0f,w,h,Color.rgb(65,155,220),Color.rgb(205,235,245))
        p.color = Color.WHITE
        c.drawCircle(w*.8f,h*.18f,h*.08f,p)
        p.color = Color.rgb(85,155,75)
        c.drawOval(-w*.1f,h*.65f,w*.55f,h*1.1f,p)
        c.drawOval(w*.4f,h*.62f,w*1.1f,h*1.1f,p)
        c.save()
        c.translate(w*.5f-80f,h*.5f)
        c.scale(1.4f,1.4f)
        p.color = carColor
        c.drawRoundRect(0f,30f,125f,75f,12f,12f,p)
        p.color = Color.rgb(35,55,75)
        c.drawRoundRect(32f,4f,91f,43f,12f,12f,p)
        p.color = Color.rgb(135,205,235)
        c.drawRoundRect(39f,10f,84f,36f,7f,7f,p)
        p.color = Color.BLACK
        c.drawCircle(25f,74f,18f,p)
        c.drawCircle(98f,74f,18f,p)
        p.color = Color.LTGRAY
        c.drawCircle(25f,74f,8f,p)
        c.drawCircle(98f,74f,8f,p)
        c.restore()
    }
}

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
    private var vy = 0f
    private var angle = 0f
    private var spinSpeed = 0f
    private var distance = 0
    private var fuel = 100f + tankLevel * 25f
    private val maxFuel = fuel
    private var earned = 0
    private var tricks = 0
    private var finished = false
    private var gas = false
    private var brake = false
    private var nitro = false
    private var nitroFuel = 100f
    private var wheelTurn = 0f
    private var frame = 0
    private var shake = 0f
    private var airborne = false
    private var airRotation = 0f
    private var fuelMessage = 0
    private val collected = mutableSetOf<Int>()
    private val cansCollected = mutableSetOf<Int>()

    private data class Particle(
        var x: Float, var y: Float, var vx: Float, var vy: Float,
        var life: Int, val color: Int, val radius: Float
    )
    private val particles = mutableListOf<Particle>()

    private fun baseGround(x: Float, h: Float): Float {
        val variation = when (world) {
            0 -> sin(x/95f)*31f + sin(x/43f)*10f + sin(x/260f)*17f
            1 -> sin(x/75f)*48f + sin(x/36f)*15f + sin(x/210f)*24f
            else -> sin(x/110f)*25f + sin(x/52f)*11f + sin(x/250f)*18f
        }
        return h*.70f + variation
    }

    private fun isBridge(x: Float): Boolean {
        return world == 2 && (x % 2600f) in 1250f..1690f
    }

    private fun groundAt(x: Float, h: Float): Float {
        return if (isBridge(x)) h*.66f else baseGround(x,h)
    }

    private fun finish() {
        if (finished) return
        finished = true
        gas = false
        brake = false
        nitro = false
        onFinish(earned + 25, distance, tricks)
    }

    private fun addParticle(x: Float, y: Float, color: Int, amount: Int) {
        repeat(amount) {
            particles.add(Particle(
                x, y,
                (Math.random().toFloat()-.5f)*5f,
                -Math.random().toFloat()*4f,
                18 + (Math.random()*18).toInt(),
                color,
                2f + Math.random().toFloat()*4f
            ))
        }
    }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat()
        val h = height.toFloat()
        frame++
        if (finished) return

        if (carY == 0f) carY = groundAt(carX+60f,h)-88f

        val baseSpeed = when (carIndex) {
            0 -> 10.5f
            1 -> 9.5f
            2 -> 12f
            else -> 13f
        }
        val maxSpeed = baseSpeed + engineLevel*1.1f

        if (gas && fuel > 0f) {
            velocity = min(maxSpeed, velocity + .16f + engineLevel*.025f)
            fuel = max(0f, fuel - (.045f + velocity*.0018f))
        }
        if (brake) velocity = max(-2f, velocity-.28f)
        if (nitro && nitroFuel > 0f && fuel > 0f) {
            velocity = min(maxSpeed+7f, velocity+.35f)
            nitroFuel = max(0f,nitroFuel-1.1f)
            if (frame%3==0) addParticle(carX-cameraX,carY+65f,Color.CYAN,2)
        } else {
            nitroFuel = min(100f,nitroFuel+.08f)
        }
        if (!gas && !brake && !nitro) velocity *= .988f
        if (fuel <= 0f) {
            finish()
            return
        }

        val grip = 1f + wheelLevel*.07f
        carX = max(80f,carX + velocity*grip)
        wheelTurn += velocity*.08f

        val ground = (groundAt(carX+25f,h)+groundAt(carX+99f,h))/2f-88f
        val wasAirborne = airborne

        vy += .72f
        carY += vy

        airborne = carY < ground-2f

        if (airborne) {
            if (gas) spinSpeed -= .075f
            if (brake) spinSpeed += .075f
            spinSpeed *= .995f
            angle += spinSpeed
            airRotation += abs(spinSpeed)
        } else if (carY >= ground) {
            carY = ground
            if (wasAirborne) {
                if (airRotation >= Math.PI*1.65) {
                    tricks++
                    earned += 50
                    fuelMessage = 65
                    addParticle(carX-cameraX+60f,carY+75f,Color.YELLOW,18)
                }
                val softness = 1f/(1f+suspensionLevel*.22f)
                if (abs(vy)>3f) {
                    shake = min(abs(vy)*softness,12f)
                    addParticle(carX-cameraX+35f,ground+5f,Color.LTGRAY,8)
                }
                airRotation = 0f
                spinSpeed = 0f
            }
            vy = if (wasAirborne) -min(abs(vy)*.10f/(1f+suspensionLevel*.2f),2.5f) else 0f
            val slope = atan2(
                groundAt(carX+99f,h)-groundAt(carX+25f,h),74f
            )
            angle += (slope-angle)*.16f
        }

        // Камера следует за машиной
        val targetCamera = max(0f,carX-w*.38f)
        cameraX += (targetCamera-cameraX)*.12f
        distance = ((carX-150f)/10f).toInt().coerceAtLeast(0)
        shake *= .82f

        // Ряды монет
        val rowNumber = (carX/900f).toInt()
        for (row in max(0,rowNumber-1)..rowNumber+2) {
            val start = 500f + row*900f
            for (j in 0..5) {
                val id = row*10+j
                val coinX = start+j*38f
                if (abs(carX+60f-coinX)<38f &&
                    abs(carY+40f-(groundAt(coinX,h)-65f))<95f &&
                    collected.add(id)) {
                    earned += 10
                    addParticle(coinX-cameraX,groundAt(coinX,h)-65f,Color.YELLOW,5)
                }
            }
        }

        // Канистры бензина
        val canNumber = (carX/1800f).toInt()
        for (i in max(0,canNumber-1)..canNumber+2) {
            val canX = 1100f + i*1800f
            val canY = groundAt(canX,h)-58f
            if (abs(carX+60f-canX)<48f &&
                abs(carY+40f-canY)<100f &&
                cansCollected.add(i)) {
                fuel = maxFuel
                fuelMessage = 100
                earned += 15
                addParticle(canX-cameraX,canY,Color.GREEN,24)
            }
        }

        // Небо разных миров
        when (world) {
            0 -> gradient(c,p,0f,0f,w,h,Color.rgb(245,165,75),Color.rgb(255,225,155))
            1 -> gradient(c,p,0f,0f,w,h,Color.rgb(80,145,205),Color.rgb(215,235,245))
            else -> gradient(c,p,0f,0f,w,h,Color.rgb(75,170,215),Color.rgb(205,235,205))
        }

        p.color = if (world==0) Color.rgb(255,225,100) else Color.rgb(255,245,180)
        c.drawCircle(w*.82f,h*.16f,35f,p)

        // Дальний фон: лесные деревья или горы
        c.save()
        c.translate(-cameraX*.16f,0f)
        for (i in -1..8) {
            val x = i*w*.35f
            if (world==2) {
                p.color = Color.rgb(35,105,65)
                val path = Path().apply {
                    moveTo(x,h*.66f); lineTo(x+38f,h*.28f)
                    lineTo(x+76f,h*.66f); close()
                }
                c.drawPath(path,p)
                c.drawRect(x+34f,h*.55f,x+43f,h*.72f,p)
            } else {
                p.color = if (world==1) Color.rgb(180,205,220) else Color.rgb(195,135,75)
                val path = Path().apply {
                    moveTo(x,h*.67f); lineTo(x+75f,h*.30f)
                    lineTo(x+145f,h*.67f); close()
                }
                c.drawPath(path,p)
                if (world==1) {
                    p.color = Color.WHITE
                    c.drawCircle(x+75f,h*.37f,13f,p)
                }
            }
        }
        c.restore()

        // Земля и поверхность
        val path = Path().apply {
            moveTo(0f,groundAt(cameraX,h))
            var x=0f
            while (x<=w+10f) {
                lineTo(x,groundAt(cameraX+x,h))
                x+=8f
            }
            lineTo(w,h); lineTo(0f,h); close()
        }

        p.color = when(world) {
            0 -> Color.rgb(211,155,75)
            1 -> Color.rgb(225,237,245)
            else -> Color.rgb(85,165,75)
        }
        c.drawPath(path,p)

        val dirt = Path().apply {
            moveTo(0f,groundAt(cameraX,h)+22f)
            var x=0f
            while(x<=w+10f) {
                lineTo(x,groundAt(cameraX+x,h)+22f)
                x+=8f
            }
            lineTo(w,h); lineTo(0f,h); close()
        }
        p.color = when(world) {
            0 -> Color.rgb(155,100,50)
            1 -> Color.rgb(165,190,205)
            else -> Color.rgb(105,75,48)
        }
        c.drawPath(dirt,p)

        // Подвесные мосты в лесу
        if (world==2) {
            for (i in -1..3) {
                val start = 1250f+i*2600f
                val sx = start-cameraX
                if (sx < w+500f && sx > -500f) {
                    val gy = h*.66f
                    p.color = Color.rgb(95,65,40)
                    for (j in 0..12) {
                        val plankX=sx+j*36f
                        c.drawRect(plankX,gy-5f,plankX+32f,gy+9f,p)
                    }
                    p.color = Color.rgb(65,55,45)
                    p.strokeWidth=4f
                    c.drawLine(sx,gy-55f,sx+432f,gy-55f,p)
                    c.drawLine(sx,gy-55f,sx,gy,p)
                    c.drawLine(sx+432f,gy-55f,sx+432f,gy,p)
                    for (j in 0..12) {
                        val px=sx+j*36f
                        c.drawLine(px,gy-55f,px,gy,p)
                    }
                    p.strokeWidth=1f
                }
            }
        }

        // Монеты и канистры на видимой части карты
        val firstRow = max(0,(cameraX/900f).toInt()-1)
        for (row in firstRow..firstRow+3) {
            val start=500f+row*900f
            for (j in 0..5) {
                val id=row*10+j
                val wx=start+j*38f
                val sx=wx-cameraX
                if (id !in collected && sx in -30f..w+30f) {
                    val cy=groundAt(wx,h)-65f
                    p.color=Color.rgb(255,190,20)
                    c.drawCircle(sx,cy,12f,p)
                    p.color=Color.rgb(255,245,140)
                    c.drawCircle(sx,cy,6f,p)
                }
            }
        }

        val firstCan=max(0,(cameraX/1800f).toInt()-1)
        for (i in firstCan..firstCan+3) {
            val wx=1100f+i*1800f
            val sx=wx-cameraX
            if (i !in cansCollected && sx in -35f..w+35f) {
                val cy=groundAt(wx,h)-58f
                p.color=Color.rgb(35,165,65)
                c.drawRoundRect(sx-13f,cy-18f,sx+13f,cy+18f,5f,5f,p)
                p.color=Color.YELLOW
                c.drawRect(sx-7f,cy-23f,sx+7f,cy-17f,p)
                p.color=Color.WHITE
                p.textSize=13f
                p.textAlign=Paint.Align.CENTER
                c.drawText("F",sx,cy+5f,p)
                p.textAlign=Paint.Align.LEFT
            }
        }

        // Эффекты частиц
        val screenX=carX-cameraX
        if (velocity>1f && frame%3==0) {
            addParticle(screenX+20f,groundAt(carX+20f,h),Color.LTGRAY,2)
        }
        val iterator=particles.iterator()
        while(iterator.hasNext()) {
            val a=iterator.next()
            a.x+=a.vx
            a.y+=a.vy
            a.vy+=.12f
            a.life--
            p.color=a.color
            p.alpha=(a.life*255/35).coerceIn(0,255)
            c.drawCircle(a.x,a.y,a.radius,p)
            p.alpha=255
            if(a.life<=0) iterator.remove()
        }

        // Машина
        c.save()
        c.translate(sin(frame.toFloat())*shake,0f)
        c.rotate(Math.toDegrees(angle.toDouble()).toFloat(),screenX+66f,carY+40f)
        drawCar(c,screenX,carY)
        c.restore()

        // Панель
        p.color=Color.argb(195,15,30,45)
        c.drawRoundRect(10f,10f,260f,145f,15f,15f,p)
        p.color=Color.WHITE
        p.textSize=19f
        p.isFakeBoldText=true
        c.drawText("$distance м",25f,38f,p)
        p.textSize=15f
        p.isFakeBoldText=false
        c.drawText("🪙 +$earned",25f,64f,p)
        c.drawText("🏆 Рекорд",25f,88f,p)
        c.drawText("🌍 "+listOf("Пустыня","Снежные горы","Зелёный лес")[world],25f,115f,p)

        // Бензин
        p.color=Color.DKGRAY
        c.drawRoundRect(275f,18f,445f,39f,7f,7f,p)
        p.color=if(fuel/maxFuel>.3f) Color.GREEN else Color.RED
        c.drawRoundRect(278f,21f,278f+164f*(fuel/maxFuel),36f,5f,5f,p)
        p.color=Color.WHITE
        p.textSize=13f
        c.drawText("⛽ ${fuel.toInt()} / ${maxFuel.toInt()}%",275f,58f,p)

        p.color=Color.DKGRAY
        c.drawRoundRect(275f,67f,405f,82f,6f,6f,p)
        p.color=Color.CYAN
        c.drawRoundRect(278f,70f,278f+124f*nitroFuel/100f,79f,4f,4f,p)
        p.color=Color.WHITE
        c.drawText("NITRO",410f,80f,p)

        if (fuelMessage>0) {
            fuelMessage--
            p.color=Color.rgb(20,170,65)
            c.drawRoundRect(w*.20f,h*.25f,w*.80f,h*.25f+55f,15f,15f,p)
            p.color=Color.WHITE
            p.textSize=20f
            p.textAlign=Paint.Align.CENTER
            c.drawText("БАК ЗАПРАВЛЕН! 100%",w*.5f,h*.25f+35f,p)
            p.textAlign=Paint.Align.LEFT
        }

        // Гараж и кнопки
        p.color=Color.argb(190,20,35,50)
        c.drawRoundRect(10f,155f,130f,198f,10f,10f,p)
        p.color=Color.WHITE
        p.textSize=15f
        c.drawText("← ГАРАЖ",22f,182f,p)

        drawPedal(c,w*.70f,h*.87f,"ГАЗ",gas)
        drawPedal(c,w*.89f,h*.87f,"ТОРМОЗ",brake)
        drawPedal(c,w*.50f,h*.73f,"NITRO",nitro)

        postInvalidateDelayed(30)
    }

    private fun drawCar(c: Canvas,x: Float,y: Float) {
        c.save()
        c.translate(x,y)
        p.color=carColor
        c.drawRoundRect(0f,25f,125f,69f,12f,12f,p)
        p.color=Color.rgb(45,45,50)
        c.drawRoundRect(8f,56f,118f,70f,5f,5f,p)
        p.color=Color.rgb(35,55,75)
        c.drawRoundRect(29f,0f,94f,40f,12f,12f,p)
        p.color=Color.rgb(125,205,235)
        c.drawRoundRect(36f,6f,87f,33f,7f,7f,p)
        p.color=Color.rgb(35,55,75)
        c.drawRect(59f,5f,64f,34f,p)
        drawWheel(c,25f,69f)
        drawWheel(c,99f,69f)
        p.color=Color.YELLOW
        c.drawCircle(119f,43f,6f,p)
        c.restore()
    }

    private fun drawWheel(c: Canvas,x: Float,y: Float) {
        c.save()
        c.rotate(Math.toDegrees(wheelTurn.toDouble()).toFloat(),x,y)
        p.color=Color.rgb(25,27,30)
        c.drawCircle(x,y,19f,p)
        p.color=Color.LTGRAY
        c.drawCircle(x,y,9f,p)
        p.color=Color.DKGRAY
        c.drawCircle(x,y,4f,p)
        p.color=Color.WHITE
        for(i in 0..3) {
            c.save()
            c.rotate(i*90f,x,y)
            c.drawLine(x,y-9f,x,y-17f,p)
            c.restore()
        }
        c.restore()
    }

    private fun drawPedal(c: Canvas,x: Float,y: Float,label: String,pressed: Boolean) {
        p.color=Color.argb(120,10,20,30)
        c.drawRoundRect(x-57f,y-35f,x+57f,y+35f,14f,14f,p)
        p.color=if(pressed) Color.rgb(255,165,30) else Color.rgb(40,65,85)
        c.drawRoundRect(x-53f,y-31f,x+53f,y+31f,12f,12f,p)
        p.color=Color.WHITE
        p.textSize=14f
        p.textAlign=Paint.Align.CENTER
        p.isFakeBoldText=true
        c.drawText(label,x,y+5f,p)
        p.textAlign=Paint.Align.LEFT
        p.isFakeBoldText=false
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val w=width.toFloat()
        val h=height.toFloat()

        if(e.action==MotionEvent.ACTION_DOWN &&
            e.x<150f && e.y<205f) {
            finish()
            return true
        }

        if(e.action==MotionEvent.ACTION_UP || e.action==MotionEvent.ACTION_CANCEL) {
            gas=false
            brake=false
            nitro=false
            return true
        }

        gas=false
        brake=false
        nitro=false

        for(i in 0 until e.pointerCount) {
            val x=e.getX(i)
            val y=e.getY(i)
            if(y>h*.72f && x>w*.60f && x<w*.80f) gas=true
            if(y>h*.72f && x>=w*.80f) brake=true
            if(y>h*.60f && y<h*.82f && x>w*.38f && x<w*.60f) nitro=true
        }
        return true
    }
}
