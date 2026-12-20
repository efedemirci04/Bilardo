package com.efe.bilardo;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;

public class TableView extends View{

    private final Paint yesilPaint,blackPaint,ballPaint,textPaint, ghostPaint;
    private int bottom,top,height,length,extra,left,right;
    private float radius, pocketRadius;
    private final RectF oval;
    private float spinX = 0, spinY = 0;        // seçilen vuruş noktası (-1..1)
    private float spinCX, spinCY, spinR;       // seçici dairenin merkezi ve yarıçapı
    private boolean adjustingSpin = false;     // parmak şu an seçicinin üzerinde mi
    private float cueFollow = 0;             // +1 tam follow, -1 tam draw, 0 spinsiz
    private float cueSide = 0;                       // +1 tam sağ, -1 tam sol
    private static final float SIDE_POWER = 0.3f;    // yan spin etkisinin gücü
    private float shotDirX, shotDirY;        // atışın yönü (birim vektör)
    private static final float FOLLOW_POWER = 0.5f;   // spin etkisinin gücü
    private static final float DECEL = 0.15f *60 * 60;
    private static final float  SLOW_SPEED = 2f * 60;
    private static final float STOP_SPEED = 0.05f * 60;
    private static final float BALL_RESTITUTION = 0.95f;
    private static final float CUSHION_RESTITUTION = 0.78f;  // banda dik hızın kalan oranı
    private static final float CUSHION_FRICTION    = 0.95f;  // banda paralel hızın kalan oranı
    private float frameDt = 1f / 60f;   // bu karede geçen süre (saniye)
    private long lastNanos = 0;         // bir önceki karenin zamanı (0 = kayıt yok)
    private static final float POWER = 0.1f * 60;
    private static final float MAX_SPEED = 47 * 60;
    private float[] pocketX;
    private float[] pocketY;
    private Ball[] balls;
    private static final int[] COLORS = {
            Color.rgb(250, 200, 20),  // 1 sarı
            Color.rgb(20, 60, 200),   // 2 mavi
            Color.rgb(210, 30, 30),   // 3 kırmızı
            Color.rgb(100, 40, 140),  // 4 mor
            Color.rgb(240, 120, 20),  // 5 turuncu
            Color.rgb(20, 120, 50),   // 6 yeşil
            Color.rgb(120, 20, 30),   // 7 bordo
            Color.BLACK,              // 8 siyah
            Color.rgb(250, 200, 20),  // 9  sarı (çizgili)
            Color.rgb(20, 60, 200),   // 10 mavi (çizgili)
            Color.rgb(210, 30, 30),   // 11 kırmızı (çizgili)
            Color.rgb(100, 40, 140),  // 12 mor (çizgili)
            Color.rgb(240, 120, 20),  // 13 turuncu (çizgili)
            Color.rgb(20, 120, 50),   // 14 yeşil (çizgili)
            Color.rgb(120, 20, 30)    // 15 bordo (çizgili)
    };


    private static final int[] RACK = {
            1,                  // sıra 0: uçta 1 numara
            9, 2,               // sıra 1
            10, 8, 3,           // sıra 2: 8 ortada
            11, 7, 14, 4,       // sıra 3
            5, 13, 15, 6, 12    // sıra 4: köşelerde biri düz (5), biri çizgili (12)
    };
    private float touchX, touchY;
    private boolean aiming;
    private final Paint strokeP;

    private Ball cue;

    public TableView(Context context) {
        super(context);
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

        oval = new RectF();

    }

    @Override
    public boolean onTouchEvent(MotionEvent event){

        if (anyMoving()) return false;

        float ex = event.getX();
        float ey = event.getY();
        int action = event.getActionMasked();

        if (action == MotionEvent.ACTION_DOWN
                && Math.hypot(ex - spinCX, ey - spinCY) <= spinR) {
            adjustingSpin = true;
        }

        if (adjustingSpin) {
            float sx = (ex - spinCX) / spinR;
            float sy = (ey - spinCY) / spinR;

            float len = (float) Math.hypot(sx, sy);
            if (len > 1) {
                sx /= len;
                sy /= len;
            }

            spinX = sx;
            spinY = sy;

            if (action == MotionEvent.ACTION_UP) adjustingSpin = false;   // 1
            invalidate();                                         // 2
            return true;
        }


        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                touchX = event.getX();
                touchY = event.getY();

                if(Math.hypot(cue.x - touchX, cue.y - touchY) > 3 * cue.radius){
                    return false;
                }

                aiming = true;
                break;

            case MotionEvent.ACTION_UP:

                if(Math.hypot(cue.x - touchX, cue.y - touchY) >= cue.radius){
                    float dX = cue.x - touchX;
                    float dY = cue.y - touchY;
                    cue.vx = dX * POWER;
                    cue.vy = dY * POWER;

                    if(Math.hypot(cue.vx,cue.vy) > MAX_SPEED){
                        float ratio = MAX_SPEED / (float) Math.hypot(cue.vx,cue.vy);
                        cue.vx *= ratio;
                        cue.vy *= ratio;


                    }
                    lastNanos = 0;
                    float shotLen = (float) Math.hypot(dX, dY);
                    shotDirX = dX / shotLen;
                    shotDirY = dY / shotLen;
                    cueFollow = - spinY;
                    cueSide = spinX;

                }


                aiming = false;
                break;

            case MotionEvent.ACTION_MOVE:
                touchX = event.getX();
                touchY = event.getY();
                aiming = true;
                break;
        }

        invalidate();
        return true;
    }


    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        bottom = h - 80;
        top = 80;
        height = bottom - top;
        length = height * 2;
        extra = w - length;
        left = extra / 2;
        right = left + length;
        radius = (right - left) / 88f;
        pocketRadius = radius * (float) 1.8;

        textPaint.setTextSize(radius);
        textPaint.setTextAlign(Paint.Align.CENTER);

        cue = new Ball(left + (float) length / 2, top + (float) height / 2, radius, Color.WHITE, 0);
        resetBall();

        pocketX = new float[]{left, left + (float) length / 2, right, left, left + (float) length / 2, right};
        pocketY = new float[]{top, top, top, bottom, bottom, bottom};

        balls = new Ball[16];
        balls[0] = cue;

        int n = 1;
        // sıradaki boş yer
        // row 0'dan 4'e
        //   k 0'dan row'a (dahil)
        //     x, y'yi hesapla
        //     balls[n] = new Ball(x, y, radius, COLORS[n - 1]);
        //     n++;

        float footX = left + (float) length * 3 / 4;
        float midY = top + (float) height / 2f;
        float gap = radius * 2 + 1;

        for (int row = 0; row < 5; row++) {
            for (int k = 0; k <= row; k++) {
                float x =  footX + row * gap * (float) Math.sqrt(3) / 2; // * gap * (float) Math.sqrt(3)
                float y = midY + (k - row / 2f) * gap;
                int number = RACK[n - 1];
                balls[n] = new Ball(x, y, radius, COLORS[number - 1], number );
                n++;
            }

        }

        float margin = getWidth() - right;              // masanın sağında kalan boşluk
        spinR  = Math.min(margin / 2f - 20, 80f);       // çok büyük olmasın diye bir üst sınır
        spinCX = right + margin / 2f;
        spinCY = bottom - spinR;                          // sağ alt köşeye otursun
    }


    private void resetBall(){
        cue.x = left + (float) length / 2;
        cue.y = top + (float) height / 2;
        cue.vx = 0;
        cue.vy = 0;

    }

    private void update(){

        long now = System.nanoTime();
        frameDt = (lastNanos == 0) ? 1f / 60 : (now - lastNanos) / 1e9f;
        lastNanos = now;
        frameDt = Math.min(frameDt, 1f / 30f);

        float maxV = 0;
        for (Ball b : balls){
            if (b.pocketed) continue;
            maxV = Math.max(maxV, (float) Math.hypot(b.vx, b.vy));
        }
        int steps = Math.max(1, (int) Math.ceil(maxV * frameDt / (radius * 0.5f)));
        float h = frameDt / steps;

        for (int s = 0; s < steps; s++){
            for (Ball b : balls){
                b.step(h);
                bounceWall(b);
            }
            for (int i = 0; i < balls.length; i++){
                for (int j = i + 1; j < balls.length; j++){
                    collide(balls[i], balls[j]);
                }
            }
            handlePockets();
        }

        for (Ball b : balls){
            b.applyFriction(DECEL, SLOW_SPEED, STOP_SPEED, frameDt);
        }
    }

    private void collide(Ball b1, Ball b2){
        if (b1.pocketed || b2.pocketed) return;

        float dx = b2.x - b1.x;
        float dy = b2.y - b1.y;
        float dist = (float) Math.hypot(dx, dy);
        float R = b1.radius + b2.radius;

        if (dist >= R) return;          // değmiyorlar
        if (dist < 0.0001f) return;     // tam üst üste (çok nadir), bölme hatasını önle

        // Göreli hız: b2, b1'e göre nasıl hareket ediyor
        float rvx = b2.vx - b1.vx;
        float rvy = b2.vy - b1.vy;
        float approach = dx * rvx + dy * rvy;   // < 0 ise birbirlerine yaklaşıyorlar

        if (approach >= 0){
            // İç içeler ama yaklaşmıyorlar (ör. beyaz top bir topun üstüne konduysa):
            // sadece birbirinden it, hıza dokunma
            float push = (R - dist) / 2f;
            float ux = dx / dist, uy = dy / dist;
            b1.x -= ux * push;  b1.y -= uy * push;
            b2.x += ux * push;  b2.y += uy * push;
            return;
        }

        // --- GERİ SAR: tam temas anını bul ---
        // tau kare kadar geri gidince mesafe tam R olur:
        // |d - tau * rv| = R  →  a*tau² + b*tau + c = 0
        float a = rvx * rvx + rvy * rvy;
        float b = -2f * approach;               // pozitif
        float c = dx * dx + dy * dy - R * R;    // negatif (iç içeler)
        float tau = (-b + (float) Math.sqrt(b * b - 4 * a * c)) / (2 * a);
        tau = Math.min(tau, frameDt);                // güvenlik: en fazla bir kare geri

        b1.x -= b1.vx * tau;  b1.y -= b1.vy * tau;
        b2.x -= b2.vx * tau;  b2.y -= b2.vy * tau;

        // --- Temas anındaki normal yön (merkezleri birleştiren çizgi) ---
        float nx = (b2.x - b1.x) / R;
        float ny = (b2.y - b1.y) / R;

        // --- Normal yöndeki hızı aktar (eşit kütle, elastik) ---
        float p = (b1.vx - b2.vx) * nx + (b1.vy - b2.vy) * ny;
        float j = p * (1 + BALL_RESTITUTION) / 2f;

        b1.vx -= j * nx;  b1.vy -= j * ny;
        b2.vx += j * nx;  b2.vy += j * ny;

        if (b1 == cue && cueFollow != 0) {
            b1.vx += shotDirX * cueFollow * FOLLOW_POWER * j;
            b1.vy += shotDirY * cueFollow * FOLLOW_POWER * j;
            cueFollow = 0;
        }

        b1.x += b1.vx * tau;  b1.y += b1.vy * tau;
        b2.x += b2.vx * tau;  b2.y += b2.vy * tau;
    }

    private boolean inPocket(Ball b){

        for(int i = 0; i < pocketX.length; i++){

            double distance = Math.hypot(b.x - pocketX[i], b.y - pocketY[i]);
            if(distance< pocketRadius){
                return true;
            }
        }
        return false;


    }

    private void handlePockets(){
        for(Ball b : balls){
            if(inPocket(b)){
                if(b == cue){
                    resetBall();
                }
                else {
                    b.pocketed = true;
                    b.vx = 0;
                    b.vy = 0;
                }
            }
        }
    }

    private boolean anyMoving(){

        for (Ball b : balls){
            if (b.vx != 0 || b.vy != 0) return true;
        }
        return false;


    }

    // Beyaz top banda çarptığında yan spin'den gelen ek hızı hesaplar
    private float sideKick(Ball b, float normalSpeed){
        if (b != cue || cueSide == 0) return 0;

        float kick = cueSide * SIDE_POWER * normalSpeed;
        cueSide *= 0.5f;
        return kick;
    }

    private void bounceWall(Ball b){
        if (b.x + b.radius > right) {
            b.x = right - b.radius;
            float kick = sideKick(b, Math.abs(b.vx));
            b.vx = -b.vx * CUSHION_RESTITUTION;
            b.vy *= CUSHION_FRICTION;
            b.vy += kick;
        } else if (b.x - b.radius < left) {
            b.x = left + b.radius;
            float kick = sideKick(b, Math.abs(b.vx));
            b.vx = -b.vx * CUSHION_RESTITUTION;
            b.vy *= CUSHION_FRICTION;
            b.vy -= kick;
        }

        if (b.y + b.radius > bottom) {
            b.y = bottom - b.radius;
            float kick = sideKick(b, Math.abs(b.vy));
            b.vy = -b.vy * CUSHION_RESTITUTION;
            b.vx *= CUSHION_FRICTION;
            b.vx -= kick;
        } else if (b.y - b.radius < top) {
            b.y = top + b.radius;
            float kick = sideKick(b, Math.abs(b.vy));
            b.vy = -b.vy * CUSHION_RESTITUTION;
            b.vx *= CUSHION_FRICTION;
            b.vx += kick;
        }



    }

    @Override
    protected void onDraw(Canvas canvas){

        update();

        canvas.drawColor(Color.YELLOW);


        canvas.drawRect(left,top,right,bottom,yesilPaint); // Table

        //POCKETS

        for(int i = 0; i < pocketX.length; i++){
            canvas.drawCircle(pocketX[i],pocketY[i],pocketRadius,blackPaint);
        }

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

        // Seçici: beyaz top
        ballPaint.setColor(Color.WHITE);
        canvas.drawCircle(spinCX, spinCY, spinR, ballPaint);

        // Kırmızı nokta: isteka ucunun vuracağı yer
        ballPaint.setColor(Color.RED);
        canvas.drawCircle(spinCX + spinX * spinR, spinCY + spinY * spinR, spinR * 0.15f, ballPaint);


        if(aiming){
            float dx = cue.x - touchX;
            float dy = cue.y - touchY;

            float dist = (float) Math.hypot(dx,dy);
            if(dist >= 1) {
                float nx = dx / dist;
                float ny = dy / dist;


                Ball hit = null;
                float minS = Float.MAX_VALUE;

                float D = 2 * cue.radius;
                for (Ball b : balls){
                    if(b.pocketed) continue;
                    if(b == cue) continue;
                    float wx = b.x - cue.x;
                    float wy = b.y - cue.y;
                    float t = wx * nx + wy * ny;
                    if (t <= 0) continue;
                    float h2 = wx*wx + wy*wy - t*t;
                    if(h2 >= D * D) continue;
                    float s = t - (float) Math.sqrt(D * D - h2);
                    if(s < minS){
                        minS = s;
                        hit = b;
                    }

                }
                if(hit != null){
                    float gx = cue.x + nx * minS;
                    float gy = cue.y + ny * minS;
                    canvas.drawCircle(gx, gy, cue.radius, ghostPaint);
                    canvas.drawLine(cue.x, cue.y, gx, gy, ghostPaint);

                    float tnx = (hit.x - gx) / D;
                    float tny = (hit.y - gy) / D;

                    float dot = nx * tnx + ny * tny;
                    float k = (1 + BALL_RESTITUTION) / 2f;
                    float cx = nx - k * dot * tnx;
                    float cy = ny - k * dot * tny;

                    float follow = - spinY;
                    cx += nx * follow * FOLLOW_POWER * k * dot;
                    cy += ny * follow * FOLLOW_POWER * k * dot;

                    float L = 250;
                    canvas.drawLine(hit.x, hit.y,
                            hit.x + tnx * L * dot, hit.y + tny * L * dot, ghostPaint);
                    canvas.drawLine(gx, gy,
                            gx + cx * L, gy + cy * L, ghostPaint);
                }
                else{
                    canvas.drawLine(cue.x, cue.y, cue.x + nx * 1000, cue.y + ny * 1000, ghostPaint);
                }

            }
            canvas.drawLine(cue.x,cue.y,touchX,touchY,strokeP);

        }

        if(anyMoving()) {
            invalidate();
        }
        else{
            lastNanos = 0;
        }
    }


}

