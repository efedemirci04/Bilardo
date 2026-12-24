package com.efe.bilardo;

// Tek bir top: konumu, hızı, numarası ve cepte olup olmadığı.
public class Ball {
    float x, y, vx, vy, radius;
    int color, number;
    boolean pocketed = false;

    public Ball(float x, float y, float radius, int color, int number) {
        this.x = x;
        this.y = y;
        this.radius = radius;
        this.color = color;
        this.number = number;
        vx = 0;
        vy = 0;
    }

    // frac: alt adımın süresi (saniye)
    public void step(float frac){
        if (pocketed) return;
        x += vx * frac;
        y += vy * frac;
    }

    // Sabit yavaşlama: hızın yönü değişmez, büyüklüğü her saniye decel kadar azalır
    public void applyFriction(float decel, float slowSpeed, float stopSpeed, float dt){
        if (pocketed) return;

        float speed = (float)Math.hypot(vx,vy);
        if (speed == 0) return;

        float d = decel * dt;
        // Yavaş topta sürtünme hızla orantılı azalır, top aniden değil yumuşakça durur
        if (speed < slowSpeed){
            d = decel * (speed / slowSpeed) * dt;
        }

        float newSpeed = speed - d;

        if(newSpeed <= stopSpeed){
            vx = 0;
            vy = 0;
            return;
        }

        // İki bileşen aynı oranla küçülür, yön korunur
        float k = newSpeed / speed;

        vx *= k;
        vy *= k;
    }
}
