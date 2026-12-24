package com.efe.bilardo;

import java.util.ArrayList;
import java.util.List;

public class GameState {

    // Gruplar
    static final int GROUP_NONE    = 0;   // henüz atanmadı (masa açık)
    static final int GROUP_SOLIDS  = 1;   // düz: 1–7
    static final int GROUP_STRIPES = 2;   // çizgili: 9–15
    Ball[] balls;                       // masadaki toplar
    Ball cue;                           // beyaz top
    boolean clearedAtStart = false;     // atış başladığında oyuncu grubunu bitirmiş miydi

    // --- Kalıcı durum (oyun boyunca) ---
    int currentPlayer = 0;                      // sıra kimde: 0 ya da 1
    int[] playerGroup = {GROUP_NONE, GROUP_NONE};
    boolean gameOver = false;
    int winner = -1;                            // -1 = henüz yok
    String message = null;      // ekranda gösterilecek mesaj
    long messageUntil = 0;      // mesajın kaybolacağı zaman (milisaniye)
    boolean isBreak = true;     // bir sonraki atış açılış atışı mı
    String endReason = "";      // oyun neden bitti

    // --- Atış başına durum (her atışta sıfırlanır) ---
    Ball firstHit = null;                       // beyazın ilk değdiği top
    boolean shotInProgress = false;
    List<Ball> pocketedThisShot = new ArrayList<>();

    static int groupOf(Ball b){
        if (b.number >= 1 && b.number <= 7) return GROUP_SOLIDS;
        if (b.number >= 9 && b.number <= 15) return GROUP_STRIPES;
        return GROUP_NONE;    // beyaz (0) ve 8 numara hiçbir gruba ait değil
    }

    // Fizik çağırır: beyaz top bir topa değdi
    void onCueHit(Ball b){
        if (firstHit == null) firstHit = b;
    }

    // Fizik çağırır: bir top cebe girdi
    void onPocketed(Ball b){
        pocketedThisShot.add(b);
    }

    // TableView çağırır: atış yapıldı
    void startShot(){
        firstHit = null;
        pocketedThisShot.clear();
        shotInProgress = true;
        clearedAtStart = groupCleared(currentPlayer);
    }

    // TableView çağırır: atıştan sonra bütün toplar durdu
    void endShot(){
        shotInProgress = false;
        boolean wasBreak = isBreak;   // bu atış break miydi?
        isBreak = false;              // bundan sonraki atışlar break değil
        // --- 1) Faul var mı? ---
        boolean scratched = pocketedThisShot.contains(cue);   // beyaz cebe girdi mi

        // Beyaz önce yanlış topa mı değdi?
        int groupBefore = playerGroup[currentPlayer];
        boolean wrongFirst = false;

        if (firstHit != null) {
            if (clearedAtStart) {
                wrongFirst = firstHit.number != 8;            // bitirdiyse: önce 8'e değmeli
            } else if (groupBefore == GROUP_NONE) {
                wrongFirst = firstHit.number == 8;            // masa açıksa: 8'e önce değmek faul
            } else {
                wrongFirst = groupOf(firstHit) != groupBefore;          // grubu varsa: kendi topuna değmeli
            }
        }
        boolean foul = scratched || firstHit == null || wrongFirst;           // beyaz girdi, hiçbir topa değmedi ya da önce yanlış topa değdi

        // --- 2) 8 numara girdi mi? ---
        boolean eightIn = false;
        for (Ball b : pocketedThisShot){
            if (b.number == 8) eightIn = true;
        }

        if (eightIn){
            gameOver = true;
            if (wasBreak) {
                winner = scratched ? 1 - currentPlayer : currentPlayer;   // break'te 8: kazanır (beyaz da girdiyse kaybeder)
                endReason = scratched ? "8-ball and cue ball on the break" : "8-ball on the break";
            } else if (clearedAtStart && !foul) {
                winner = currentPlayer;          // kurala uygun 8: kazandı
                endReason = "8-ball pocketed";
            } else {
                winner = 1 - currentPlayer;      // erken 8 ya da faul: rakip kazandı
                endReason = clearedAtStart ? "Foul on the 8-ball" : "8-ball pocketed too early";
            }
            return;
        }
        // --- 3) Grup ataması (masa açıksa) ---
        if (playerGroup[currentPlayer] == GROUP_NONE && !foul && !wasBreak) {
            for (Ball b : pocketedThisShot){
                int g = groupOf(b);
                if (g != GROUP_NONE){
                    playerGroup[currentPlayer] = g;
                    playerGroup[1 - currentPlayer] = (g == GROUP_SOLIDS) ? GROUP_STRIPES : GROUP_SOLIDS;
                    showMessage("Player " + (currentPlayer + 1) + ": " + groupName(g));
                    break;
                }
            }
        }

        // --- 4) Sıra kimde? ---
        int myGroup = playerGroup[currentPlayer];
        boolean pocketedOwn = false;
        for (Ball b : pocketedThisShot){
            if (myGroup != GROUP_NONE && groupOf(b) == myGroup) pocketedOwn = true;
        }
        // Break'te herhangi bir top sokan devam eder
        if (wasBreak) {
            for (Ball b : pocketedThisShot){
                if (b != cue) pocketedOwn = true;
            }
        }

        if (foul || !pocketedOwn) {
            currentPlayer = 1 - currentPlayer;      // sıra rakibe geçer
        }


        // --- 5) Faulde ball in hand ---
        if (foul) {
            cue.pocketed = true;
            cue.vx = 0;
            cue.vy = 0;
            if (scratched)             showMessage("Foul: cue ball pocketed — Ball in hand");
            else if (firstHit == null)              showMessage("Foul: no ball hit — Ball in hand");
            else                       showMessage("Foul: wrong ball first — Ball in hand");
        }
    }

    // Bu oyuncunun grubundaki bütün toplar cebe girdi mi?
    boolean groupCleared(int player){
        int group = playerGroup[player];
        if (group == GROUP_NONE) return false;      // henüz grubu yoksa bitirmiş sayılmaz

        for (Ball b : balls){
            if (groupOf(b) == group && !b.pocketed) return false;   // masada kendi topu kaldıysa
        }
        return true;
    }

    // Grubun ekranda görünecek adı
    static String groupName(int g){
        if (g == GROUP_SOLIDS)  return "Solids";
        if (g == GROUP_STRIPES) return "Stripes";
        return "Table open";
    }

    // Mesajı 2.5 saniyeliğine göster
    void showMessage(String text){
        message = text;
        messageUntil = System.currentTimeMillis() + 2500;
    }

    // Şu an gösterilecek bir mesaj var mı?
    boolean hasMessage(){
        return message != null && System.currentTimeMillis() < messageUntil;
    }

    // Yeni oyun: bütün durumu başlangıç değerlerine döndür
    void reset(){
        // kalıcı durum
        currentPlayer = 0;
        playerGroup[0] = GROUP_NONE;
        playerGroup[1] = GROUP_NONE;
        gameOver = false;
        winner = -1;
        endReason = "";
        isBreak = true;
        message = null;
        messageUntil = 0;

        // atış başına durum
        firstHit = null;
        shotInProgress = false;
        clearedAtStart = false;
        pocketedThisShot.clear();
    }
}