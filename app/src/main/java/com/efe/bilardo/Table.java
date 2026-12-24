package com.efe.bilardo;

// Masanın ekrandaki ölçüleri ve ceplerin yerleri.
public class Table {

    int bottom,top,height,length,extra,left,right;
    float radius, pocketRadius;
    float[] pocketX;
    float[] pocketY;

    // Bütün ölçüler ekran yüksekliğinden türetilir, masa her ekranda 2:1 oranında kalır
    public void layout(int w, int h) {
        bottom = h - 80;
        top = 80;
        height = bottom - top;
        length = height * 2;
        extra = w - length;
        left = extra / 2;
        right = left + length;
        radius = (right - left) / 88f;
        pocketRadius = radius * (float) 1.8;

        pocketX = new float[]{left, left + (float) length / 2, right, left, left + (float) length / 2, right};
        pocketY = new float[]{top, top, top, bottom, bottom, bottom};
    }

    // Topun merkezi cebin içine girince düşmüş sayılır, kenarından geçmesi yetmez
    public boolean inPocket(Ball b){
        for(int i = 0; i < pocketX.length; i++){
            double distance = Math.hypot(b.x - pocketX[i], b.y - pocketY[i]);
            if(distance< pocketRadius){
                return true;
            }
        }
        return false;
    }
}
