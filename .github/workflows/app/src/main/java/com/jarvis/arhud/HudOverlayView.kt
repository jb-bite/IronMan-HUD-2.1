package com.jarvis.arhud

import android.content.Context
import android.graphics.*
import android.view.View

class HudOverlayView(context: Context) : View(context) {
    private val cyanPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#00F0FF")
        style = Paint.Style.STROKE
        strokeWidth = 5f
    }
    private val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFB800")
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#00F0FF")
        textSize = 34f
        typeface = Typeface.MONOSPACE
    }
    private var angle = 0f

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f

        // Corner Visor Brackets
        val m = 45f
        val len = 90f
        canvas.drawLine(m, m, m + len, m, cyanPaint)
        canvas.drawLine(m, m, m, m + len, cyanPaint)
        canvas.drawLine(width - m, m, width - m - len, m, cyanPaint)
        canvas.drawLine(width - m, m, width - m, m + len, cyanPaint)
        canvas.drawLine(m, height - m, m + len, height - m, cyanPaint)
        canvas.drawLine(m, height - m, m, height - m - len, cyanPaint)
        canvas.drawLine(width - m, height - m, width - m - len, height - m, cyanPaint)
        canvas.drawLine(width - m, height - m, width - m, height - m - len, cyanPaint)

        // Rotating Targeting Arcs
        val ovalOuter = RectF(cx - 170f, cy - 170f, cx + 170f, cy + 170f)
        val ovalInner = RectF(cx - 115f, cy - 115f, cx + 115f, cy + 115f)
        canvas.drawArc(ovalOuter, angle, 70f, false, cyanPaint)
        canvas.drawArc(ovalOuter, angle + 180f, 70f, false, cyanPaint)
        canvas.drawArc(ovalInner, -angle * 1.5f, 110f, false, goldPaint)

        // Center Crosshair
        canvas.drawCircle(cx, cy, 14f, goldPaint)
        canvas.drawLine(cx - 55f, cy, cx - 22f, cy, cyanPaint)
        canvas.drawLine(cx + 22f, cy, cx + 55f, cy, cyanPaint)
        canvas.drawLine(cx, cy - 55f, cx, cy - 22f, cyanPaint)
        canvas.drawLine(cx, cy + 22f, cx, cy + 55f, cyanPaint)

        // Status Telemetry
        canvas.drawText("MARK LXXXV // ONLINE", m + 15f, m + 45f, textPaint)
        canvas.drawText("TARGET RETICLE LOCKED", cx - 210f, cy + 230f, textPaint)

        angle = (angle + 1.8f) % 360f
        postInvalidateDelayed(16)
    }
}
