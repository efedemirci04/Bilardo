package com.efe.bilardo;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

// Masanın üstündeki arayüzü çizer: vuruş noktası seçici, sıra bilgisi,
// mesajlar ve oyun sonu ekranı.
public class HudRenderer {

    private final Paint spinPaint;
    private final Paint hudPaint;
    private final Paint msgBgPaint, msgTextPaint;
    private final Paint overlayPaint, bigTextPaint;

    public HudRenderer() {
        spinPaint = new Paint();
        spinPaint.setColor(Color.WHITE);
        spinPaint.setAntiAlias(true);

        hudPaint = new Paint();
        hudPaint.setColor(Color.WHITE);
        hudPaint.setAntiAlias(true);
        hudPaint.setTextSize(40);
        hudPaint.setTextAlign(Paint.Align.CENTER);

        msgBgPaint = new Paint();
        msgBgPaint.setColor(Color.argb(180, 0, 0, 0));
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
    }

    // Seçici beyaz topu temsil eder, kırmızı nokta istekanın vuracağı yer
    public void drawSpinSelector(Canvas canvas, SpinSelector spin) {
        spinPaint.setColor(Color.WHITE);
        canvas.drawCircle(spin.spinCX, spin.spinCY, spin.spinR, spinPaint);

        spinPaint.setColor(Color.RED);
        canvas.drawCircle(spin.spinCX + spin.spinX * spin.spinR, spin.spinCY + spin.spinY * spin.spinR, spin.spinR * 0.15f, spinPaint);
    }

    // Sıradaki oyuncu ve grubu; masayı kapatmasın diye soldaki boşlukta
    void drawHud(Canvas canvas, GameState game, Table table){
        int p = game.currentPlayer;
        String line1 = "Player " + (p + 1);
        String line2 = GameState.groupName(game.playerGroup[p]);

        float x = table.left / 2f;
        float y = table.top + table.radius * 6;    // sol üst ceple çakışmasın

        canvas.drawText(line1, x, y, hudPaint);
        canvas.drawText(line2, x, y + hudPaint.getTextSize() * 1.2f, hudPaint);
    }

    // Kutu yarı saydam: mesaj okunurken alttaki toplar da görünsün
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

    // Masa karartılır, sonuç yazısı öne çıkar
    void drawGameOver(Canvas canvas, GameState game){
        float w = canvas.getWidth();
        float h = canvas.getHeight();

        canvas.drawRect(0, 0, w, h, overlayPaint);

        float cx = w / 2f, cy = h / 2f;
        canvas.drawText("Player " + (game.winner + 1) + " wins!", cx, cy - 40, bigTextPaint);
        canvas.drawText(game.endReason, cx, cy + 40, msgTextPaint);
        canvas.drawText("Tap to play again", cx, cy + 110, msgTextPaint);
    }
}
