package com.efe.bilardo;

public class AimPredictor {

    // predict() sonuçları
    boolean valid;          // dist >= 1 ise true
    float nx, ny;           // atış yönü (birim vektör)
    Ball hit;               // ilk çarpılacak top (yoksa null)
    float minS;             // beyaz topun çarpmaya kadar gideceği mesafe
    float gx, gy;           // hayalet topun merkezi
    float tnx, tny;         // hedef topun gideceği yön
    float dot;
    float cx, cy;           // beyaz topun çarpma sonrası yönü

    public void predict(Ball cue, Ball[] balls, float touchX, float touchY, float spinY) {
        float dx = cue.x - touchX;
        float dy = cue.y - touchY;

        float dist = (float) Math.hypot(dx,dy);
        valid = dist >= 1;
        if(dist >= 1) {
            nx = dx / dist;
            ny = dy / dist;


            hit = null;
            minS = Float.MAX_VALUE;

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
                gx = cue.x + nx * minS;
                gy = cue.y + ny * minS;

                tnx = (hit.x - gx) / D;
                tny = (hit.y - gy) / D;

                dot = nx * tnx + ny * tny;
                float k = (1 + PhysicsEngine.BALL_RESTITUTION) / 2f;
                cx = nx - k * dot * tnx;
                cy = ny - k * dot * tny;

                float follow = - spinY;
                cx += nx * follow * PhysicsEngine.FOLLOW_POWER * k * dot;
                cy += ny * follow * PhysicsEngine.FOLLOW_POWER * k * dot;
            }

        }
    }
}
