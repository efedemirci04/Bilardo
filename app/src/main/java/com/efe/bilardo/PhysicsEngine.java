package com.efe.bilardo;

// Topların fiziği: hareket, sürtünme, top ve bant çarpışmaları, spin ve cepler.
// İlk teması ve cebe giren topları GameState'e bildirir.
public class PhysicsEngine {

    GameState game;

    // Hızlar piksel/saniye. "* 60" çarpanları: değerler 60 FPS'te kare başına ayarlandı, saniyeye çevriliyor
    static final float POWER = 0.1f * 60;            // çekme mesafesini atış hızına çevirir
    static final float MAX_SPEED = 50 * 60;
    static final float DECEL = 0.15f *60 * 60;       // sürtünme yavaşlaması (piksel/saniye²)
    static final float  SLOW_SPEED = 2f * 60;        // bunun altında sürtünme azalır, top yumuşak durur
    static final float STOP_SPEED = 0.05f * 60;      // bunun altında top durmuş sayılır

    // Restitüsyon: çarpışmadan sonra kalan hız oranı (1 = kayıpsız, 0 = hiç sekmez)
    static final float BALL_RESTITUTION = 0.95f;
    static final float CUSHION_RESTITUTION = 0.78f;  // banda dik hızın kalan oranı
    static final float CUSHION_FRICTION    = 0.95f;  // banda paralel hızın kalan oranı

    static final float FOLLOW_POWER = 0.5f;          // follow/draw etkisinin gücü
    static final float SIDE_POWER = 0.3f;            // yan spin etkisinin gücü
    float cueFollow = 0;             // +1 tam follow, -1 tam draw, 0 spinsiz
    float cueSide = 0;               // +1 tam sağ, -1 tam sol
    float shotDirX, shotDirY;        // atışın yönü (birim vektör)

    float frameDt = 1f / 60f;        // bu karede geçen süre (saniye)
    long lastNanos = 0;              // bir önceki karenin zamanı (0 = kayıt yok)

    final Table table;
    Ball[] balls;
    Ball cue;

    public PhysicsEngine(Table table) {
        this.table = table;
    }

    void resetBall(){
        cue.x = table.left + (float) table.length / 2;
        cue.y = table.top + (float) table.height / 2;
        cue.vx = 0;
        cue.vy = 0;

    }

    // Her karede bir kez çağrılır, fiziği geçen gerçek süre kadar ilerletir
    void update(){

        long now = System.nanoTime();
        frameDt = (lastNanos == 0) ? 1f / 60 : (now - lastNanos) / 1e9f;
        lastNanos = now;
        // Uygulama takılırsa toplar bir anda sıçramasın
        frameDt = Math.min(frameDt, 1f / 30f);

        // Alt adımlar: hızlı top tek adımda diğer topun içinden geçebilir. Kare, en hızlı top
        // her adımda en fazla yarım yarıçap ilerleyecek kadar parçaya bölünür.
        float maxV = 0;
        for (Ball b : balls){
            if (b.pocketed) continue;
            maxV = Math.max(maxV, (float) Math.hypot(b.vx, b.vy));
        }
        int steps = Math.max(1, (int) Math.ceil(maxV * frameDt / (table.radius * 0.5f)));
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

    // İki topun çarpışması: temas anına geri sar, hızları aktar, geri alınan süreyi yeni hızlarla ileri oynat
    private void collide(Ball b1, Ball b2){
        if (b1.pocketed || b2.pocketed) return;

        float dx = b2.x - b1.x;
        float dy = b2.y - b1.y;
        float dist = (float) Math.hypot(dx, dy);
        float R = b1.radius + b2.radius;

        if (dist >= R) return;
        if (dist < 0.0001f) return;     // tam üst üste (çok nadir), sıfıra bölmeyi önle

        // Göreli hız: b1 duruyormuş gibi bakınca b2'nin hızı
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

        // Geri sarma: çarpışma fark edildiğinde toplar zaten iç içe. Çarpma yönü doğru çıksın diye
        // tam temas anına dönülür. tau saniye önce merkezler arası mesafe tam R idi:
        // |d - tau * rv| = R  →  a*tau² + b*tau + c = 0
        // b > 0 ve c < 0 olduğu için denklemin tek pozitif kökü var, aranan süre o.
        float a = rvx * rvx + rvy * rvy;
        float b = -2f * approach;               // pozitif
        float c = dx * dx + dy * dy - R * R;    // negatif (iç içeler)
        float tau = (-b + (float) Math.sqrt(b * b - 4 * a * c)) / (2 * a);
        tau = Math.min(tau, frameDt);                // güvenlik: en fazla bir kare geri

        b1.x -= b1.vx * tau;  b1.y -= b1.vy * tau;
        b2.x -= b2.vx * tau;  b2.y -= b2.vy * tau;

        // Çarpma yönü (normal): temas anında merkezleri birleştiren birim vektör
        float nx = (b2.x - b1.x) / R;
        float ny = (b2.y - b1.y) / R;

        // Hız yalnızca normal yönünde aktarılır, teğet hız değişmez. Kütleler eşit:
        // e = 1 olsaydı normal hızın tamamı geçerdi, e = 0.95 ile küçük bir kısmı kaybolur.
        // p: normal yöndeki yaklaşma hızı, j: aktarılan hız = p * (1 + e) / 2
        float p = (b1.vx - b2.vx) * nx + (b1.vy - b2.vy) * ny;
        float j = p * (1 + BALL_RESTITUTION) / 2f;

        b1.vx -= j * nx;  b1.vy -= j * ny;
        b2.vx += j * nx;  b2.vy += j * ny;

        if (b1 == cue) game.onCueHit(b2);

        // Follow/draw: beyaz, atış yönünde ileri (follow) ya da geri (draw) ek hız alır.
        // j ile orantılı: dolgun vuruşta etki büyük, ince vuruşta küçük. Spin ilk temasta harcanır.
        if (b1 == cue && cueFollow != 0) {
            b1.vx += shotDirX * cueFollow * FOLLOW_POWER * j;
            b1.vy += shotDirY * cueFollow * FOLLOW_POWER * j;
            cueFollow = 0;
        }

        // Geri sarılan süreyi yeni hızlarla tamamla, zaman kaybolmasın
        b1.x += b1.vx * tau;  b1.y += b1.vy * tau;
        b2.x += b2.vx * tau;  b2.y += b2.vy * tau;
    }

    private void handlePockets(){
        for(Ball b : balls){
            if(!b.pocketed && table.inPocket(b)){
                b.pocketed = true;
                b.vx = 0;
                b.vy = 0;
                game.onPocketed(b);
            }
        }
    }

    boolean anyMoving(){

        for (Ball b : balls){
            if (b.vx != 0 || b.vy != 0) return true;
        }
        return false;


    }

    // Yan spin beyaza banda paralel ek hız verir, sekme açısı bu yüzden değişir.
    // Her bantta spin yarıya iner.
    private float sideKick(Ball b, float normalSpeed){
        if (b != cue || cueSide == 0) return 0;

        float kick = cueSide * SIDE_POWER * normalSpeed;
        cueSide *= 0.5f;
        return kick;
    }

    // Banda dik hız ters döner ve azalır, paralel hız sürtünmeyle biraz düşer.
    // Yan spinin işareti banda göre değişir: sağ spin her bantta topu, banda bakana göre sağa iter.
    private void bounceWall(Ball b){
        if (b.x + b.radius > table.right) {
            b.x = table.right - b.radius;
            float kick = sideKick(b, Math.abs(b.vx));
            b.vx = -b.vx * CUSHION_RESTITUTION;
            b.vy *= CUSHION_FRICTION;
            b.vy += kick;
        } else if (b.x - b.radius < table.left) {
            b.x = table.left + b.radius;
            float kick = sideKick(b, Math.abs(b.vx));
            b.vx = -b.vx * CUSHION_RESTITUTION;
            b.vy *= CUSHION_FRICTION;
            b.vy -= kick;
        }

        if (b.y + b.radius > table.bottom) {
            b.y = table.bottom - b.radius;
            float kick = sideKick(b, Math.abs(b.vy));
            b.vy = -b.vy * CUSHION_RESTITUTION;
            b.vx *= CUSHION_FRICTION;
            b.vx -= kick;
        } else if (b.y - b.radius < table.top) {
            b.y = table.top + b.radius;
            float kick = sideKick(b, Math.abs(b.vy));
            b.vy = -b.vy * CUSHION_RESTITUTION;
            b.vx *= CUSHION_FRICTION;
            b.vx += kick;
        }



    }
}
