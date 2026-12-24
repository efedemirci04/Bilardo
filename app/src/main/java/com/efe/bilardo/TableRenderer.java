package com.efe.bilardo;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;

public class TableRenderer {

    private final Paint yesilPaint,blackPaint,ballPaint,textPaint, ghostPaint;
    private final Paint hudPaint;
    private final Paint msgBgPaint, msgTextPaint;
    private final Paint overlayPaint, bigTextPaint;
    private final RectF oval;
    private final Paint strokeP;

    public TableRenderer() {
        yesilPaint = new Paint();
        yesilPaint.setColor(Color.rgb(30,180,30));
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

        strokeP = new Paint();
        strokeP.setColor(Color.BLACK);
        strokeP.setStrokeWidth(10);

        ghostPaint = new Paint();
        ghostPaint.setColor(Color.WHITE);
        ghostPaint.setAntiAlias(true);
        ghostPaint.setStrokeWidth(3);
        ghostPaint.setStyle(Paint.Style.STROKE);

        hudPaint = new Paint();
        hudPaint.setColor(Color.BLACK);
        hudPaint.setAntiAlias(true);
        hudPaint.setTextSize(40);
        hudPaint.setTextAlign(Paint.Align.CENTER);

        msgBgPaint = new Paint();
        msgBgPaint.setColor(Color.argb(180, 0, 0, 0));    // yarı saydam siyah
        msgBgPaint.setAntiAlias(true);

        msgTextPaint = new Paint();
        msgTextPaint.setColor(Color.WHITE);
        msgTextPaint.setAntiAlias(true);
        msgTextPaint.setTextSize(44);
        msgTextPaint.setTextAlign(Paint.Align.CENTER);

        overlayPaint = new Paint();
        overlayPaint.setColor(Color.argb(170, 0, 0, 0));

        bigTextPaint = new Paint();
        bigTextPaint.setColor(Color.WHITE);
        bigTextPaint.setAntiAlias(true);
        bigTextPaint.setTextSize(90);
        bigTextPaint.setTextAlign(Paint.Align.CENTER);

        oval = new RectF();
    }

    public void setTextSize(float radius) {
        textPaint.setTextSize(radius);
        textPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void drawTable(Canvas canvas, Table table) {
        canvas.drawColor(Color.YELLOW);


        canvas.drawRect(table.left,table.top,table.right,table.bottom,yesilPaint); // Table

        //POCKETS

        for(int i = 0; i < table.pocketX.length; i++){
            canvas.drawCircle(table.pocketX[i],table.pocketY[i],table.pocketRadius,blackPaint);
        }
    }

    public void drawBalls(Canvas canvas, Ball[] balls) {
        for (Ball b : balls){
            if(b.pocketed) continue;
            ballPaint.setColor(b.color);
            canvas.drawCircle(b.x, b.y, b.radius, ballPaint);

            if(b.number > 8) {
                oval.set(b.x - b.radius, b.y - b.radius, b.x + b.radius, b.y + b.radius);
                ballPaint.setColor(Color.WHITE);
                canvas.drawArc(oval, 210, 120, false, ballPaint);
                canvas.drawArc(oval, 30, 120, false, ballPaint);

            }
            if(b.number > 0){
                float ascent = textPaint.ascent();
                float descent = textPaint.descent();

                ballPaint.setColor(Color.WHITE);
                canvas.drawCircle(b.x, b.y, b.radius / 2, ballPaint);
                canvas.drawText(String.valueOf(b.number), b.x, b.y - (descent + ascent) / 2, textPaint);
            }
        }
    }

    public void drawSpinSelector(Canvas canvas, SpinSelector spin) {
        // Seçici: beyaz top
        ballPaint.setColor(Color.WHITE);
        canvas.drawCircle(spin.spinCX, spin.spinCY, spin.spinR, ballPaint);

        // Kırmızı nokta: isteka ucunun vuracağı yer
        ballPaint.setColor(Color.RED);
        canvas.drawCircle(spin.spinCX + spin.spinX * spin.spinR, spin.spinCY + spin.spinY * spin.spinR, spin.spinR * 0.15f, ballPaint);
    }

    public void drawAim(Canvas canvas, Ball cue, float touchX, float touchY, AimPredictor aim) {
        if(aim.valid) {
            if(aim.hit != null){
                canvas.drawCircle(aim.gx, aim.gy, cue.radius, ghostPaint);
                canvas.drawLine(cue.x, cue.y, aim.gx, aim.gy, ghostPaint);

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
        canvas.drawLine(cue.x,cue.y,touchX,touchY,strokeP);
    }

    void drawPlacingCue(Canvas canvas, Ball cue, boolean valid){
        ballPaint.setColor(valid ? Color.WHITE : Color.rgb(255,120,120));
        canvas.drawCircle(cue.x, cue.y, cue.radius, ballPaint);
    }

    // Üst bilgi: sıra kimde, grubu ne (masanın solundaki boşlukta, iki satır)
    void drawHud(Canvas canvas, GameState game, Table table){
        int p = game.currentPlayer;
        String line1 = "Player " + (p + 1);
        String line2 = GameState.groupName(game.playerGroup[p]);

        float x = table.left / 2f;                 // sol boşluğun ortası
        float y = table.top + table.radius * 6;    // sol üst cebin biraz altı

        canvas.drawText(line1, x, y, hudPaint);
        canvas.drawText(line2, x, y + hudPaint.getTextSize() * 1.2f, hudPaint);
    }

    // Masanın ortasında, yarı saydam kutu içinde mesaj
    void drawMessage(Canvas canvas, String text, Table table){
        float cx = (table.left + table.right) / 2f;
        float cy = (table.top + table.bottom) / 2f;

        float textW = msgTextPaint.measureText(text);
        float padX = 40, padY = 30;
        float halfW = textW / 2f + padX;
        float halfH = msgTextPaint.getTextSize() / 2f + padY;

        canvas.drawRoundRect(cx - halfW, cy - halfH, cx + halfW, cy + halfH, 24, 24, msgBgPaint);
        canvas.drawText(text, cx, cy + msgTextPaint.getTextSize() / 3f, msgTextPaint);
    }

    // Oyun sonu: ekranı karart, kazananı ve sebebi yaz
    void drawGameOver(Canvas canvas, GameState game){
        float w = canvas.getWidth();
        float h = canvas.getHeight();

        canvas.drawRect(0, 0, w, h, overlayPaint);       // bütün ekran

        float cx = w / 2f, cy = h / 2f;
        canvas.drawText("Player " + (game.winner + 1) + " wins!", cx, cy - 40, bigTextPaint);
        canvas.drawText(game.endReason, cx, cy + 40, msgTextPaint);
        canvas.drawText("Tap to play again", cx, cy + 110, msgTextPaint);
    }
}
