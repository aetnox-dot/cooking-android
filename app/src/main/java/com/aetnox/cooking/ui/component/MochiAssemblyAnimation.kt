package com.aetnox.cooking.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp as lerpColor
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/*
 * Сборка моти в стиле Good Coffee, Great Coffee — ОДНА непрерывная сцена.
 *
 * Все объекты живут в мировых координатах (x — вправо, y — высота, z — глубина),
 * а псевдо-3D камера плавно меняет наклон: сбоку (16°) -> сверху (90°) -> сбоку.
 * Поэтому смена ракурса честная: стол, пароварка и лепёшки сами «поворачиваются»,
 * а объекты никогда не телепортируются между сценами.
 *
 * Перекладка — 60 fps со squash & stretch, сыпучее/пар/брызги/нарезка — 12 fps,
 * контур «кипит» (boiling line) как у ручной анимации.
 */

/** Таймлайн сцены в секундах (используется диалогом для подписей и перемотки). */
object MochiTimeline {
    const val STEAM_START = 3.2f
    const val CUT_START = 6.2f
    const val FILL_START = 9.0f
    const val SERVE_START = 11.6f
    const val KITCHEN_SPEED = 1.24f
    const val LOGO_ACT_START = 12.25f
    const val TOTAL = 17.6f

    private val starts = floatArrayOf(0f, STEAM_START, CUT_START, FILL_START, SERVE_START)

    val sceneCount: Int get() = starts.size

    fun sceneStart(index: Int): Float = starts[index.coerceIn(0, starts.lastIndex)]

    fun sceneAt(t: Float): Int {
        var scene = 0
        for (i in starts.indices) if (t >= starts[i]) scene = i
        return scene
    }
}

// ─── Константы мира ──────────────────────────────────────────────────────────

private const val STEAM_COVER = 5.3f      // момент, когда пар полностью закрыл экран
internal const val PITCH_SIDE = 16f        // «вид сбоку» слегка сверху, как в игре
private const val STEAMER_R = 58f
private const val STEAMER_H = 38f
private const val LUMP_R = 40f
private const val PIECE_R = 30f
internal const val WRAP_R = 44f
private const val BALL_R = 14f
private const val DOUGH_Z = 28f
private const val BOWL_Z = -78f
internal const val BOARD_TOP = 12f
private const val LIFT_Y = 58f
internal const val INK_W = 3.2f

internal val WRAP_X = floatArrayOf(-84f, 0f, 84f)
private val BALL_LAUNCH = floatArrayOf(9.6f, 10.05f, 10.5f)
private const val BALL_FLIGHT = 0.42f
private val BOWL_SLOTS = listOf(Offset(-10f, -6f), Offset(10f, -5f), Offset(0f, 9f))
private val WISP_X = floatArrayOf(-26f, 8f, -6f, 24f, -16f, 16f, 0f, -30f)

// Крахмальные пятна на столе (x, z, радиус) — «оседают» из пара
private val FLOUR_PATCHES = listOf(
    Triple(0f, DOUGH_Z, 96f),
    Triple(-128f, -70f, 32f),
    Triple(-44f, -96f, 24f),
    Triple(72f, -88f, 30f),
    Triple(146f, -36f, 24f),
    Triple(-156f, 40f, 28f),
    Triple(150f, 84f, 30f),
    Triple(-96f, 110f, 26f)
)

// Сетка облаков пара, полностью перекрывающая экран (экранные смещения от центра)
private val STEAM_GRID: List<Offset> = buildList {
    for (gy in -2..2) for (gx in -2..2) add(Offset(gx * 76f, gy * 66f))
}

// ─── Публичный composable ────────────────────────────────────────────────────

@Composable
fun MochiAssemblyAnimation(
    timeSec: Float,
    squishFactor: Float,
    isNothingTheme: Boolean,
    modifier: Modifier = Modifier
) {
    // Детерминированная бумажная зернистость — без аллокаций на кадр
    val paperSpecks = remember {
        val rnd = Random(2026020)
        List(120) {
            PaperSpeck(
                nx = rnd.nextFloat(),
                ny = rnd.nextFloat(),
                radius = 0.8f + rnd.nextFloat() * 1.5f,
                alpha = 0.025f + rnd.nextFloat() * 0.05f,
                warm = rnd.nextBoolean()
            )
        }
    }

    Canvas(modifier = modifier) {
        val palette = if (isNothingTheme) MochiPalette.NothingWarm else MochiPalette.CafePastel
        drawRect(color = palette.bgBase)

        // Виртуальная сцена 340×230 вписывается в холст при любой плотности экрана
        val unit = min(size.width / 340f, size.height / 230f)
        val cx = size.width / 2f
        val cy = size.height / 2f
        val animTime = timeSec.coerceAtLeast(0f)
        val realT = animTime.coerceAtMost(MochiTimeline.TOTAL)
        val idleT = (animTime - MochiTimeline.TOTAL).coerceAtLeast(0f)
        val kitchenT = realT * MochiTimeline.KITCHEN_SPEED

        val kitchenFrame = MochiFrame(
            cam = MochiCamera(cx, cy, pitchAt(kitchenT)),
            t = kitchenT,
            frame12 = floor(animTime * 12f).toInt(),
            squish = squishFactor,
            p = palette,
            freezeBoil = false
        )

        scale(scale = unit, pivot = Offset(cx, cy)) {
            if (realT < MochiTimeline.LOGO_ACT_START) {
                drawMochiWorld(kitchenFrame)
            } else {
                val tableOut = easeInOut(phase(realT, MochiTimeline.LOGO_ACT_START, 12.95f))
                if (tableOut < 0.999f) {
                    withAlphaLayer(1f - tableOut) {
                        translate(0f, tableOut * 130f) {
                            drawTable(kitchenFrame)
                            drawFlourPatches(kitchenFrame)
                        }
                    }
                }
                val spOut = phase(realT, MochiTimeline.LOGO_ACT_START, 12.60f)
                if (spOut < 0.999f) {
                    withAlphaLayer(1f - spOut) {
                        drawFinaleSparkles(kitchenFrame)
                    }
                }
                drawMochiLogoFinale(
                    realT = realT,
                    idleT = idleT,
                    cx = cx,
                    cy = cy,
                    kitchenFrame = kitchenFrame,
                    squishFactor = squishFactor,
                    isNothingTheme = isNothingTheme
                )
            }
        }

        drawPaperTexture(paperSpecks, size.width, size.height, palette)

        // Мягкий вход в начале; в конце сцена остаётся на собранном логотипе без затухания
        val fade = 1f - phase(realT, 0f, 0.30f)
        if (fade > 0.001f) drawRect(color = palette.bgBase.copy(alpha = fade))
    }
}

// ─── Камера и кадр ───────────────────────────────────────────────────────────

internal class MochiCamera(val cx: Float, val cy: Float, pitchDeg: Float) {
    private val rad = pitchDeg * PI.toFloat() / 180f
    val sinP = sin(rad)
    val cosP = cos(rad)

    // В виде сбоку стол ниже центра, сверху — ровно по центру
    private val groundY = cy + 48f * cosP

    fun p(x: Float, y: Float, z: Float) = Offset(cx + x, groundY - y * cosP + z * sinP)

    /** Вертикальный радиус горизонтального круга на столе. */
    fun ry(r: Float) = r * sinP

    /** Сверху высоту передаём масштабом (ближе к камере — крупнее). */
    fun depth(y: Float) = 1f + y * sinP / 320f
}

internal class MochiFrame(
    val cam: MochiCamera,
    val t: Float,
    val frame12: Int,
    squish: Float,
    val p: MochiPalette,
    val freezeBoil: Boolean = false
) {
    val squishX = 1f + squish * 0.16f
    val squishY = 1f - squish * 0.14f

    // «Кипящий» контур: смещение обводки меняется 12 раз в секунду
    val boil: Offset = if (freezeBoil) {
        Offset.Zero
    } else {
        when (frame12 % 3) {
            0 -> Offset.Zero
            1 -> Offset(0.6f, -0.45f)
            else -> Offset(-0.45f, 0.55f)
        }
    }
}

private fun pitchAt(t: Float): Float {
    val toTop = easeInOut(phase(t, 3.6f, 4.8f))
    val toSide = easeInOut(phase(t, MochiTimeline.SERVE_START + 0.2f, MochiTimeline.SERVE_START + 1.2f))
    return lerp(PITCH_SIDE, 90f, toTop - toSide)
}

// ─── Сборка мира ─────────────────────────────────────────────────────────────

private fun DrawScope.drawMochiWorld(f: MochiFrame) {
    drawTable(f)
    drawFlourPatches(f)
    if (f.t < STEAM_COVER) drawSteamerStage(f)
    if (f.t >= MochiTimeline.CUT_START) drawDoughStage(f)
    drawSteamCover(f)
    drawFinaleSparkles(f)
}

private fun DrawScope.drawTable(f: MochiFrame) {
    val cam = f.cam
    val p = f.p
    val back = cam.p(0f, 0f, -170f).y
    val front = cam.p(0f, 0f, 170f).y

    drawRect(color = p.tableTop, topLeft = Offset(cam.cx - 280f, back), size = Size(560f, front - back))

    // Доски столешницы — сами сжимаются в перспективе при наклоне камеры
    var z = -136f
    while (z <= 136f) {
        val y = cam.p(0f, 0f, z).y
        drawLine(p.tableGrain, Offset(cam.cx - 280f, y), Offset(cam.cx + 280f, y), strokeWidth = 2.2f)
        z += 48f
    }

    // Торец стола виден только сбоку
    val faceH = 110f * cam.cosP
    if (faceH > 0.5f) {
        drawRect(color = p.woodBoardDark, topLeft = Offset(cam.cx - 280f, front), size = Size(560f, faceH))
        drawLine(p.ink.copy(alpha = 0.7f), Offset(cam.cx - 280f, front), Offset(cam.cx + 280f, front), strokeWidth = INK_W)
    }
    if (cam.cosP > 0.05f) {
        drawLine(p.ink.copy(alpha = 0.35f), Offset(cam.cx - 280f, back), Offset(cam.cx + 280f, back), strokeWidth = 2f)
    }
}

private fun DrawScope.drawFlourPatches(f: MochiFrame) {
    val amount = phase(f.t, STEAM_COVER, 6.2f)
    if (amount <= 0f) return
    FLOUR_PATCHES.forEach { (x, z, r) ->
        val c = f.cam.p(x, 0f, z)
        val ry = max(f.cam.ry(r), r * 0.1f)
        drawOval(f.p.flour.copy(alpha = 0.32f * amount), Offset(c.x - r, c.y - ry), Size(r * 2f, ry * 2f))
        drawOval(
            f.p.flour.copy(alpha = 0.38f * amount),
            Offset(c.x - r * 0.62f, c.y - ry * 0.62f),
            Size(r * 1.24f, ry * 1.24f)
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// СЦЕНЫ 1–2: мука, сахар и вода -> спираль -> капля -> плюх в пароварку ->
// тесто на пару собирается в комок, камера уходит наверх, пар заливает экран.
// ─────────────────────────────────────────────────────────────────────────────

private fun DrawScope.drawSteamerStage(f: MochiFrame) {
    val t = f.t
    val cam = f.cam
    val p = f.p
    val base = cam.p(0f, 0f, 0f)
    val top = cam.p(0f, STEAMER_H, 0f)
    val rx = STEAMER_R
    val ry = max(cam.ry(rx), 3f)

    // Пароварка вздрагивает от плюха
    val bounce = damped(phase(t, 2.72f, 3.4f), 1.2f, 4.8f) * 0.06f

    drawGroundShadow(f, 0f, 0f, 0f, rx * 1.08f, 0.16f)

    scale(1f + bounce, 1f - bounce, pivot = Offset(base.x, base.y + ry)) {
        // Корпус виден, пока камера не смотрит строго сверху
        if (cam.cosP > 0.02f) {
            val body = Path().apply {
                moveTo(top.x - rx, top.y)
                lineTo(base.x - rx, base.y)
                cubicTo(base.x - rx, base.y + ry * 1.33f, base.x + rx, base.y + ry * 1.33f, base.x + rx, base.y)
                lineTo(top.x + rx, top.y)
                close()
            }
            drawPath(body, p.bamboo)
            val bandY = lerp(base.y, top.y, 0.45f)
            val band = Path().apply {
                moveTo(base.x - rx, bandY)
                cubicTo(base.x - rx, bandY + ry * 1.33f, base.x + rx, bandY + ry * 1.33f, base.x + rx, bandY)
            }
            drawPath(band, p.bambooDark, style = Stroke(width = 7f, cap = StrokeCap.Round))
            ink(f, body)
        }

        // Обод и бамбуковое дно
        val outer = Rect(top.x - rx, top.y - ry, top.x + rx, top.y + ry)
        val innerRx = rx * 0.86f
        val innerRy = ry * 0.86f
        val inner = Rect(top.x - innerRx, top.y - innerRy, top.x + innerRx, top.y + innerRy)
        fillOval(p.bambooDark, outer)
        fillOval(p.bambooInner, inner)
        for (k in -2..2) {
            val frac = k * 0.34f
            val y = top.y + frac * innerRy
            val half = innerRx * sqrt(1f - frac * frac)
            drawLine(
                p.bambooDark.copy(alpha = 0.45f * cam.sinP),
                Offset(top.x - half * 0.9f, y),
                Offset(top.x + half * 0.9f, y),
                strokeWidth = 2.6f,
                cap = StrokeCap.Round
            )
        }
        inkOval(f, outer)
        inkOval(f, inner, width = 2.2f, alpha = 0.6f)

        // Содержимое видно только через горловину (или выше обода) — честная глубина
        val clip = Path().apply {
            moveTo(top.x - 500f, top.y - 700f)
            lineTo(top.x + 500f, top.y - 700f)
            lineTo(top.x + 500f, top.y)
            lineTo(top.x + innerRx, top.y)
            cubicTo(
                top.x + innerRx, top.y + innerRy * 1.33f,
                top.x - innerRx, top.y + innerRy * 1.33f,
                top.x - innerRx, top.y
            )
            lineTo(top.x - 500f, top.y)
            close()
        }
        clipPath(clip) { drawSteamerContents(f, innerRx) }
    }

    drawIngredients(f)
    drawSteamWisps(f, top)
}

private fun DrawScope.drawSteamerContents(f: MochiFrame, innerRx: Float) {
    val t = f.t
    val cam = f.cam
    val p = f.p
    val floorY = 8f

    // Лужица теста -> на пару набухает в пухлый глянцевый комок
    val poolT = easeOut(phase(t, 2.72f, 3.0f))
    if (poolT > 0f) {
        val wobble = damped(phase(t, 2.72f, 3.5f), 1.5f, 4f) * 0.12f
        val puff = easeInOut(phase(t, 3.4f, 4.5f))
        val rx = lerp(innerRx * 0.2f, innerRx * 0.82f, poolT) * lerp(1f, 0.8f, puff) * (1f + wobble)
        val dome = lerp(4f, 34f, puff)
        val breath = sin(t * 7f) * 0.025f * puff
        drawLump(f, cam.p(0f, floorY, 0f), rx, dome, (1f + breath) * f.squishX, (1f - breath) * f.squishY)
    }

    // Капля: рождается из спирали, висит, вытягивается и падает
    if (t in 1.55f..2.72f) {
        val r = 17f * easeOutBack(phase(t, 1.55f, 2.1f))
        val hang = damped(phase(t, 2.1f, 2.5f), 1.5f, 4f) * 0.18f
        val fall = easeIn(phase(t, 2.38f, 2.72f))
        val y = lerp(108f, floorY + 6f, fall)
        val stretch = 1f + phase(t, 2.2f, 2.38f) * 0.25f + fall * 0.35f
        val widthK = (1f - fall * 0.22f) * (1f + hang)
        val c = cam.p(0f, y, 0f)
        val drop = teardrop(c, r, stretch * (1f - hang * 0.6f), widthK)
        drawPath(drop, p.dough)
        ink(f, drop)
        drawCircle(p.flour, r * 0.22f, Offset(c.x - r * 0.35f, c.y - r * 0.1f))
    }

    // Корона брызг и разлетающиеся капли (покадрово)
    val sp = phase(stepped(t), 2.72f, 3.14f)
    if (sp > 0f && sp < 1f) {
        val c = cam.p(0f, floorY + 2f, 0f)
        val crownR = lerp(18f, 40f, easeOut(sp))
        val crownRy = max(cam.ry(crownR), 4f)
        val spikeH = 44f * sin(sp * PI.toFloat()) * cam.cosP + 4f
        val alpha = 1f - phase(sp, 0.7f, 1f)

        val crown = Path().apply {
            moveTo(c.x - crownR, c.y)
            for (k in 1..9) {
                val x = c.x - crownR + 2f * crownR * k / 10f
                val tipK = if (k % 2 == 1) 0.75f + 0.25f * sin(k * 1.7f) else 0.22f
                lineTo(x, c.y - spikeH * tipK)
            }
            lineTo(c.x + crownR, c.y)
            cubicTo(c.x + crownR, c.y + crownRy * 1.33f, c.x - crownR, c.y + crownRy * 1.33f, c.x - crownR, c.y)
            close()
        }
        drawPath(crown, p.dough.copy(alpha = alpha))
        ink(f, crown, alpha = alpha)

        val dirs = floatArrayOf(-1f, -0.6f, -0.2f, 0.25f, 0.65f, 1f)
        dirs.forEachIndexed { i, dir ->
            val height = 74f * (0.8f + 0.2f * sin(i * 2.3f))
            val pos = Offset(
                c.x + dir * crownR * 1.7f * sp,
                c.y - sin(sp * PI.toFloat()) * height * cam.cosP
            )
            val r = lerp(6f, 2.5f, sp)
            drawCircle(p.dough.copy(alpha = alpha), r, pos)
            inkCircle(f, pos, r, width = 2f, alpha = alpha)
        }
    }
}

private fun DrawScope.drawIngredients(f: MochiFrame) {
    val t = f.t
    val cam = f.cam
    val p = f.p
    val mix = cam.p(0f, 108f, 0f)

    // Клубы рисовой муки
    val fl = phase(t, 0.15f, 1.35f)
    if (fl > 0f && fl < 1f) {
        val pos = cam.p(lerp(-96f, -6f, easeOut(fl)), lerp(232f, 108f, easeIn(fl)), 0f)
        val shrink = 1f - phase(fl, 0.75f, 1f)
        val bob = if (f.frame12 % 2 == 0) 1f else 0.88f
        drawCloud(
            f,
            listOf(
                Puff(pos, 17f * shrink * bob),
                Puff(pos + Offset(-15f, -9f), 12f * shrink),
                Puff(pos + Offset(13f, -13f), 10f * shrink * (2f - bob)),
                Puff(pos + Offset(-4f, -23f), 8f * shrink)
            )
        )
    }

    // Кристаллы сахара кувыркаются покадрово
    val sg = phase(t, 0.3f, 1.4f)
    if (sg > 0f && sg < 1f) {
        val shrink = 1f - phase(sg, 0.8f, 1f)
        val offsets = listOf(-14f to -6f, 0f to 6f, 13f to -2f, -6f to -18f, 9f to -16f, 2f to -30f)
        offsets.forEachIndexed { i, (ox, oy) ->
            val pos = cam.p(lerp(14f, 0f, sg) + ox * (1f - sg * 0.6f), lerp(244f, 110f, easeIn(sg)) - oy, 0f)
            val angle = ((f.frame12 * 30 + i * 40) % 360).toFloat()
            rotate(angle, pivot = pos) { drawDiamond(f, pos, 4.4f * shrink) }
        }
    }

    // Струя воды льётся из-за кадра справа
    val wt = phase(t, 0.45f, 1.5f)
    if (wt > 0f && wt < 1f) {
        val head = easeIn(phase(wt, 0f, 0.4f))
        val tail = easeIn(phase(wt, 0.6f, 1f))
        if (head - tail > 0.01f) {
            val stream = Path()
            for (s in 0..14) {
                val u = lerp(tail, head, s / 14f)
                val wx = quadBezier(150f, 118f, 6f, u)
                val wy = quadBezier(250f, 160f, 110f, u)
                val jitter = sin(s * 0.8f + f.frame12 * 1.3f) * 1.6f
                val pt = cam.p(wx + jitter, wy, 0f)
                if (s == 0) stream.moveTo(pt.x, pt.y) else stream.lineTo(pt.x, pt.y)
            }
            translate(f.boil.x, f.boil.y) {
                drawPath(stream, p.ink, style = Stroke(13f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            drawPath(stream, p.water, style = Stroke(9.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            translate(-1.6f, 0f) {
                drawPath(stream, p.waterLight, style = Stroke(3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }

    // Покадровая спираль: мука + вода + сахар сплетаются в каплю теста
    val sw = phase(t, 1.15f, 2.1f)
    if (sw > 0f && sw < 1f) {
        val rot = stepped(t) * 600f
        val radius = lerp(44f, 8f, easeIn(sw))
        val alpha = 1f - phase(sw, 0.65f, 1f)
        val colors = listOf(p.flour, p.water, p.dough)
        withAlphaLayer(alpha) {
            colors.forEachIndexed { k, color ->
                val arm = Path()
                for (s in 0..10) {
                    val frac = s / 10f
                    val ang = (rot + k * 120f + frac * 200f) * PI.toFloat() / 180f
                    val rr = radius * (1f - frac * 0.85f)
                    val pt = Offset(mix.x + cos(ang) * rr, mix.y + sin(ang) * rr * 0.55f)
                    if (s == 0) arm.moveTo(pt.x, pt.y) else arm.lineTo(pt.x, pt.y)
                }
                translate(f.boil.x, f.boil.y) {
                    drawPath(arm, p.ink, style = Stroke(12f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                drawPath(arm, color, style = Stroke(8.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

private fun DrawScope.drawSteamWisps(f: MochiFrame, top: Offset) {
    val t = f.t
    if (t < 3.25f || t > 4.9f) return
    val st = stepped(t)
    val env = phase(t, 3.25f, 3.6f) * (1f - phase(t, 4.55f, 4.9f))
    val puffs = ArrayList<Puff>(8)
    for (k in 0 until 8) {
        val spawn = 3.25f + k * 0.17f
        val life = phase(st, spawn, spawn + 0.9f)
        if (life <= 0f || life >= 1f) continue
        val rise = life * 70f
        val sway = sin(life * 6f + k) * 6f
        val c = Offset(top.x + WISP_X[k] + sway, top.y - 6f - rise * (0.4f + 0.6f * f.cam.cosP))
        val r = lerp(5f, 15f, life) * (1f - phase(life, 0.75f, 1f) * 0.6f)
        puffs.add(Puff(c, r))
    }
    withAlphaLayer(env) { drawCloud(f, puffs) }
}

/** Пар разрастается из пароварки на весь экран, затем оседает крахмалом на стол. */
private fun DrawScope.drawSteamCover(f: MochiFrame) {
    val t = f.t
    if (t < 4.45f || t > 6.25f) return
    val cam = f.cam
    val mouth = cam.p(0f, STEAMER_H, 0f)
    val st = stepped(t)
    val settle = phase(t, STEAM_COVER, 6.2f)
    val alpha = 1f - easeIn(settle)

    val puffs = STEAM_GRID.mapIndexed { i, g ->
        val target = Offset(cam.cx + g.x, cam.cy + g.y)
        val delay = (target - mouth).getDistance() / 200f * 0.23f
        val grow = easeOut(phase(st, 4.5f + delay, 5.05f + delay))
        val wob = if ((f.frame12 + i) % 2 == 0) 1f else 0.95f
        val c = lerpOffset(mouth, target, grow) + Offset(0f, settle * 14f)
        Puff(c, 70f * grow * wob * (1f - settle * 0.7f))
    }
    withAlphaLayer(alpha) { drawCloud(f, puffs) }
}

// ─────────────────────────────────────────────────────────────────────────────
// СЦЕНЫ 3–5: шлепок комка -> колбаска -> нарезка -> скалка -> начинка ->
// подлёт, лепестковая сборка, доска, приземление и уютный финал.
// ─────────────────────────────────────────────────────────────────────────────

private fun DrawScope.drawDoughStage(f: MochiFrame) {
    val t = f.t
    when {
        t < 7.25f -> drawFallingLump(f)
        t < 8.05f -> drawDoughLog(f)
        t < 8.3f -> drawDoughPieces(f)
        else -> {
            drawServingBoard(f)
            drawFillingBowl(f)
            drawWrappersAndFilling(f)
            drawRollingPin(f)
        }
    }
}

private fun DrawScope.drawFallingLump(f: MochiFrame) {
    val t = f.t
    val cam = f.cam
    val fall = easeIn(phase(t, 6.2f, 6.62f))
    val y = lerp(240f, 0f, fall)
    val impact = phase(t, 6.62f, 7.25f)
    val squash = damped(impact, 1.6f, 4.2f) * 0.32f

    drawGroundShadow(f, 0f, 0f, DOUGH_Z, LUMP_R * lerp(0.45f, 1.05f, fall), 0.04f + 0.14f * fall)
    if (impact > 0f) drawImpactDust(f, cam.p(0f, 0f, DOUGH_Z))

    val d = cam.depth(y)
    drawLump(
        f,
        cam.p(0f, y, DOUGH_Z),
        LUMP_R * d,
        LUMP_R,
        (1f + squash) * f.squishX,
        (1f - squash) * f.squishY
    )
}

private fun DrawScope.drawImpactDust(f: MochiFrame, center: Offset) {
    val dustT = phase(stepped(f.t), 6.62f, 7.12f)
    if (dustT <= 0f || dustT >= 1f) return
    val ring = lerp(LUMP_R * 0.9f, LUMP_R * 2.1f, easeOut(dustT))
    val ringY = max(f.cam.ry(ring), ring * 0.2f)
    val r = lerp(14f, 4f, dustT)
    val wob = if (f.frame12 % 2 == 0) 6f else -6f
    val puffs = (0 until 8).map { i ->
        val a = (i * 45f + wob) * PI.toFloat() / 180f
        Puff(Offset(center.x + cos(a) * ring, center.y + sin(a) * ringY), r)
    }
    withAlphaLayer(1f - dustT) { drawCloud(f, puffs) }
}

private fun DrawScope.drawDoughLog(f: MochiFrame) {
    val t = f.t
    val p = f.p
    val c = f.cam.p(0f, 0f, DOUGH_Z)
    val st = easeInOut(phase(stepped(t), 7.25f, 7.75f))
    val halfW = lerp(LUMP_R, 118f, st)
    val halfH = lerp(LUMP_R, 30f, st)
    val rect = Rect(c.x - halfW, c.y - halfH, c.x + halfW, c.y + halfH)
    val corner = CornerRadius(halfH, halfH)

    drawGroundShadow(f, 0f, 0f, DOUGH_Z + 3f, halfW, 0.12f)
    scale(f.squishX, f.squishY, pivot = c) {
        drawRoundRect(p.doughShade, rect.topLeft + Offset(0f, 3f), rect.size, corner)
        drawRoundRect(p.dough, rect.topLeft, rect.size, corner)
        translate(f.boil.x, f.boil.y) {
            drawRoundRect(p.ink, rect.topLeft, rect.size, corner, style = Stroke(INK_W))
        }
        drawOval(p.flour, Offset(c.x - halfW * 0.6f, c.y - halfH * 0.6f), Size(halfW * 0.4f, halfH * 0.32f))

        // Два рубящих удара ножом: вспышка разреза, потом тонкий шов
        listOf(-42f to 7.8f, 42f to 7.95f).forEach { (x, chopAt) ->
            if (t >= chopAt) {
                val flash = t < chopAt + 0.17f
                val lx = c.x + x
                drawLine(
                    p.ink.copy(alpha = if (flash) 0.95f else 0.5f),
                    Offset(lx, c.y - halfH - if (flash) 14f else -3f),
                    Offset(lx, c.y + halfH + if (flash) 14f else -3f),
                    strokeWidth = if (flash) 4f else 2.4f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

private fun DrawScope.drawDoughPieces(f: MochiFrame) {
    val sp = easeOut(phase(stepped(f.t), 8.05f, 8.3f))
    WRAP_X.forEach { x ->
        val px = lerp(x * 0.7f, x, sp)
        drawGroundShadow(f, px, 0f, DOUGH_Z + 3f, PIECE_R, 0.12f)
        drawLump(f, f.cam.p(px, 0f, DOUGH_Z), PIECE_R, 26f, f.squishX, f.squishY)
    }
}

private fun rollingPinX(t: Float) = lerp(-215f, 215f, easeInOut(phase(t, 8.3f, 8.95f)))

private fun DrawScope.drawRollingPin(f: MochiFrame) {
    val t = f.t
    if (t < 8.3f || t > 8.95f) return
    val p = f.p
    val x = rollingPinX(t)
    val c = f.cam.p(x, 0f, DOUGH_Z)

    drawRoundRect(p.ink.copy(alpha = 0.14f), Offset(c.x - 8f, c.y - 76f), Size(26f, 156f), CornerRadius(12f))
    // Ручки
    listOf(-1f, 1f).forEach { side ->
        val hy = c.y + side * 82f
        drawRoundRect(p.woodBoardDark, Offset(c.x - 6f, hy - 12f), Size(12f, 24f), CornerRadius(6f))
        translate(f.boil.x, f.boil.y) {
            drawRoundRect(p.ink, Offset(c.x - 6f, hy - 12f), Size(12f, 24f), CornerRadius(6f), style = Stroke(2.4f))
        }
    }
    // Валик + полоски, бегущие при прокатке
    val body = Rect(c.x - 12f, c.y - 70f, c.x + 12f, c.y + 70f)
    drawRoundRect(p.woodBoard, body.topLeft, body.size, CornerRadius(11f))
    val shift = (x * 0.9f).mod(28f)
    var sy = body.top + shift
    while (sy < body.bottom - 4f) {
        drawLine(p.woodBoardDark.copy(alpha = 0.6f), Offset(body.left + 3f, sy), Offset(body.right - 3f, sy), strokeWidth = 2f)
        sy += 28f
    }
    translate(f.boil.x, f.boil.y) {
        drawRoundRect(p.ink, body.topLeft, body.size, CornerRadius(11f), style = Stroke(INK_W))
    }
}

private fun bowlX(t: Float) =
    lerp(250f, 0f, easeOutBack(phase(t, 9.0f, 9.5f))) + 280f * easeIn(phase(t, 11.0f, 11.5f))

private fun DrawScope.drawFillingBowl(f: MochiFrame) {
    val t = f.t
    if (t < 9.0f || t > 11.55f) return
    val p = f.p
    val bx = bowlX(t)
    val c = f.cam.p(bx, 0f, BOWL_Z)
    var wob = 0f
    BALL_LAUNCH.forEach { wob += damped(phase(t, it, it + 0.35f), 1.2f, 5f) * 0.07f }

    drawCircle(p.ink.copy(alpha = 0.15f), 37f, c + Offset(4f, 5f))
    scale(1f + wob, 1f - wob, pivot = c) {
        drawCircle(p.ceramic, 36f, c)
        drawCircle(p.ceramicRim, 31f, c, style = Stroke(4f))
        drawCircle(p.doughShade.copy(alpha = 0.6f), 26f, c)
        inkCircle(f, c, 36f)
        BOWL_SLOTS.forEachIndexed { i, slot ->
            if (t < BALL_LAUNCH[i]) drawAnkoBall(f, c + slot, 11.5f, 0f)
        }
    }
}

private fun DrawScope.drawWrappersAndFilling(f: MochiFrame) {
    val t = f.t
    val cam = f.cam
    val serve = MochiTimeline.SERVE_START
    val pinX = rollingPinX(t)
    val boardReady = t >= 13.25f

    for (i in WRAP_X.indices) {
        val x = WRAP_X[i]

        // Скалка прокатывает кусочек -> тонкая лепёшка
        val rollP = if (t < 8.95f) phase(pinX, x - 36f, x + 36f) else 1f

        // Подлёт, перенос в центр сцены и падение на доску
        val lift = easeOut(phase(t, serve + 0.06f * i, serve + 0.7f + 0.06f * i))
        val fall = easeIn(phase(t, 13.4f + 0.05f * i, 13.7f + 0.05f * i))
        val y = if (fall > 0f) lerp(LIFT_Y, BOARD_TOP, fall) else LIFT_Y * lift
        val z = lerp(DOUGH_Z, 0f, easeInOut(phase(t, serve, serve + 1.0f)))
        val wrap = easeInOut(phase(t, 12.5f + 0.08f * i, 13.3f + 0.08f * i))

        // Шлепок шарика: лепёшка расходится кругами
        val landAt = BALL_LAUNCH[i] + BALL_FLIGHT
        val land = phase(t, landAt, landAt + 0.45f)
        val ripple = damped(land, 1.4f, 5f)

        // Приземление на доску и «дыхание» готовых моти
        val bounce = damped(phase(t, 13.7f + 0.05f * i, 14.5f + 0.05f * i), 1.3f, 4.2f)
        val breath = if (t > 14.5f) sin((t - 14.5f) * 3.2f + i) * 0.018f else 0f
        var sx = (1f + bounce * 0.22f + breath) * f.squishX
        var sy = (1f - bounce * 0.2f - breath) * f.squishY
        if (fall > 0f && fall < 1f) {
            sx *= lerp(1f, 0.9f, fall)
            sy *= lerp(1f, 1.12f, fall)
        }

        val groundY = if (boardReady) BOARD_TOP else 0f
        val height = (y - groundY).coerceAtLeast(0f)
        val shadowR = WRAP_R * (1f - height / 200f)
        drawGroundShadow(f, x, groundY, z, shadowR, 0.16f * (1f - height / 160f))

        if (rollP <= 0.001f) {
            drawLump(f, cam.p(x, 0f, DOUGH_Z), PIECE_R, 26f, f.squishX, f.squishY)
        } else {
            val radius = lerp(PIECE_R, WRAP_R, easeOutBack(rollP)) * (1f + ripple * 0.07f)
            val face = easeOutBack(phase(t, 14.0f + 0.12f * i, 14.3f + 0.12f * i))
            drawWrapper(
                f = f,
                x = x, y = y, z = z,
                radius = radius,
                wrap = wrap,
                hasBall = t >= landAt,
                ballSquash = damped(land, 1.5f, 5f) * 0.3f,
                sx = sx, sy = sy,
                face = face,
                index = i
            )
        }

        if (t >= BALL_LAUNCH[i] && t < landAt) drawFlyingBall(f, i)
    }
}

private fun DrawScope.drawFlyingBall(f: MochiFrame, i: Int) {
    val cam = f.cam
    val fl = phase(f.t, BALL_LAUNCH[i], BALL_LAUNCH[i] + BALL_FLIGHT)
    val slot = BOWL_SLOTS[i]
    val sxw = slot.x
    val szw = BOWL_Z + slot.y
    val ex = WRAP_X[i]
    val ey = BALL_R * 0.6f
    val ez = DOUGH_Z

    fun worldAt(u: Float): Triple<Float, Float, Float> {
        val e = easeInOut(u)
        return Triple(lerp(sxw, ex, e), lerp(10f, ey, e) + 4f * 70f * u * (1f - u), lerp(szw, ez, e))
    }

    val (wx, wy, wz) = worldAt(fl)
    val (nx, ny, nz) = worldAt((fl + 0.03f).coerceAtMost(1f))
    val pos = cam.p(wx, wy, wz)
    val next = cam.p(nx, ny, nz)
    val angle = (atan2((next.y - pos.y).toDouble(), (next.x - pos.x).toDouble()) * 180.0 / PI).toFloat()
    val stretch = 1f + sin(fl * PI.toFloat()) * 0.38f
    val d = cam.depth(wy)
    val r = lerp(11.5f, BALL_R, fl) * d

    drawGroundShadow(f, wx, 0f, wz, BALL_R * (1f - wy / 220f), 0.12f)
    rotate(angle, pivot = pos) {
        scale(stretch, 1f / stretch, pivot = pos) {
            drawAnkoBall(f, pos, r, 0f)
        }
    }
}

/**
 * Лепёшка, которая умеет «расцветать» в моти: wrap 0 — плоский диск, 1 — закрытый купол.
 * Задний лепесток — внутренняя сторона, передний — внешняя, шарик анко между ними.
 */
internal fun DrawScope.drawWrapper(
    f: MochiFrame,
    x: Float, y: Float, z: Float,
    radius: Float,
    wrap: Float,
    hasBall: Boolean,
    ballSquash: Float,
    sx: Float, sy: Float,
    face: Float,
    index: Int
) {
    val cam = f.cam
    val p = f.p
    val d = cam.depth(y)
    val base = cam.p(x, y, z)
    val rx = radius * d * lerp(1f, 0.8f, wrap)
    val ry = max(cam.ry(rx), rx * 0.08f)
    val h = 42f * d * wrap
    val tx = rx * (1f - wrap) * 0.95f
    val lip = 2f * ry * (1f - wrap)
    val shoulder = tx + (rx - tx) * 0.35f
    val pivot = Offset(base.x, base.y + ry * cam.cosP)

    fun petal(lipY: Float) = Path().apply {
        moveTo(base.x - rx, base.y)
        cubicTo(base.x - rx, base.y + ry * 1.33f, base.x + rx, base.y + ry * 1.33f, base.x + rx, base.y)
        cubicTo(base.x + rx, base.y - h * 0.55f, base.x + shoulder, base.y - h, base.x + tx, base.y - h)
        quadraticTo(base.x, lipY, base.x - tx, base.y - h)
        cubicTo(base.x - shoulder, base.y - h, base.x - rx, base.y - h * 0.55f, base.x - rx, base.y)
        close()
    }

    scale(sx, sy, pivot = pivot) {
        val back = petal(base.y - h - lip)
        translate(0f, 1.5f + 3f * cam.cosP) { drawPath(back, p.doughShade) }
        drawPath(back, lerpColor(p.dough, p.doughShade, wrap * 0.8f))
        ink(f, back)

        if (wrap < 0.02f) {
            val ring = Rect(base.x - rx * 0.7f, base.y - ry * 0.7f, base.x + rx * 0.7f, base.y + ry * 0.7f)
            drawOval(p.flour.copy(alpha = 0.7f), ring.topLeft, ring.size, style = Stroke(2.2f))
        }

        if (hasBall && wrap < 0.97f) {
            drawAnkoBall(f, cam.p(x, y + BALL_R * 0.6f * d, z), BALL_R * d, ballSquash)
        }

        if (wrap > 0.001f) {
            val front = petal(base.y - h + lip)
            drawPath(front, p.dough)
            ink(f, front)
            if (wrap > 0.6f) {
                val a = phase(wrap, 0.6f, 1f)
                drawOval(
                    p.flour.copy(alpha = 0.8f * a),
                    Offset(base.x - rx * 0.62f, base.y - h * 0.72f),
                    Size(rx * 0.38f, h * 0.16f)
                )
            }
            if (wrap > 0.85f) {
                // Защип на макушке
                val a = phase(wrap, 0.85f, 1f) * 0.55f
                val apex = Offset(base.x, base.y - h)
                drawLine(p.ink.copy(alpha = a), apex + Offset(-6f, 4f), apex + Offset(0f, 1f), strokeWidth = 2f, cap = StrokeCap.Round)
                drawLine(p.ink.copy(alpha = a), apex + Offset(6f, 4f), apex + Offset(0f, 1f), strokeWidth = 2f, cap = StrokeCap.Round)
            }
        }

        if (face > 0f) drawMochiFace(f, Offset(base.x, base.y - h * 0.36f), face, index)
    }
}

private fun DrawScope.drawMochiFace(f: MochiFrame, center: Offset, pop: Float, index: Int) {
    val p = f.p
    scale(pop, pop, pivot = center) {
        drawCircle(p.sparkle.copy(alpha = 0.32f), 5.5f, center + Offset(-13f, 4f))
        drawCircle(p.sparkle.copy(alpha = 0.32f), 5.5f, center + Offset(13f, 4f))
        // Моргание: раз в ~2.8 c на два кадра, у каждого моти своё
        val blink = ((f.frame12 + index * 11) % 34) < 2
        if (blink) {
            drawLine(p.ink, center + Offset(-10f, 0f), center + Offset(-5f, 0f), strokeWidth = 2f, cap = StrokeCap.Round)
            drawLine(p.ink, center + Offset(5f, 0f), center + Offset(10f, 0f), strokeWidth = 2f, cap = StrokeCap.Round)
        } else {
            drawCircle(p.ink, 2.3f, center + Offset(-7.5f, 0f))
            drawCircle(p.ink, 2.3f, center + Offset(7.5f, 0f))
        }
        val smile = Path().apply {
            moveTo(center.x - 3.5f, center.y + 4f)
            quadraticTo(center.x, center.y + 7.5f, center.x + 3.5f, center.y + 4f)
        }
        drawPath(smile, p.ink, style = Stroke(2f, cap = StrokeCap.Round))
    }
}

private fun boardX(t: Float) = lerp(-440f, 0f, easeOutBack(phase(t, 12.5f, 13.25f)))

internal fun DrawScope.drawServingBoard(f: MochiFrame) {
    val t = f.t
    if (t < 12.5f) return
    val cam = f.cam
    val p = f.p
    val bx = boardX(t)
    val halfW = 130f
    val halfD = 42f

    val topLeft = cam.p(bx - halfW, BOARD_TOP, -halfD)
    val bottomRight = cam.p(bx + halfW, BOARD_TOP, halfD)
    val floorBack = cam.p(bx, 0f, -halfD).y
    val floorFront = cam.p(bx, 0f, halfD).y
    val width = bottomRight.x - topLeft.x

    drawRoundRect(
        p.ink.copy(alpha = 0.12f),
        Offset(topLeft.x + 6f, floorBack + 3f),
        Size(width, floorFront - floorBack + 4f),
        CornerRadius(10f)
    )
    if (floorFront - bottomRight.y > 0.5f) {
        val faceRect = Rect(topLeft.x, bottomRight.y - 6f, bottomRight.x, floorFront)
        drawRoundRect(p.woodBoardDark, faceRect.topLeft, faceRect.size, CornerRadius(8f))
        translate(f.boil.x, f.boil.y) {
            drawRoundRect(p.ink, faceRect.topLeft, faceRect.size, CornerRadius(8f), style = Stroke(INK_W))
        }
    }
    val topSize = Size(width, bottomRight.y - topLeft.y)
    drawRoundRect(p.woodBoard, topLeft, topSize, CornerRadius(10f))
    listOf(0.35f, 0.7f).forEach { k ->
        val gy = lerp(topLeft.y, bottomRight.y, k)
        drawLine(p.woodBoardDark.copy(alpha = 0.5f), Offset(topLeft.x + 14f, gy), Offset(bottomRight.x - 14f, gy), strokeWidth = 2f)
    }
    translate(f.boil.x, f.boil.y) {
        drawRoundRect(p.ink, topLeft, topSize, CornerRadius(10f), style = Stroke(INK_W))
    }
}

private fun DrawScope.drawFinaleSparkles(f: MochiFrame) {
    val t = f.t
    if (t < 14.2f) return
    val a = phase(t, 14.2f, 14.6f)
    val cam = f.cam
    val spots = listOf(
        cam.p(-128f, 66f, 0f) to 9.5f,
        cam.p(124f, 74f, 0f) to 11f,
        cam.p(-42f, 92f, 0f) to 7f,
        cam.p(56f, 98f, 0f) to 8f
    )
    spots.forEachIndexed { i, (pos, r) ->
        val twinkle = if ((f.frame12 + i) % 4 < 2) 1f else 0.6f
        val color = if (i % 2 == 0) f.p.sparkle else f.p.mintLeaf
        drawSparkle(pos, r * twinkle, color.copy(alpha = a))
    }
}

// ─── Примитивы ───────────────────────────────────────────────────────────────

internal data class Puff(val c: Offset, val r: Float)

private fun DrawScope.drawLump(f: MochiFrame, base: Offset, rx: Float, dome: Float, sx: Float, sy: Float) {
    val cam = f.cam
    val p = f.p
    val ry = max(cam.ry(rx), 2f)
    val top = max(dome * cam.cosP, ry)
    val rect = Rect(base.x - rx, base.y - top, base.x + rx, base.y + ry)
    val pivot = Offset(base.x, lerp(rect.center.y, rect.bottom, cam.cosP))
    scale(sx, sy, pivot = pivot) {
        drawOval(p.doughShade, rect.topLeft + Offset(0f, 2.5f), rect.size)
        drawOval(p.dough, rect.topLeft, rect.size)
        inkOval(f, rect)
        drawOval(
            p.flour,
            Offset(base.x - rx * 0.55f, rect.top + rect.height * 0.18f),
            Size(rx * 0.42f, rect.height * 0.16f)
        )
    }
}

private fun DrawScope.drawAnkoBall(f: MochiFrame, c: Offset, r: Float, squash: Float) {
    val p = f.p
    scale(1f + squash, 1f - squash, pivot = Offset(c.x, c.y + r)) {
        drawCircle(p.anko, r, c)
        drawCircle(p.ankoHighlight, r * 0.28f, Offset(c.x - r * 0.34f, c.y - r * 0.32f))
        drawCircle(p.ink.copy(alpha = 0.28f), r * 0.11f, Offset(c.x + r * 0.3f, c.y + r * 0.25f))
        drawCircle(p.ink.copy(alpha = 0.22f), r * 0.09f, Offset(c.x - r * 0.1f, c.y + r * 0.45f))
        inkCircle(f, c, r)
    }
}

/** Облако: сначала общий контур всех клубов, затем заливка — обводка остаётся только снаружи. */
internal fun DrawScope.drawCloud(f: MochiFrame, puffs: List<Puff>) {
    puffs.forEach { if (it.r > 0.5f) drawCircle(f.p.ink.copy(alpha = 0.6f), it.r + 1.7f, it.c + f.boil) }
    puffs.forEach { if (it.r > 0.5f) drawCircle(f.p.flour, it.r, it.c) }
}

private fun DrawScope.drawGroundShadow(f: MochiFrame, x: Float, y: Float, z: Float, r: Float, alpha: Float) {
    if (alpha <= 0.005f || r <= 0.5f) return
    val c = f.cam.p(x, y, z)
    val ry = max(f.cam.ry(r), r * 0.14f)
    drawOval(f.p.ink.copy(alpha = alpha), Offset(c.x - r, c.y - ry), Size(r * 2f, ry * 2f))
}

private fun DrawScope.drawDiamond(f: MochiFrame, c: Offset, r: Float) {
    if (r <= 0.5f) return
    val path = Path().apply {
        moveTo(c.x, c.y - r)
        lineTo(c.x + r, c.y)
        lineTo(c.x, c.y + r)
        lineTo(c.x - r, c.y)
        close()
    }
    drawPath(path, f.p.flour)
    drawPath(path, f.p.ink.copy(alpha = 0.6f), style = Stroke(1.6f))
}

internal fun DrawScope.drawSparkle(c: Offset, r: Float, color: Color) {
    val k = 0.28f
    val path = Path().apply {
        moveTo(c.x, c.y - r)
        lineTo(c.x + r * k, c.y - r * k)
        lineTo(c.x + r, c.y)
        lineTo(c.x + r * k, c.y + r * k)
        lineTo(c.x, c.y + r)
        lineTo(c.x - r * k, c.y + r * k)
        lineTo(c.x - r, c.y)
        lineTo(c.x - r * k, c.y - r * k)
        close()
    }
    drawPath(path, color)
}

private fun teardrop(c: Offset, r: Float, stretch: Float, widthK: Float): Path = Path().apply {
    val w = r * widthK
    val topY = c.y - r * 1.5f * stretch
    moveTo(c.x, topY)
    cubicTo(c.x + w * 0.7f, c.y - r * 0.6f * stretch, c.x + w * 1.05f, c.y + r * 0.75f, c.x, c.y + r)
    cubicTo(c.x - w * 1.05f, c.y + r * 0.75f, c.x - w * 0.7f, c.y - r * 0.6f * stretch, c.x, topY)
    close()
}

internal fun DrawScope.ink(f: MochiFrame, path: Path, width: Float = INK_W, alpha: Float = 1f) {
    translate(f.boil.x, f.boil.y) {
        drawPath(
            path,
            f.p.ink.copy(alpha = alpha),
            style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

private fun DrawScope.inkOval(f: MochiFrame, rect: Rect, width: Float = INK_W, alpha: Float = 1f) {
    drawOval(f.p.ink.copy(alpha = alpha), rect.topLeft + f.boil, rect.size, style = Stroke(width))
}

private fun DrawScope.inkCircle(f: MochiFrame, c: Offset, r: Float, width: Float = INK_W, alpha: Float = 1f) {
    drawCircle(f.p.ink.copy(alpha = alpha), r, c + f.boil, style = Stroke(width))
}

private fun DrawScope.fillOval(color: Color, rect: Rect) = drawOval(color, rect.topLeft, rect.size)

internal val LAYER_PAINT = Paint()

/** Слой с общей прозрачностью — перекрывающиеся клубы не «просвечивают» друг сквозь друга. */
internal inline fun DrawScope.withAlphaLayer(alpha: Float, block: DrawScope.() -> Unit) {
    if (alpha <= 0.005f) return
    if (alpha >= 0.995f) {
        block()
        return
    }
    val bounds = Rect(Offset(size.width * 0.5f - 220f, size.height * 0.5f - 150f), Size(440f, 300f))
    LAYER_PAINT.alpha = alpha
    drawContext.canvas.saveLayer(bounds, LAYER_PAINT)
    block()
    drawContext.canvas.restore()
}

// ─── Бумага и палитра ────────────────────────────────────────────────────────

private data class PaperSpeck(
    val nx: Float,
    val ny: Float,
    val radius: Float,
    val alpha: Float,
    val warm: Boolean
)

private fun DrawScope.drawPaperTexture(specks: List<PaperSpeck>, w: Float, h: Float, p: MochiPalette) {
    val warmPoints = ArrayList<Offset>(specks.size)
    val lightPoints = ArrayList<Offset>(specks.size)
    specks.forEach { s ->
        val pt = Offset(s.nx * w, s.ny * h)
        if (s.warm) warmPoints.add(pt) else lightPoints.add(pt)
    }
    val strokeW = 2.2f * density
    if (warmPoints.isNotEmpty()) {
        drawPoints(
            points = warmPoints,
            pointMode = PointMode.Points,
            color = p.ink.copy(alpha = 0.045f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
    if (lightPoints.isNotEmpty()) {
        drawPoints(
            points = lightPoints,
            pointMode = PointMode.Points,
            color = p.flour.copy(alpha = 0.045f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}

internal data class MochiPalette(
    val bgBase: Color,
    val tableTop: Color,
    val tableGrain: Color,
    val ink: Color,
    val dough: Color,
    val doughShade: Color,
    val flour: Color,
    val water: Color,
    val waterLight: Color,
    val bamboo: Color,
    val bambooDark: Color,
    val bambooInner: Color,
    val woodBoard: Color,
    val woodBoardDark: Color,
    val ceramic: Color,
    val ceramicRim: Color,
    val anko: Color,
    val ankoHighlight: Color,
    val mintLeaf: Color,
    val sparkle: Color
) {
    companion object {
        val CafePastel = MochiPalette(
            bgBase = Color(0xFFFBF3E8),
            tableTop = Color(0xFFE5C49E),
            tableGrain = Color(0xFFD2A97C),
            ink = Color(0xFF47332A),
            dough = Color(0xFFFFFCF7),
            doughShade = Color(0xFFF0E2D2),
            flour = Color(0xFFFFFFFF),
            water = Color(0xFFA9D8E6),
            waterLight = Color(0xFFE0F4FA),
            bamboo = Color(0xFFE1BC84),
            bambooDark = Color(0xFFC69B61),
            bambooInner = Color(0xFFF2DFC0),
            woodBoard = Color(0xFFD59F72),
            woodBoardDark = Color(0xFFB57C50),
            ceramic = Color(0xFFF6EFE6),
            ceramicRim = Color(0xFFD88B7F),
            anko = Color(0xFF6E353B),
            ankoHighlight = Color(0xFFA9686F),
            mintLeaf = Color(0xFF7CB874),
            sparkle = Color(0xFFE88C9E)
        )

        val NothingWarm = MochiPalette(
            bgBase = Color(0xFF1A191B),
            tableTop = Color(0xFF2B2522),
            tableGrain = Color(0xFF3A312C),
            ink = Color(0xFFF2ECE6),
            dough = Color(0xFFFDF9F3),
            doughShade = Color(0xFFE3D7CA),
            flour = Color(0xFFFFFFFF),
            water = Color(0xFF8EC5D6),
            waterLight = Color(0xFFCDE9F2),
            bamboo = Color(0xFF7A634A),
            bambooDark = Color(0xFF5D4A36),
            bambooInner = Color(0xFF473A2D),
            woodBoard = Color(0xFF6B503D),
            woodBoardDark = Color(0xFF4F3A2B),
            ceramic = Color(0xFF343236),
            ceramicRim = Color(0xFFD71921),
            anko = Color(0xFF8F2932),
            ankoHighlight = Color(0xFFD75A63),
            mintLeaf = Color(0xFF75B06D),
            sparkle = Color(0xFFD71921)
        )
    }
}

// ─── Время и кривые ──────────────────────────────────────────────────────────

internal fun phase(t: Float, start: Float, end: Float): Float = ((t - start) / (end - start)).coerceIn(0f, 1f)
internal fun stepped(t: Float, fps: Float = 12f): Float = floor(t * fps) / fps
internal fun damped(x: Float, cycles: Float = 1.5f, decay: Float = 4.5f): Float =
    if (x <= 0f || x >= 1f) 0f else sin(x * cycles * 2f * PI.toFloat()) * exp(-x * decay)

internal fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
internal fun lerpOffset(a: Offset, b: Offset, t: Float) = Offset(lerp(a.x, b.x, t), lerp(a.y, b.y, t))
internal fun quadBezier(a: Float, ctrl: Float, b: Float, u: Float): Float =
    (1f - u) * (1f - u) * a + 2f * (1f - u) * u * ctrl + u * u * b

internal fun easeIn(t: Float): Float = t * t
internal fun easeOut(t: Float): Float = 1f - (1f - t) * (1f - t)
internal fun easeInOut(t: Float): Float =
    if (t < 0.5f) 2f * t * t else 1f - (-2f * t + 2f) * (-2f * t + 2f) / 2f

internal fun easeOutBack(t: Float): Float {
    val c1 = 1.70158f
    val c3 = c1 + 1f
    val x = t - 1f
    return 1f + c3 * x * x * x + c1 * x * x
}
