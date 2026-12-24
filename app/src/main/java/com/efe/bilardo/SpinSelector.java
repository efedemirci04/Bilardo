package com.efe.bilardo;

import android.view.MotionEvent;

// Sağ alttaki vuruş noktası seçici: beyazın neresine vurulacağını (spin) tutar.
public class SpinSelector {

    float spinX = 0, spinY = 0;        // seçilen vuruş noktası (-1..1)
    float spinCX, spinCY, spinR;       // seçici dairenin merkezi ve yarıçapı
    private boolean adjustingSpin = false;     // parmak seçiciden dışarı kaysa da ayar sürsün diye tutulur

    public void layout(int width, Table table) {
        float margin = width - table.right;
        spinR  = Math.min(margin / 2f - 20, 80f);       // geniş ekranda fazla büyümesin
        spinCX = table.right + margin / 2f;
        spinCY = table.bottom - spinR;
    }

    // Dokunuş seçiciye aitse işler ve true döner
    public boolean handleTouch(float ex, float ey, int action) {
        if (action == MotionEvent.ACTION_DOWN
                && Math.hypot(ex - spinCX, ey - spinCY) <= spinR) {
            adjustingSpin = true;
        }

        if (adjustingSpin) {
            float sx = (ex - spinCX) / spinR;
            float sy = (ey - spinCY) / spinR;

            float len = (float) Math.hypot(sx, sy);
            // Nokta dairenin dışına taşmasın: yön aynı kalır, uzaklık kenarda sınırlanır
            if (len > 1) {
                sx /= len;
                sy /= len;
            }

            spinX = sx;
            spinY = sy;

            if (action == MotionEvent.ACTION_UP) adjustingSpin = false;
            return true;
        }
        return false;
    }
}
