package com.openjarvis.vision

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.cos
import kotlin.math.sin

/**
 * Offline, template-based school-sketch renderer.
 * It is not free-form AI image generation; it creates simple local illustrations.
 */
object SimpleSketchGenerator {
    enum class Topic { COUNTERCULTURE, PEACE, ENVIRONMENT, SCIENCE, SCHOOL, GENERAL }

    fun classifyPrompt(prompt: String): Topic {
        val normalized = prompt.lowercase()
            .replace('á', 'a').replace('é', 'e').replace('í', 'i')
            .replace('ó', 'o').replace('ú', 'u')
        return when {
            listOf("contracultura", "counterculture", "hippie", "protesta", "libertad cultural")
                .any(normalized::contains) -> Topic.COUNTERCULTURE
            listOf("paz", "peace", "no violencia").any(normalized::contains) -> Topic.PEACE
            listOf("medio ambiente", "naturaleza", "ecologia", "contaminacion", "planeta")
                .any(normalized::contains) -> Topic.ENVIRONMENT
            listOf("ciencia", "laboratorio", "quimica", "experimento").any(normalized::contains) ->
                Topic.SCIENCE
            listOf("escuela", "educacion", "libro", "estudio").any(normalized::contains) ->
                Topic.SCHOOL
            else -> Topic.GENERAL
        }
    }

    fun generate(prompt: String, size: Int = 1024): Bitmap {
        require(size in 256..2048) { "Image size must be between 256 and 2048 pixels" }
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        canvas.save()
        canvas.scale(size / 1024f, size / 1024f)

        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(35, 35, 35)
            style = Paint.Style.STROKE
            strokeWidth = 8f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(35, 35, 35)
            textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.create(
                android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD
            )
        }

        when (classifyPrompt(prompt)) {
            Topic.COUNTERCULTURE -> drawCounterculture(canvas, line, text)
            Topic.PEACE -> drawPeace(canvas, line, text)
            Topic.ENVIRONMENT -> drawEnvironment(canvas, line, text)
            Topic.SCIENCE -> drawScience(canvas, line, text)
            Topic.SCHOOL -> drawSchool(canvas, line, text)
            Topic.GENERAL -> drawGeneral(canvas, line, text)
        }
        canvas.restore()
        return bitmap
    }

    private fun drawCounterculture(c: Canvas, p: Paint, text: Paint) {
        drawSun(c, p, 870f, 145f)
        drawFlower(c, p, 150f, 230f)
        drawSign(c, p, text, 165f, 245f, 330f, 390f, "PAZ")
        drawSign(c, p, text, 415f, 225f, 625f, 385f, "LIBERTAD")
        drawSign(c, p, text, 700f, 245f, 860f, 390f, "CAMBIO")
        drawGround(c, p)
        drawPerson(c, p, 300f, 585f, leftArmUp = true)
        drawPerson(c, p, 510f, 585f, leftArmUp = false)
        drawPerson(c, p, 725f, 585f, leftArmUp = true)
        drawPeaceSymbol(c, p, 510f, 820f, 55f)
        text.textSize = 30f
        c.drawText("CONTRACULTURA", 512f, 965f, text)
    }

    private fun drawPeace(c: Canvas, p: Paint, text: Paint) {
        drawSun(c, p, 840f, 150f)
        drawPeaceSymbol(c, p, 512f, 470f, 190f)
        drawDove(c, p, 250f, 330f)
        drawDove(c, p, 770f, 330f)
        drawGround(c, p)
        text.textSize = 54f
        c.drawText("PAZ Y NO VIOLENCIA", 512f, 850f, text)
    }

    private fun drawEnvironment(c: Canvas, p: Paint, text: Paint) {
        drawSun(c, p, 850f, 150f)
        drawGround(c, p)
        c.drawRect(260f, 560f, 320f, 830f, p)
        c.drawCircle(290f, 470f, 125f, p)
        c.drawCircle(210f, 520f, 80f, p)
        c.drawCircle(365f, 520f, 80f, p)
        c.drawCircle(680f, 690f, 135f, p)
        c.drawArc(RectF(545f, 555f, 815f, 825f), 20f, 145f, false, p)
        c.drawArc(RectF(545f, 555f, 815f, 825f), 200f, 120f, false, p)
        c.drawLine(680f, 560f, 680f, 440f, p)
        c.drawOval(RectF(600f, 420f, 680f, 475f), p)
        c.drawOval(RectF(680f, 390f, 760f, 450f), p)
        text.textSize = 48f
        c.drawText("CUIDEMOS EL PLANETA", 512f, 950f, text)
    }

    private fun drawScience(c: Canvas, p: Paint, text: Paint) {
        drawSun(c, p, 850f, 150f)
        val flask = Path().apply {
            moveTo(430f, 300f); lineTo(590f, 300f)
            moveTo(545f, 300f); lineTo(545f, 480f)
            lineTo(710f, 790f); quadTo(730f, 850f, 665f, 850f)
            lineTo(355f, 850f); quadTo(290f, 850f, 315f, 790f)
            lineTo(475f, 480f); lineTo(475f, 300f)
        }
        c.drawPath(flask, p)
        c.drawLine(350f, 720f, 675f, 720f, p)
        c.drawCircle(450f, 680f, 22f, p)
        c.drawCircle(560f, 650f, 16f, p)
        c.drawCircle(510f, 770f, 18f, p)
        c.drawOval(RectF(150f, 390f, 370f, 560f), p)
        c.save()
        c.rotate(60f, 260f, 475f)
        c.drawOval(RectF(150f, 390f, 370f, 560f), p)
        c.restore()
        c.drawCircle(260f, 475f, 18f, p)
        text.textSize = 52f
        c.drawText("CIENCIA", 512f, 950f, text)
    }

    private fun drawSchool(c: Canvas, p: Paint, text: Paint) {
        drawSun(c, p, 850f, 150f)
        drawGround(c, p)
        c.drawRect(220f, 450f, 800f, 820f, p)
        c.drawLine(220f, 530f, 800f, 530f, p)
        c.drawRect(300f, 600f, 440f, 720f, p)
        c.drawRect(580f, 600f, 720f, 720f, p)
        c.drawRect(450f, 680f, 570f, 820f, p)
        val roof = Path().apply {
            moveTo(510f, 340f); lineTo(340f, 460f); lineTo(680f, 460f); close()
        }
        c.drawPath(roof, p)
        text.textSize = 48f
        c.drawText("APRENDER", 512f, 940f, text)
    }

    private fun drawGeneral(c: Canvas, p: Paint, text: Paint) {
        drawSun(c, p, 850f, 150f)
        c.drawCircle(512f, 470f, 170f, p)
        c.drawLine(512f, 640f, 512f, 790f, p)
        c.drawLine(390f, 790f, 634f, 790f, p)
        c.drawLine(430f, 535f, 475f, 535f, p)
        c.drawLine(550f, 535f, 595f, 535f, p)
        c.drawArc(RectF(430f, 540f, 595f, 650f), 20f, 140f, false, p)
        text.textSize = 42f
        c.drawText("DIBUJO SENCILLO", 512f, 920f, text)
    }

    private fun drawPerson(c: Canvas, p: Paint, x: Float, y: Float, leftArmUp: Boolean) {
        c.drawCircle(x, y - 150f, 48f, p)
        c.drawLine(x, y - 102f, x, y + 65f, p)
        c.drawLine(x, y + 65f, x - 70f, y + 175f, p)
        c.drawLine(x, y + 65f, x + 70f, y + 175f, p)
        if (leftArmUp) {
            c.drawLine(x, y - 55f, x - 95f, y - 190f, p)
            c.drawLine(x, y - 55f, x + 105f, y + 5f, p)
        } else {
            c.drawLine(x, y - 55f, x - 105f, y + 5f, p)
            c.drawLine(x, y - 55f, x + 95f, y - 190f, p)
        }
    }

    private fun drawSign(c: Canvas, p: Paint, text: Paint, left: Float, top: Float,
                        right: Float, bottom: Float, label: String) {
        c.drawRect(left, top, right, bottom, p)
        text.textSize = if (label.length > 7) 34f else 48f
        c.drawText(label, (left + right) / 2f, (top + bottom) / 2f + 16f, text)
    }

    private fun drawPeaceSymbol(c: Canvas, p: Paint, x: Float, y: Float, radius: Float) {
        c.drawCircle(x, y, radius, p)
        c.drawLine(x, y - radius, x, y + radius, p)
        c.drawLine(x, y, x - radius * 0.72f, y + radius * 0.72f, p)
        c.drawLine(x, y, x + radius * 0.72f, y + radius * 0.72f, p)
    }

    private fun drawFlower(c: Canvas, p: Paint, x: Float, y: Float) {
        c.drawLine(x, y + 55f, x, y + 230f, p)
        c.drawOval(RectF(x - 65f, y - 20f, x - 5f, y + 45f), p)
        c.drawOval(RectF(x + 5f, y - 20f, x + 65f, y + 45f), p)
        c.drawOval(RectF(x - 30f, y - 65f, x + 30f, y - 5f), p)
        c.drawOval(RectF(x - 30f, y + 25f, x + 30f, y + 85f), p)
        c.drawCircle(x, y + 10f, 22f, p)
        c.drawOval(RectF(x, y + 110f, x + 90f, y + 165f), p)
    }

    private fun drawSun(c: Canvas, p: Paint, x: Float, y: Float) {
        c.drawCircle(x, y, 55f, p)
        for (angle in 0..315 step 45) {
            val rad = Math.toRadians(angle.toDouble())
            c.drawLine(
                x + cos(rad).toFloat() * 72f, y + sin(rad).toFloat() * 72f,
                x + cos(rad).toFloat() * 100f, y + sin(rad).toFloat() * 100f, p
            )
        }
    }

    private fun drawDove(c: Canvas, p: Paint, x: Float, y: Float) {
        val path = Path().apply {
            moveTo(x, y); quadTo(x + 80f, y - 80f, x + 160f, y)
            quadTo(x + 100f, y + 50f, x + 45f, y + 30f)
            lineTo(x - 20f, y + 70f); lineTo(x - 5f, y + 20f)
            lineTo(x - 65f, y - 10f); close()
        }
        c.drawPath(path, p)
        c.drawCircle(x + 120f, y - 15f, 5f, p)
    }

    private fun drawGround(c: Canvas, p: Paint) {
        c.drawLine(90f, 845f, 930f, 845f, p)
    }
}
