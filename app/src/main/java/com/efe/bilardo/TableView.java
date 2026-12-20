package com.efe.bilardo;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;

public class TableView extends View{

    private final Table table;
    private final PhysicsEngine physics;
    private final SpinSelector spin;
    private final AimPredictor aimPredictor;
    private final TableRenderer renderer;
    private Ball[] balls;
    private float touchX, touchY;
    private boolean aiming;

    private Ball cue;

    public TableView(Context context) {
        super(context);
        table = new Table();
        physics = new PhysicsEngine(table);
        spin = new SpinSelector();
        aimPredictor = new AimPredictor();
        renderer = new TableRenderer();

    }

    @Override
    public boolean onTouchEvent(MotionEvent event){

        if (physics.anyMoving()) return false;

        float ex = event.getX();
        float ey = event.getY();
        int action = event.getActionMasked();

        if (spin.handleTouch(ex, ey, action)) {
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
                    cue.vx = dX * PhysicsEngine.POWER;
                    cue.vy = dY * PhysicsEngine.POWER;

                    if(Math.hypot(cue.vx,cue.vy) > PhysicsEngine.MAX_SPEED){
                        float ratio = PhysicsEngine.MAX_SPEED / (float) Math.hypot(cue.vx,cue.vy);
                        cue.vx *= ratio;
                        cue.vy *= ratio;


                    }
                    physics.lastNanos = 0;
                    float shotLen = (float) Math.hypot(dX, dY);
                    physics.shotDirX = dX / shotLen;
                    physics.shotDirY = dY / shotLen;
                    physics.cueFollow = - spin.spinY;
                    physics.cueSide = spin.spinX;
                    spin.spinX = 0;
                    spin.spinY = 0;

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
        table.layout(w, h);

        renderer.setTextSize(table.radius);

        cue = new Ball(table.left + (float) table.length / 2, table.top + (float) table.height / 2, table.radius, Color.WHITE, 0);
        physics.cue = cue;            // resetBall() ve fizik yeni beyaz topu kullansın
        physics.resetBall();

        balls = BallRack.create(table, cue);
        physics.balls = balls;        // fizik yeni top dizisini kullansın

        spin.layout(getWidth(), table);
    }

    @Override
    protected void onDraw(Canvas canvas){

        physics.update();

        renderer.drawTable(canvas, table);
        renderer.drawBalls(canvas, balls);
        renderer.drawSpinSelector(canvas, spin);

        if(aiming){
            aimPredictor.predict(cue, balls, touchX, touchY, spin.spinY);
            renderer.drawAim(canvas, cue, touchX, touchY, aimPredictor);
        }

        if(physics.anyMoving()) {
            invalidate();
        }
        else{
            physics.lastNanos = 0;
        }
    }


}
