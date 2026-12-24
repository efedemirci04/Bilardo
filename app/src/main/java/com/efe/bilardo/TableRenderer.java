package com.efe.bilardo;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;

// Masaya ait her şeyi çizer: masa, toplar, nişan çizgileri ve isteka.
// Bilgi yazıları ve mesajlar HudRenderer'da.
public class TableRenderer {

    private final Paint yesilPaint,blackPaint,ballPaint,textPaint, ghostPaint;
    private final Paint woodPaint, cushionPaint;
    private final Paint shadowPaint, highlightPaint;
    private final Paint shaftPaint, buttPaint, tipPaint;
    private final RectF oval;

    public TableRenderer() {
        yesilPaint = new Paint();
        yesilPaint.setColor(Color.rgb(32, 130, 62));
        yesilPaint.setAntiAlias(true);
        blackPaint = new Paint();
        blackPaint.setColor(Color.BLACK);
        blackPaint.setAntiAlias(true);
        ballPaint = new Paint();
        ballPaint.setColor(Color.WHITE);
        ballPaint.setAntiAlias(true);
        textPaint = new Paint();
        textPaint.setColor(Color.BLACK);
        textPaint.setAntiAlias(true);

        woodPaint = new Paint();
        woodPaint.setColor(Color.rgb(105, 60, 30));
        woodPaint.setAntiAlias(true);

        shadowPaint = new Paint();
        shadowPaint.setColor(Color.argb(90, 0, 0, 0));
        shadowPaint.setAntiAlias(true);

        highlightPaint = new Paint();
        highlightPaint.setColor(Color.argb(150, 255, 255, 255));
        highlightPaint.setAntiAlias(true);

        shaftPaint = new Paint();
        shaftPaint.setColor(Color.rgb(225, 190, 140));
        shaftPaint.setAntiAlias(true);
        shaftPaint.setStrokeCap(Paint.Cap.ROUND);

        buttPaint = new Paint();
        buttPaint.setColor(Color.rgb(85, 45, 20));
        buttPaint.setAntiAlias(true);
        buttPaint.setStrokeCap(Paint.Cap.ROUND);

        tipPaint = new Paint();
        tipPaint.setColor(Color.rgb(60, 120, 200));      // tebeşir mavisi
        tipPaint.setAntiAlias(true);
        tipPaint.setStrokeCap(Paint.Cap.ROUND);

        cushionPaint = new Paint();
        cushionPaint.setColor(Color.rgb(22, 100, 46));   // kumaştan biraz koyu, bant ayırt edilsin
        cushionPaint.setAntiAlias(true);

        ghostPaint = new Paint();
        ghostPaint.setColor(Color.WHITE);
        ghostPaint.setAntiAlias(true);
        ghostPaint.setStrokeWidth(3);
        ghostPaint.setStyle(Paint.Style.STROKE);

        oval = new RectF();
    }

    // Top numaraları topa sığsın diye yazı boyu yarıçapa bağlı; masa ölçüleri belli olunca çağrılır
    public void setTextSize(float radius) {
        textPaint.setTextSize(radius);
        textPaint.setTextAlign(Paint.Align.CENTER);
    }

    // Dıştan içe çizilir: her katman bir öncekinin ortasını kapatır, geriye kenarı kalır
    public void drawTable(Canvas canvas, Table table) {
        canvas.drawColor(Color.rgb(28, 32, 38));

        float rail = table.radius * 2.2f;
        canvas.drawRoundRect(table.left - rail, table.top - rail,
                table.right + rail, table.bottom + rail,
                rail * 0.6f, rail * 0.6f, woodPaint);

        float cushion = table.radius * 0.6f;
        canvas.drawRect(table.left - cushion, table.top - cushion,
                table.right + cushion, table.bottom + cushion, cushionPaint);

        canvas.drawRect(table.left, table.top, table.right, table.bottom, yesilPaint);

        for (int i = 0; i < table.pocketX.length; i++){
            canvas.drawCircle(table.pocketX[i], table.pocketY[i], table.pocketRadius, blackPaint);
        }
    }

    public void drawBalls(Canvas canvas, Ball[] balls) {
        // Gölgeler ayrı döngüde: hiçbir gölge komşu topun üstüne düşmesin
        for (Ball b : balls){
            if (b.pocketed) continue;
            float off = b.radius * 0.18f;
            canvas.drawCircle(b.x + off, b.y + off, b.radius, shadowPaint);
        }

        for (Ball b : balls){
            if (b.pocketed) continue;
            ballPaint.setColor(b.color);
            canvas.drawCircle(b.x, b.y, b.radius, ballPaint);

            // Çizgili toplar: renkli topun üstüne ve altına beyaz yay, ortada renkli şerit kalır
            if (b.number > 8) {
                oval.set(b.x - b.radius, b.y - b.radius, b.x + b.radius, b.y + b.radius);
                ballPaint.setColor(Color.WHITE);
                canvas.drawArc(oval, 210, 120, false, ballPaint);
                canvas.drawArc(oval, 30, 120, false, ballPaint);
            }
            if (b.number > 0){
                // drawText taban çizgisine göre yazar; numara dikeyde ortalansın diye kaydırılıyor
                float ascent = textPaint.ascent();
                float descent = textPaint.descent();
                ballPaint.setColor(Color.WHITE);
                canvas.drawCircle(b.x, b.y, b.radius / 2, ballPaint);
                canvas.drawText(String.valueOf(b.number), b.x, b.y - (descent + ascent) / 2, textPaint);
            }

            // Gölge sağ altta olduğu için parlama sol üstte: ışık tek yönden geliyor
            float h = b.radius * 0.35f;
            canvas.drawCircle(b.x - h, b.y - h, b.radius * 0.22f, highlightPaint);
        }
    }

    // Hayalet top: beyazın çarpma anındaki yeri. Oradan iki topun gideceği yönler çizilir
    public void drawAim(Canvas canvas, Ball cue, float touchX, float touchY, AimPredictor aim) {
        if(aim.valid) {
            if(aim.hit != null){
                canvas.drawCircle(aim.gx, aim.gy, cue.radius, ghostPaint);
                canvas.drawLine(cue.x, cue.y, aim.gx, aim.gy, ghostPaint);

                // Hedef çizgisi dot ile kısalır: ince vuruşta hedef top daha az hız alır
                float L = 250;
                canvas.drawLine(aim.hit.x, aim.hit.y,
                        aim.hit.x + aim.tnx * L * aim.dot, aim.hit.y + aim.tny * L * aim.dot, ghostPaint);
                canvas.drawLine(aim.gx, aim.gy,
                        aim.gx + aim.cx * L, aim.gy + aim.cy * L, ghostPaint);
            }
            else{
                canvas.drawLine(cue.x, cue.y, cue.x + aim.nx * 1000, cue.y + aim.ny * 1000, ghostPaint);
            }

        }
        drawCueStick(canvas, cue, touchX, touchY);
    }

    // İsteka çekildikçe geri gider; oyuncu atışın gücünü buradan görür
    void drawCueStick(Canvas canvas, Ball cue, float touchX, float touchY){
        float dx = cue.x - touchX;
        float dy = cue.y - touchY;
        float dist = (float) Math.hypot(dx, dy);
        if (dist < 1) return;

        // Geri yön: atış yönünün tersi
        float bx = -dx / dist;
        float by = -dy / dist;

        float r = cue.radius;
        float gap = r * 0.3f + Math.min(dist, 400) * 0.4f;   // 400'den sonra sabit, isteka fazla uzaklaşmasın
        float L = r * 28;

        float tipX = cue.x + bx * (r + gap);
        float tipY = cue.y + by * (r + gap);

        tipPaint.setStrokeWidth(r * 0.45f);
        shaftPaint.setStrokeWidth(r * 0.5f);
        buttPaint.setStrokeWidth(r * 0.7f);

        // Arkadan öne: kabza, gövde, uç (öndeki arkadakinin üstüne gelsin)
        canvas.drawLine(tipX + bx * L * 0.6f, tipY + by * L * 0.6f,
                tipX + bx * L,        tipY + by * L,        buttPaint);
        canvas.drawLine(tipX + bx * r * 0.8f, tipY + by * r * 0.8f,
                tipX + bx * L * 0.6f, tipY + by * L * 0.6f, shaftPaint);
        canvas.drawLine(tipX,                 tipY,
                tipX + bx * r * 0.8f, tipY + by * r * 0.8f, tipPaint);
    }

    // Faulden sonra yerleştirilen beyaz; bırakılamayacak yerdeyse kırmızımsı görünür
    void drawPlacingCue(Canvas canvas, Ball cue, boolean valid){
        float off = cue.radius * 0.18f;
        canvas.drawCircle(cue.x + off, cue.y + off, cue.radius, shadowPaint);

        ballPaint.setColor(valid ? Color.WHITE : Color.rgb(255, 120, 120));
        canvas.drawCircle(cue.x, cue.y, cue.radius, ballPaint);

        float h = cue.radius * 0.35f;
        canvas.drawCircle(cue.x - h, cue.y - h, cue.radius * 0.22f, highlightPaint);
    }
}
