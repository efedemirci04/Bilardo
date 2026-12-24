package com.efe.bilardo;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.MotionEvent;
import android.view.View;

// Oyunun ekranı: dokunuşları işler, atışı başlatır ve her karede fizik,
// kurallar ve çizimi sırayla çalıştırır.
public class TableView extends View{

    private final Table table;
    private final GameState game;
    private final PhysicsEngine physics;
    private final SpinSelector spin;
    private final AimPredictor aimPredictor;
    private final TableRenderer renderer;
    private final HudRenderer hud;
    private Ball[] balls;
    private float touchX, touchY;
    private boolean aiming;

    private Ball cue;

    public TableView(Context context) {
        super(context);
        table = new Table();
        physics = new PhysicsEngine(table);
        game = new GameState();
        physics.game = game;
        spin = new SpinSelector();
        aimPredictor = new AimPredictor();
        renderer = new TableRenderer();
        hud = new HudRenderer();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event){

        if (game.gameOver) {
            if (event.getActionMasked() == MotionEvent.ACTION_UP) {
                newGame();
                invalidate();
            }
            return true;
        }

        if (physics.anyMoving()) return false;

        float ex = event.getX();
        float ey = event.getY();
        int action = event.getActionMasked();

        if (spin.handleTouch(ex, ey, action)) {
            invalidate();
            return true;
        }
        if (cue.pocketed) {
            // Ball in hand: beyaz parmağı takip eder ama masanın dışına çıkamaz
            float minX = table.left + cue.radius;
            float maxX = table.right - cue.radius;
            float minY = table.top + cue.radius;
            float maxY = table.bottom - cue.radius;

            cue.x = Math.max(minX, Math.min(maxX, ex));
            cue.y = Math.max(minY, Math.min(maxY, ey));

            if (action == MotionEvent.ACTION_UP && isValidPlacement()) {
                cue.pocketed = false;
            }

            invalidate();
            return true;
        }

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                touchX = event.getX();
                touchY = event.getY();

                // Nişan yalnızca beyazın yakınından başlar, yanlış dokunuş atış başlatmaz
                if(Math.hypot(cue.x - touchX, cue.y - touchY) > 3 * cue.radius){
                    return false;
                }

                aiming = true;
                break;

            case MotionEvent.ACTION_UP:
                // Parmak topun üstünde bırakılırsa atış iptal
                if(Math.hypot(cue.x - touchX, cue.y - touchY) >= cue.radius){
                    float dX = cue.x - touchX;
                    float dY = cue.y - touchY;
                    cue.vx = dX * PhysicsEngine.POWER;
                    cue.vy = dY * PhysicsEngine.POWER;

                    // Hız sınırı aşılırsa yön korunur, yalnızca büyüklük kırpılır
                    if(Math.hypot(cue.vx,cue.vy) > PhysicsEngine.MAX_SPEED){
                        float ratio = PhysicsEngine.MAX_SPEED / (float) Math.hypot(cue.vx,cue.vy);
                        cue.vx *= ratio;
                        cue.vy *= ratio;
                    }
                    physics.lastNanos = 0;      // nişan alırken geçen süre ilk kareye eklenmesin
                    float shotLen = (float) Math.hypot(dX, dY);
                    physics.shotDirX = dX / shotLen;
                    physics.shotDirY = dY / shotLen;
                    physics.cueFollow = - spin.spinY;   // ekranda y aşağı artar, üstten vuruş follow olsun
                    physics.cueSide = spin.spinX;
                    spin.spinX = 0;
                    spin.spinY = 0;
                    game.startShot();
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

    // Beyaz top şu anki konumuna bırakılabilir mi?
    private boolean isValidPlacement(){
        for (Ball b : balls){
            if (b == cue || b.pocketed) continue;
            float d = (float) Math.hypot(b.x - cue.x, b.y - cue.y);
            if (d < b.radius + cue.radius) return false;
        }

        // Cebin üstüne bırakılırsa hemen düşer ve yeniden faul olurdu
        return !table.inPocket(cue);
    }

    // Masa ölçüleri ekran boyutuna bağlı, bu yüzden oyun kurucuda değil burada kurulur
    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        table.layout(w, h);
        renderer.setTextSize(table.radius);
        newGame();
        spin.layout(getWidth(), table);
    }

    @Override
    protected void onDraw(Canvas canvas){
        physics.update();

        if (game.shotInProgress && !physics.anyMoving()) {
            game.endShot();
        }

        renderer.drawTable(canvas, table);
        renderer.drawBalls(canvas, balls);
        if (cue.pocketed && !physics.anyMoving()) {
            renderer.drawPlacingCue(canvas, cue, isValidPlacement());
        }
        hud.drawSpinSelector(canvas, spin);
        hud.drawHud(canvas, game, table);
        if (game.hasMessage()) {
            hud.drawMessage(canvas, game.message, table);
            postInvalidateDelayed(100);     // toplar dururken de süre dolunca mesaj silinsin
        }

        if(aiming){
            aimPredictor.predict(cue, balls, touchX, touchY, spin.spinY);
            renderer.drawAim(canvas, cue, touchX, touchY, aimPredictor);
        }

        if (game.gameOver) {
            hud.drawGameOver(canvas, game);
        }

        // Toplar hareket ettikçe yeni kare iste, durunca pil harcama
        if(physics.anyMoving()) {
            invalidate();
        }
        else{
            physics.lastNanos = 0;
        }
    }

    // Topları yeniden diz, fizik ve oyun durumunu sıfırla
    private void newGame(){
        cue = new Ball(table.left + (float) table.length / 2, table.top + (float) table.height / 2, table.radius, Color.WHITE, 0);
        physics.cue = cue;
        physics.resetBall();

        balls = BallRack.create(table, cue);
        physics.balls = balls;
        game.balls = balls;
        game.cue = cue;

        physics.cueFollow = 0;
        physics.cueSide = 0;
        spin.spinX = 0;
        spin.spinY = 0;
        aiming = false;

        game.reset();
    }
}
