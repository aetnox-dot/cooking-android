package com.aetnox.cooking.ui.component

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp as lerpColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ─── Таймлайн Акта 2 (внутренняя шкала сцены с ускорением ACT2_SPEED) ──────────

private const val ACT_START = MochiTimeline.LOGO_ACT_START // 12.25f
private const val ACT2_SPEED = 1.0f
private const val BOARD_LIFT_END = 12.95f
private const val WORD_IN_START = 12.62f
private const val WORD_IN_END = 13.15f

private const val T_JUMP_0 = 13.32f
private const val T_HIT_O1 = 13.78f

private const val T_JUMP_1 = 14.12f
private const val T_HIT_O2 = 14.58f

private const val T_JUMP_2 = 14.92f
private const val T_HIT_K = 15.30f
private const val T_HIT_I = 15.58f
private const val T_HIT_N = 15.86f
private const val T_LAND_3 = 16.22f

private const val T_HAT_START = 16.48f
private const val T_HAT_LAND = 16.86f

private const val LOGO_SCALE = 1.36f
private val CHEEK_PINK = Color(0xFFFAD2D6)
private val INK_BROWN = Color(0xFF382820)
private val LETTER_LIGHT = Color(0xFFF5EDE3)

/**
 * Второй акт стартовой анимации:
 * доска с тремя готовыми моти поднимается вверх, под ней появляется слово «cookin»,
 * первые две моти заменяют буквы «o», третья отскакивает от «k», катится по «k -> i -> n»,
 * встаёт справа от «n» и получает сверху поварской колпак — получается логотип из шапки.
 */
internal fun DrawScope.drawMochiLogoFinale(
    realT: Float,
    idleT: Float,
    cx: Float,
    cy: Float,
    kitchenFrame: MochiFrame,
    squishFactor: Float,
    isNothingTheme: Boolean
) {
    val t = (ACT_START + (realT - MochiTimeline.LOGO_ACT_START) * ACT2_SPEED).coerceIn(ACT_START, 17.60f)
    val idleEnv = easeOut(phase(idleT, 0f, 0.45f))
    val liftP = easeInOut(phase(t, ACT_START, BOARD_LIFT_END))
    val boardScale = lerp(1f, 0.60f, liftP)
    val boardExitP = easeIn(phase(t, 14.98f, 15.48f))
    val boardShiftY = lerp(0f, -96f, liftP) - 105f * boardExitP
    val boardPivot = kitchenFrame.cam.p(0f, BOARD_TOP, 0f)
    val jumpLaunch = floatArrayOf(T_JUMP_0, T_JUMP_1, T_JUMP_2)

    // 1. Доска и сидящие на ней моти до момента отрыва
    if (boardExitP < 0.999f) {
        val kick0 = damped(phase(t, T_JUMP_0, T_JUMP_0 + 0.36f), 1.2f, 4.5f)
        val kick1 = damped(phase(t, T_JUMP_1, T_JUMP_1 + 0.36f), 1.2f, 4.5f)
        val kick2 = damped(phase(t, T_JUMP_2, T_JUMP_2 + 0.36f), 1.2f, 4.5f)
        val boardKickY = (kick0 + kick1 + kick2) * 5.5f
        val boardTilt = -kick0 * 2.4f + kick2 * 2.4f

        withAlphaLayer(1f - boardExitP) {
            translate(0f, boardShiftY + boardKickY) {
                rotate(boardTilt, pivot = boardPivot) {
                    scale(boardScale, boardScale, pivot = boardPivot) {
                        drawServingBoard(kitchenFrame)
                        for (i in WRAP_X.indices) {
                            if (t < jumpLaunch[i]) {
                                val ant = sin(phase(t, jumpLaunch[i] - 0.17f, jumpLaunch[i]) * PI.toFloat())
                                val antSx = 1f + 0.18f * ant
                                val antSy = 1f - 0.20f * ant
                                val breath = sin((kitchenFrame.t - 14.5f) * 3.2f + i) * 0.018f
                                drawWrapper(
                                    f = kitchenFrame,
                                    x = WRAP_X[i],
                                    y = BOARD_TOP,
                                    z = 0f,
                                    radius = WRAP_R,
                                    wrap = 1f,
                                    hasBall = true,
                                    ballSquash = 0f,
                                    sx = (1f + breath) * kitchenFrame.squishX * antSx,
                                    sy = (1f - breath) * kitchenFrame.squishY * antSy,
                                    face = 1f,
                                    index = i
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Точка отрыва i-й моти с поднятой доски
    fun launchPos(i: Int) = Offset(cx + WRAP_X[i] * 0.60f, boardPivot.y - 96f)

    // 2. Координаты слова «cookin» и пошаговая раздвижка слотов
    val wordAlpha = phase(t, WORD_IN_START, WORD_IN_START + 0.22f)
    val wordIn = easeOutBack(phase(t, WORD_IN_START, WORD_IN_END))
    val centerLift = easeInOut(phase(t, 15.35f, 16.35f))
    val baseY = lerp(cy + 64f, cy + 32f, centerLift) + (1f - wordIn) * 44f

    val s1 = easeOutBack(phase(t, T_HIT_O1, T_HIT_O1 + 0.34f))
    val s2 = easeOutBack(phase(t, T_HIT_O2, T_HIT_O2 + 0.34f))
    val s3 = easeInOut(phase(t, T_HIT_K, T_LAND_3 + 0.22f))

    fun stageLerp(v0: Float, v1: Float, v2: Float, v3: Float): Float {
        val ab = lerp(v0, v1, s1)
        val abc = lerp(ab, v2, s2)
        return lerp(abc, v3, s3)
    }

    val cLeftVx = stageLerp(38.0f, 24.0f, 16.0f, 4.5f)
    val slotO1CenterVx = stageLerp(71.5f, 61.5f, 55.5f, 44.0f)
    val slotO2CenterVx = stageLerp(99.0f, 94.0f, 92.5f, 81.0f)
    val kStemVx = stageLerp(119.0f, 116.0f, 118.5f, 107.0f)
    val iCenterVx = stageLerp(143.0f, 140.0f, 142.5f, 131.0f)
    val nLeftVx = stageLerp(155.0f, 152.0f, 154.5f, 143.0f)
    val chefCenterVx = 187.5f

    fun lx(vx: Float): Float = cx + (vx - 105f) * LOGO_SCALE
    fun ly(vy: Float): Float = baseY + (vy - 50.5f) * LOGO_SCALE

    val letterColor = if (isNothingTheme) LETTER_LIGHT else INK_BROWN
    val logoTapPivot = Offset(cx, baseY - 16f)

    // Общий тап-отклик логотипа (squishFactor)
    scale(
        scaleX = if (squishFactor != 0f) kitchenFrame.squishX else 1f,
        scaleY = if (squishFactor != 0f) kitchenFrame.squishY else 1f,
        pivot = logoTapPivot
    ) {
        // 3. Отрисовка букв «c o o k i n»
        if (wordAlpha > 0.005f) {
            withAlphaLayer(wordAlpha) {
                drawCookinLetters(
                    f = kitchenFrame,
                    realT = t,
                    letterColor = letterColor,
                    cLeftVx = cLeftVx,
                    slotO1CenterVx = slotO1CenterVx,
                    slotO2CenterVx = slotO2CenterVx,
                    kStemVx = kStemVx,
                    iCenterVx = iCenterVx,
                    nLeftVx = nLeftVx,
                    lx = ::lx,
                    ly = ::ly
                )
            }
        }

        // Облачка пудры от приземления первых двух моти на «o»
        drawWordImpactDust(kitchenFrame, t, T_HIT_O1, Offset(lx(slotO1CenterVx), ly(50.5f)))
        drawWordImpactDust(kitchenFrame, t, T_HIT_O2, Offset(lx(slotO2CenterVx), ly(50.5f)))

        // 4. Моти 0 (прыжок на первую «o»)
        if (t >= T_JUMP_0) {
            val start = launchPos(0)
            val end = Offset(lx(slotO1CenterVx), ly(50.5f))
            val u = phase(t, T_JUMP_0, T_HIT_O1)
            val pos = if (u < 1f) {
                val e = easeInOut(u)
                Offset(lerp(start.x, end.x, e), lerp(start.y, end.y, easeIn(u)) - 28f * 4f * u * (1f - u))
            } else {
                end
            }
            val flightStretch = if (u < 1f) sin(u * PI.toFloat()) * 0.20f else 0f
            val landBounce = damped(phase(t, T_HIT_O1, T_HIT_O1 + 0.52f), 1.5f, 4.3f)
            val idleBreath0 = if (t >= T_HIT_O1) sin(idleT * 2.3f) * 0.022f * idleEnv else 0f
            val sx = (1f - flightStretch * 0.65f + landBounce * 0.22f + idleBreath0)
            val sy = (1f + flightStretch - landBounce * 0.20f - idleBreath0)
            val morph = easeInOut(u)
            val halfW = lerp(21.1f, 15.5f * LOGO_SCALE, morph)
            val domeH = lerp(25.2f, 23.5f * LOGO_SCALE, morph)

            drawLogoMochi(
                f = kitchenFrame,
                baseCenter = pos,
                halfW = halfW,
                domeH = domeH,
                sx = sx,
                sy = sy,
                rotationDeg = 0f,
                colorMorph = morph,
                index = 0
            )
        }

        // 5. Моти 1 (прыжок на вторую «o»)
        if (t >= T_JUMP_1) {
            val start = launchPos(1)
            val end = Offset(lx(slotO2CenterVx), ly(50.5f))
            val u = phase(t, T_JUMP_1, T_HIT_O2)
            val pos = if (u < 1f) {
                val e = easeInOut(u)
                Offset(lerp(start.x, end.x, e), lerp(start.y, end.y, easeIn(u)) - 28f * 4f * u * (1f - u))
            } else {
                end
            }
            val flightStretch = if (u < 1f) sin(u * PI.toFloat()) * 0.20f else 0f
            val landBounce = damped(phase(t, T_HIT_O2, T_HIT_O2 + 0.52f), 1.5f, 4.3f)
            val idleBreath1 = if (t >= T_HIT_O2) sin(idleT * 2.3f + 1.4f) * 0.022f * idleEnv else 0f
            val sx = (1f - flightStretch * 0.65f + landBounce * 0.22f + idleBreath1)
            val sy = (1f + flightStretch - landBounce * 0.20f - idleBreath1)
            val morph = easeInOut(u)
            val halfW = lerp(21.1f, 15.5f * LOGO_SCALE, morph)
            val domeH = lerp(25.2f, 23.5f * LOGO_SCALE, morph)

            drawLogoMochi(
                f = kitchenFrame,
                baseCenter = pos,
                halfW = halfW,
                domeH = domeH,
                sx = sx,
                sy = sy,
                rotationDeg = 0f,
                colorMorph = morph,
                index = 1
            )
        }

        // 6. Моти 2 (прыжок на «k», перекат по «k -> i -> n», посадка справа + поварской колпак)
        if (t >= T_JUMP_2) {
            val start = launchPos(2)
            val pK = Offset(lx(kStemVx + 3f), ly(15.0f))
            val pI = Offset(lx(iCenterVx), ly(15.2f))
            val pN = Offset(lx(nLeftVx + 8f), ly(26.5f))
            val pEnd = Offset(lx(chefCenterVx), ly(50.5f))

            val pos: Offset
            val rotDeg: Float
            var sx = 1f
            var sy = 1f

            when {
                t < T_HIT_K -> {
                    val u = phase(t, T_JUMP_2, T_HIT_K)
                    pos = Offset(
                        lerp(start.x, pK.x, easeInOut(u)),
                        lerp(start.y, pK.y, easeIn(u)) - 24f * 4f * u * (1f - u)
                    )
                    rotDeg = 0f
                    val st = sin(u * PI.toFloat()) * 0.18f
                    sx = 1f - st * 0.6f
                    sy = 1f + st
                }
                t < T_HIT_I -> {
                    val u = phase(t, T_HIT_K, T_HIT_I)
                    pos = Offset(
                        lerp(pK.x, pI.x, u),
                        lerp(pK.y, pI.y, u) - 18f * 4f * u * (1f - u)
                    )
                    rotDeg = lerp(0f, 120f, u)
                    val st = sin(u * PI.toFloat()) * 0.14f
                    sx = 1f + st
                    sy = 1f - st * 0.6f
                }
                t < T_HIT_N -> {
                    val u = phase(t, T_HIT_I, T_HIT_N)
                    pos = Offset(
                        lerp(pI.x, pN.x, u),
                        lerp(pI.y, pN.y, u) - 16f * 4f * u * (1f - u)
                    )
                    rotDeg = lerp(120f, 240f, u)
                    val st = sin(u * PI.toFloat()) * 0.14f
                    sx = 1f + st
                    sy = 1f - st * 0.6f
                }
                t < T_LAND_3 -> {
                    val u = phase(t, T_HIT_N, T_LAND_3)
                    pos = Offset(
                        lerp(pN.x, pEnd.x, easeOut(u)),
                        lerp(pN.y, pEnd.y, easeIn(u)) - 20f * 4f * u * (1f - u)
                    )
                    rotDeg = lerp(240f, 360f, u)
                    val st = sin(u * PI.toFloat()) * 0.16f
                    sx = 1f - st * 0.55f
                    sy = 1f + st
                }
                else -> {
                    pos = pEnd
                    rotDeg = 0f
                    val landBounce = damped(phase(t, T_LAND_3, T_LAND_3 + 0.50f), 1.5f, 4.3f)
                    val idleBreath2 = sin(idleT * 2.3f + 2.8f) * 0.022f * idleEnv
                    sx = 1f + landBounce * 0.22f + idleBreath2
                    sy = 1f - landBounce * 0.20f - idleBreath2
                }
            }

            val morph = easeInOut(phase(t, T_JUMP_2, T_LAND_3))
            val halfW = lerp(21.1f, 18.0f * LOGO_SCALE, morph)
            val domeH = lerp(25.2f, 23.3f * LOGO_SCALE, morph)

            // Совместная упругая посадка колпака и третьей моти
            val hatImpact = if (t >= T_HAT_LAND) {
                damped(phase(t, T_HAT_LAND, T_HAT_LAND + 0.54f), 1.5f, 4.3f)
            } else {
                0f
            }
            val groupSx = 1f + hatImpact * 0.18f
            val groupSy = 1f - hatImpact * 0.17f

            scale(groupSx, groupSy, pivot = pEnd) {
                drawLogoMochi(
                    f = kitchenFrame,
                    baseCenter = pos,
                    halfW = halfW,
                    domeH = domeH,
                    sx = sx,
                    sy = sy,
                    rotationDeg = rotDeg,
                    colorMorph = morph,
                    index = 2
                )

                // Поварская шапка падает сверху на макушку и мягко покачивается в idle
                if (t >= T_HAT_START) {
                    val fallP = easeIn(phase(t, T_HAT_START, T_HAT_LAND))
                    val hatIdleRot = if (t >= T_HAT_LAND) sin(idleT * 1.7f + 0.4f) * 2.4f * idleEnv else 0f
                    val hatIdleBob = if (t >= T_HAT_LAND) sin(idleT * 2.3f + 2.8f) * 0.9f * idleEnv else 0f
                    val hatOffsetY = (1f - fallP) * (-88f) + hatIdleBob
                    val hatRot = (1f - fallP) * (-9f) + hatIdleRot
                    val hatPivot = Offset(lx(chefCenterVx), ly(26.5f))

                    translate(0f, hatOffsetY) {
                        rotate(hatRot, pivot = hatPivot) {
                            drawChefHat(
                                f = kitchenFrame,
                                lx = ::lx,
                                ly = ::ly
                            )
                        }
                    }
                }
            }
        }

        // 7. Финальные звёздочки вокруг собранного логотипа (плавное парение, вращение и мерцание)
        if (t >= 16.90f) {
            val spAlpha = easeOut(phase(t, 16.90f, 17.25f))
            val animIdle = (t - 16.90f).coerceAtLeast(0f) + idleT
            val spots = listOf(
                Offset(lx(4f), ly(12f)) to 7.5f,
                Offset(lx(209f), ly(6f)) to 8.5f,
                Offset(lx(118f), ly(4f)) to 6.0f,
                Offset(lx(198f), ly(52f)) to 6.5f
            )
            spots.forEachIndexed { idx, (spPos, r) ->
                val driftX = sin(animIdle * (1.1f + idx * 0.25f) + idx * 1.7f) * 3.2f * idleEnv
                val driftY = cos(animIdle * (0.95f + idx * 0.2f) + idx * 1.3f) * 2.6f * idleEnv
                val pulse = 0.72f + 0.32f * (0.5f + 0.5f * sin(animIdle * (2.6f + idx * 0.45f) + idx * 1.9f))
                val starAlpha = spAlpha * (0.65f + 0.35f * (0.5f + 0.5f * cos(animIdle * (2.2f + idx * 0.35f) + idx)))
                val starRot = sin(animIdle * (1.0f + idx * 0.2f) + idx) * 16f
                val movedPos = spPos + Offset(driftX, driftY)
                val color = if (idx % 2 == 0) kitchenFrame.p.sparkle else kitchenFrame.p.mintLeaf
                rotate(starRot, pivot = movedPos) {
                    drawSparkle(movedPos, r * pulse, color.copy(alpha = starAlpha))
                }
            }
        }
    }
}

// ─── Отрисовка букв «cookin» ──────────────────────────────────────────────────

private data class HandDrawnJitter(
    val dx: Float,
    val dy: Float,
    val rotDeg: Float,
    val sx: Float,
    val sy: Float,
    val bend: Float
)

/**
 * Несинхронный «живой штрих» (~4–6 fps с разной фазой для каждого элемента):
 * лёгкий сдвиг, микро-наклон и мягкая бумажная деформация.
 */
private fun handDrawnAt(frame12: Int, seed: Int): HandDrawnJitter {
    val period = if (seed % 2 == 0) 2 else 3
    val step = (frame12 + seed * 5) / period
    val h = (step * 73 + seed * 31) and 0x7FFFFFFF
    val slot = h % 6
    val dx = when (slot) { 0 -> 0.45f; 1 -> -0.40f; 2 -> 0.25f; 3 -> -0.35f; 4 -> 0.15f; else -> -0.20f }
    val dy = when ((h / 6) % 6) { 0 -> -0.35f; 1 -> 0.40f; 2 -> -0.20f; 3 -> 0.30f; 4 -> 0.15f; else -> -0.30f }
    val rot = when ((h / 36) % 5) { 0 -> 1.25f; 1 -> -1.15f; 2 -> 0.55f; 3 -> -0.65f; else -> 0.15f }
    val sx = 1f + when ((h / 180) % 4) { 0 -> 0.020f; 1 -> -0.018f; 2 -> 0.010f; else -> -0.012f }
    val sy = 1f + when ((h / 720) % 4) { 0 -> -0.018f; 1 -> 0.020f; 2 -> -0.010f; else -> 0.012f }
    val bend = when ((h / 11) % 5) { 0 -> 0.65f; 1 -> -0.60f; 2 -> 0.30f; 3 -> -0.35f; else -> 0f }
    return HandDrawnJitter(dx, dy, rot, sx, sy, bend)
}

private fun DrawScope.drawCookinLetters(
    f: MochiFrame,
    realT: Float,
    letterColor: Color,
    cLeftVx: Float,
    slotO1CenterVx: Float,
    slotO2CenterVx: Float,
    kStemVx: Float,
    iCenterVx: Float,
    nLeftVx: Float,
    lx: (Float) -> Float,
    ly: (Float) -> Float
) {
    val strokeW = 5.6f * LOGO_SCALE
    val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)

    // Буква 'c' (seed = 1)
    val jc = handDrawnAt(f.frame12, seed = 1)
    val cPivot = Offset(lx(cLeftVx + 8.5f), ly(38.5f))
    val cPath = Path().apply {
        moveTo(lx(cLeftVx + 16.5f), ly(31.5f))
        cubicTo(
            lx(cLeftVx + 14.3f) + jc.bend * 0.4f, ly(28.0f) - jc.bend * 0.5f,
            lx(cLeftVx + 11.3f), ly(27.0f) + jc.bend * 0.3f,
            lx(cLeftVx + 8.5f), ly(27.0f)
        )
        cubicTo(
            lx(cLeftVx + 3.0f) - jc.bend * 0.5f, ly(27.0f),
            lx(cLeftVx) + jc.bend * 0.4f, ly(32.0f),
            lx(cLeftVx), ly(38.5f)
        )
        cubicTo(
            lx(cLeftVx) - jc.bend * 0.4f, ly(45.0f),
            lx(cLeftVx + 3.0f) + jc.bend * 0.5f, ly(50.0f),
            lx(cLeftVx + 8.5f), ly(50.0f)
        )
        cubicTo(
            lx(cLeftVx + 11.5f), ly(50.0f) - jc.bend * 0.3f,
            lx(cLeftVx + 14.5f) - jc.bend * 0.4f, ly(48.8f) + jc.bend * 0.4f,
            lx(cLeftVx + 16.5f), ly(45.5f)
        )
    }
    translate(jc.dx, jc.dy) {
        rotate(jc.rotDeg, pivot = cPivot) {
            scale(jc.sx, jc.sy, pivot = cPivot) {
                drawPath(cPath, letterColor, style = stroke)
            }
        }
    }

    // Первая 'o' (seed = 2)
    drawSquishableLetterO(
        jitter = handDrawnAt(f.frame12, seed = 2),
        centerX = lx(slotO1CenterVx),
        topY = ly(27.5f),
        bottomY = ly(50.0f),
        rx = 8.5f * LOGO_SCALE,
        hitTime = T_HIT_O1,
        realT = realT,
        color = letterColor,
        stroke = stroke
    )

    // Вторая 'o' (seed = 3)
    drawSquishableLetterO(
        jitter = handDrawnAt(f.frame12, seed = 3),
        centerX = lx(slotO2CenterVx),
        topY = ly(27.5f),
        bottomY = ly(50.0f),
        rx = 8.5f * LOGO_SCALE,
        hitTime = T_HIT_O2,
        realT = realT,
        color = letterColor,
        stroke = stroke
    )

    // Буква 'k' (seed = 4, пружинит от удара Моти 2)
    val jk = handDrawnAt(f.frame12, seed = 4)
    val kBounce = damped(phase(realT, T_HIT_K, T_HIT_K + 0.44f), 1.4f, 4.5f)
    val kPivot = Offset(lx(kStemVx), ly(48.5f))
    translate(jk.dx, jk.dy) {
        scale((1f + kBounce * 0.16f) * jk.sx, (1f - kBounce * 0.24f) * jk.sy, pivot = kPivot) {
            rotate(kBounce * 6f + jk.rotDeg, pivot = kPivot) {
                val kStem = Path().apply {
                    moveTo(lx(kStemVx), ly(15.0f))
                    lineTo(lx(kStemVx), ly(48.5f))
                }
                val kArm = Path().apply {
                    moveTo(lx(kStemVx + 12.5f), ly(28.5f))
                    lineTo(lx(kStemVx + 1.5f) + jk.bend * 0.6f, ly(39.0f) - jk.bend * 0.4f)
                    lineTo(lx(kStemVx + 13.5f), ly(48.5f))
                }
                drawPath(kStem, letterColor, style = stroke)
                drawPath(kArm, letterColor, style = Stroke(5.4f * LOGO_SCALE, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }

    // Буква 'i' — палочка (seed = 5) и точка (seed = 6) живут раздельно
    val jiStem = handDrawnAt(f.frame12, seed = 5)
    val jiDot = handDrawnAt(f.frame12, seed = 6)
    val iBounce = damped(phase(realT, T_HIT_I, T_HIT_I + 0.44f), 1.5f, 4.3f)
    val iBase = Offset(lx(iCenterVx), ly(48.5f))
    translate(jiStem.dx, jiStem.dy) {
        rotate(jiStem.rotDeg, pivot = iBase) {
            scale((1f + iBounce * 0.10f) * jiStem.sx, (1f - iBounce * 0.14f) * jiStem.sy, pivot = iBase) {
                drawLine(
                    color = letterColor,
                    start = Offset(lx(iCenterVx), ly(28.5f)),
                    end = iBase,
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            }
        }
    }
    val dotCenter = Offset(lx(iCenterVx) + jiDot.dx, ly(18.2f) + 7.5f * LOGO_SCALE * iBounce + jiDot.dy)
    scale((1f + iBounce * 0.22f) * jiDot.sx, (1f - iBounce * 0.22f) * jiDot.sy, pivot = dotCenter) {
        drawCircle(letterColor, radius = 3.0f * LOGO_SCALE, center = dotCenter)
    }

    // Буква 'n' (seed = 7, пружинит при ударе Моти 2)
    val jn = handDrawnAt(f.frame12, seed = 7)
    val nBounce = damped(phase(realT, T_HIT_N, T_HIT_N + 0.44f), 1.4f, 4.5f)
    val nPivot = Offset(lx(nLeftVx + 8f), ly(48.5f))
    translate(jn.dx, jn.dy) {
        rotate(jn.rotDeg, pivot = nPivot) {
            scale((1f + nBounce * 0.16f) * jn.sx, (1f - nBounce * 0.22f) * jn.sy, pivot = nPivot) {
                val nPath = Path().apply {
                    moveTo(lx(nLeftVx), ly(48.5f))
                    lineTo(lx(nLeftVx), ly(28.5f))
                    moveTo(lx(nLeftVx), ly(35.0f))
                    cubicTo(
                        lx(nLeftVx) + jn.bend * 0.4f, ly(27.0f) - jn.bend * 0.5f,
                        lx(nLeftVx + 16.0f) - jn.bend * 0.4f, ly(27.0f) + jn.bend * 0.5f,
                        lx(nLeftVx + 16.0f), ly(35.0f)
                    )
                    lineTo(lx(nLeftVx + 16.0f), ly(48.5f))
                }
                drawPath(nPath, letterColor, style = stroke)
            }
        }
    }
}

private fun DrawScope.drawSquishableLetterO(
    jitter: HandDrawnJitter,
    centerX: Float,
    topY: Float,
    bottomY: Float,
    rx: Float,
    hitTime: Float,
    realT: Float,
    color: Color,
    stroke: Stroke
) {
    val squishP = phase(realT, hitTime, hitTime + 0.09f)
    if (squishP >= 1f) return
    val sx = lerp(1f, 1.55f, squishP) * jitter.sx
    val sy = lerp(1f, 0.12f, squishP) * jitter.sy
    val alpha = 1f - squishP
    val pivot = Offset(centerX, bottomY)
    translate(jitter.dx, jitter.dy) {
        rotate(jitter.rotDeg, pivot = Offset(centerX, (topY + bottomY) * 0.5f)) {
            scale(sx, sy, pivot = pivot) {
                drawOval(
                    color = color.copy(alpha = alpha),
                    topLeft = Offset(centerX - rx, topY),
                    size = Size(rx * 2f, bottomY - topY),
                    style = stroke
                )
            }
        }
    }
}

private fun DrawScope.drawWordImpactDust(
    f: MochiFrame,
    realT: Float,
    hitTime: Float,
    center: Offset
) {
    val p = phase(stepped(realT), hitTime, hitTime + 0.34f)
    if (p <= 0f || p >= 1f) return
    val dist = lerp(8f, 26f, easeOut(p))
    val r = lerp(7.5f, 2.5f, p)
    val puffs = listOf(
        Puff(Offset(center.x - dist, center.y - 3f - p * 4f), r),
        Puff(Offset(center.x + dist, center.y - 3f - p * 4f), r)
    )
    withAlphaLayer(1f - p) { drawCloud(f, puffs) }
}

// ─── Моти логотипа и поварской колпак ─────────────────────────────────────────

private fun DrawScope.drawLogoMochi(
    f: MochiFrame,
    baseCenter: Offset,
    halfW: Float,
    domeH: Float,
    sx: Float,
    sy: Float,
    rotationDeg: Float,
    colorMorph: Float,
    index: Int
) {
    val j = handDrawnAt(f.frame12, seed = 10 + index * 3)
    val fill = lerpColor(f.p.dough, Color.White, colorMorph)
    val outline = lerpColor(f.p.ink, INK_BROWN, colorMorph)
    val strokeW = 2.15f * LOGO_SCALE
    val rotPivot = Offset(baseCenter.x, baseCenter.y - domeH * 0.48f)

    // Купол точно как в ic_cookin_wordmark.xml (+ лёгкое бумажное «дыхание» боков)
    val bend = j.bend * 0.7f
    val body = Path().apply {
        val topY = baseCenter.y - domeH
        val baseY = baseCenter.y
        val sideY = baseCenter.y - domeH * 0.34f
        moveTo(baseCenter.x, topY)
        cubicTo(
            baseCenter.x + halfW * 0.55f, topY - bend * 0.3f,
            baseCenter.x + halfW + bend, baseY - domeH * 0.68f,
            baseCenter.x + halfW, sideY
        )
        cubicTo(
            baseCenter.x + halfW - bend * 0.6f, baseY - domeH * 0.08f,
            baseCenter.x + halfW * 0.61f, baseY,
            baseCenter.x, baseY
        )
        cubicTo(
            baseCenter.x - halfW * 0.61f, baseY,
            baseCenter.x - halfW - bend * 0.6f, baseY - domeH * 0.08f,
            baseCenter.x - halfW, sideY
        )
        cubicTo(
            baseCenter.x - halfW + bend, baseY - domeH * 0.68f,
            baseCenter.x - halfW * 0.55f, topY + bend * 0.3f,
            baseCenter.x, topY
        )
        close()
    }

    // Заливка, контур и личико трансформируются вместе как единое целое
    translate(j.dx * 0.85f, j.dy * 0.85f) {
        rotate(rotationDeg + j.rotDeg * 0.85f, pivot = rotPivot) {
            scale(sx * j.sx, sy * j.sy, pivot = baseCenter) {
                drawPath(body, fill)
                drawPath(body, outline, style = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))

                // Личико
                val faceCenter = Offset(baseCenter.x, baseCenter.y - domeH * 0.40f)
                val cheekRx = 2.8f * LOGO_SCALE
                val cheekRy = 1.7f * LOGO_SCALE
                val cheekDx = halfW * 0.60f
                val cheekY = faceCenter.y + 3.0f * LOGO_SCALE
                drawOval(CHEEK_PINK, Offset(faceCenter.x - cheekDx - cheekRx, cheekY - cheekRy), Size(cheekRx * 2f, cheekRy * 2f))
                drawOval(CHEEK_PINK, Offset(faceCenter.x + cheekDx - cheekRx, cheekY - cheekRy), Size(cheekRx * 2f, cheekRy * 2f))

                val eyeDx = halfW * 0.27f
                val eyeY = faceCenter.y - 0.3f * LOGO_SCALE
                val blink = ((f.frame12 + index * 13) % 38) < 2
                if (blink) {
                    drawLine(INK_BROWN, Offset(faceCenter.x - eyeDx - 2.2f, eyeY), Offset(faceCenter.x - eyeDx + 2.2f, eyeY), strokeWidth = 1.6f * LOGO_SCALE, cap = StrokeCap.Round)
                    drawLine(INK_BROWN, Offset(faceCenter.x + eyeDx - 2.2f, eyeY), Offset(faceCenter.x + eyeDx + 2.2f, eyeY), strokeWidth = 1.6f * LOGO_SCALE, cap = StrokeCap.Round)
                } else {
                    drawCircle(INK_BROWN, 1.35f * LOGO_SCALE, Offset(faceCenter.x - eyeDx, eyeY))
                    drawCircle(INK_BROWN, 1.35f * LOGO_SCALE, Offset(faceCenter.x + eyeDx, eyeY))
                }

                val smile = Path().apply {
                    moveTo(faceCenter.x - 1.8f * LOGO_SCALE, faceCenter.y + 1.5f * LOGO_SCALE)
                    quadraticTo(
                        faceCenter.x, faceCenter.y + 3.4f * LOGO_SCALE,
                        faceCenter.x + 1.8f * LOGO_SCALE, faceCenter.y + 1.5f * LOGO_SCALE
                    )
                }
                drawPath(smile, INK_BROWN, style = Stroke(1.6f * LOGO_SCALE, cap = StrokeCap.Round))
            }
        }
    }
}

private fun DrawScope.drawChefHat(
    f: MochiFrame,
    lx: (Float) -> Float,
    ly: (Float) -> Float
) {
    val j = handDrawnAt(f.frame12, seed = 21)
    val strokeW = 2.15f * LOGO_SCALE
    val hatCenter = Offset(lx(187.5f), ly(15.5f))
    val hatPath = Path().apply {
        moveTo(lx(177.0f), ly(21.5f))
        cubicTo(lx(171.5f), ly(21.5f), lx(169.0f), ly(16.2f), lx(171.5f), ly(12.0f))
        cubicTo(lx(173.5f), ly(8.5f), lx(178.0f), ly(8.0f), lx(180.5f), ly(9.3f))
        cubicTo(lx(181.8f), ly(5.0f), lx(185.5f), ly(3.2f), lx(187.5f), ly(3.2f))
        cubicTo(lx(189.5f), ly(3.2f), lx(193.2f), ly(5.0f), lx(194.5f), ly(9.3f))
        cubicTo(lx(197.0f), ly(8.0f), lx(201.5f), ly(8.5f), lx(203.5f), ly(12.0f))
        cubicTo(lx(206.0f), ly(16.2f), lx(203.5f), ly(21.5f), lx(198.0f), ly(21.5f))
        lineTo(lx(196.2f), ly(27.2f))
        cubicTo(lx(190.5f), ly(25.8f), lx(184.5f), ly(25.8f), lx(178.8f), ly(27.2f))
        close()
    }
    val innerCurve = Path().apply {
        moveTo(lx(181.2f), ly(18.2f))
        cubicTo(lx(184.5f), ly(21.0f), lx(190.5f), ly(21.0f), lx(193.8f), ly(18.2f))
    }

    // Заливка и контур колпака трансформируются вместе
    translate(j.dx * 0.8f, j.dy * 0.8f) {
        rotate(j.rotDeg * 0.9f, pivot = hatCenter) {
            scale(j.sx, j.sy, pivot = hatCenter) {
                drawPath(hatPath, Color.White)
                drawPath(hatPath, INK_BROWN, style = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(innerCurve, INK_BROWN, style = Stroke(1.9f * LOGO_SCALE, cap = StrokeCap.Round))
            }
        }
    }
}
