package com.efe.bilardo;

public class Table {

    int bottom,top,height,length,extra,left,right;
    float radius, pocketRadius;
    float[] pocketX;
    float[] pocketY;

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
