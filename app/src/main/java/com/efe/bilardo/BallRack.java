package com.efe.bilardo;

import android.graphics.Color;

public class BallRack {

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

    public static Ball[] create(Table table, Ball cue) {
        Ball[] balls = new Ball[16];
        balls[0] = cue;

        int n = 1;
        // sıradaki boş yer
        // row 0'dan 4'e
        //   k 0'dan row'a (dahil)
        //     x, y'yi hesapla
        //     balls[n] = new Ball(x, y, radius, COLORS[n - 1]);
        //     n++;

        float footX = table.left + (float) table.length * 3 / 4;
        float midY = table.top + (float) table.height / 2f;
        float gap = table.radius * 2 + 1;

        for (int row = 0; row < 5; row++) {
            for (int k = 0; k <= row; k++) {
                float x =  footX + row * gap * (float) Math.sqrt(3) / 2; // * gap * (float) Math.sqrt(3)
                float y = midY + (k - row / 2f) * gap;
                int number = RACK[n - 1];
                balls[n] = new Ball(x, y, table.radius, COLORS[number - 1], number );
                n++;
            }

        }
        return balls;
    }
}
