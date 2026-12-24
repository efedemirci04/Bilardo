package com.efe.bilardo;

import java.util.ArrayList;
import java.util.List;

// 8-ball kuralları: sıra, grup ataması, fauller ve kazanan.
// Atış sırasında olanları toplar, toplar durunca karar verir.
public class GameState {

    static final int GROUP_NONE    = 0;   // henüz atanmadı (masa açık)
    static final int GROUP_SOLIDS  = 1;   // düz: 1–7
    static final int GROUP_STRIPES = 2;   // çizgili: 9–15

    Ball[] balls;
    Ball cue;
    // Atış başındaki durum: son topuyla 8'i aynı atışta sokan oyuncu 8'i erken sokmuş sayılır
    boolean clearedAtStart = false;

    // Oyun boyunca süren durum
    int currentPlayer = 0;                      // sıra kimde: 0 ya da 1
    int[] playerGroup = {GROUP_NONE, GROUP_NONE};
    boolean gameOver = false;
    int winner = -1;                            // -1 = henüz yok
    String message = null;
    long messageUntil = 0;      // mesajın kaybolacağı zaman (milisaniye)
    boolean isBreak = true;     // bir sonraki atış açılış atışı mı
    String endReason = "";

    // Her atışta sıfırlanan durum
    Ball firstHit = null;                       // beyazın ilk değdiği top
    boolean shotInProgress = false;
    List<Ball> pocketedThisShot = new ArrayList<>();

    static int groupOf(Ball b){
        if (b.number >= 1 && b.number <= 7) return GROUP_SOLIDS;
        if (b.number >= 9 && b.number <= 15) return GROUP_STRIPES;
        return GROUP_NONE;    // beyaz (0) ve 8 numara hiçbir gruba ait değil
    }

    // PhysicsEngine çağırır. Faul için yalnızca ilk temas önemli, sonrakiler yok sayılır
    void onCueHit(Ball b){
        if (firstHit == null) firstHit = b;
    }

    // PhysicsEngine çağırır
    void onPocketed(Ball b){
        pocketedThisShot.add(b);
    }

    // TableView atış anında çağırır
    void startShot(){
        firstHit = null;
        pocketedThisShot.clear();
        shotInProgress = true;
        clearedAtStart = groupCleared(currentPlayer);
    }

    // TableView bütün toplar durunca çağırır: faul, kazanan, grup ve sıra bu sırayla belirlenir
    void endShot(){
        shotInProgress = false;
        boolean wasBreak = isBreak;
        isBreak = false;
        boolean scratched = pocketedThisShot.contains(cue);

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
        boolean foul = scratched || firstHit == null || wrongFirst;

        // 8 numara cebe girdiyse oyun her durumda biter, kalan kurallara bakılmaz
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

        // Masa açıkken kurala uygun sokulan ilk top grubu belirler (break hariç)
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

        // Kendi topunu sokan devam eder; grup az önce atandıysa o top da sayılır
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
            currentPlayer = 1 - currentPlayer;
        }

        // Beyaz cepte sayılınca TableView yerleştirme moduna geçer (ball in hand)
        if (foul) {
            cue.pocketed = true;
            cue.vx = 0;
            cue.vy = 0;
            if (scratched)             showMessage("Foul: cue ball pocketed — Ball in hand");
            else if (firstHit == null)              showMessage("Foul: no ball hit — Ball in hand");
            else                       showMessage("Foul: wrong ball first — Ball in hand");
        }
    }

    // Bitirdiyse sıra 8 numarada
    boolean groupCleared(int player){
        int group = playerGroup[player];
        if (group == GROUP_NONE) return false;      // henüz grubu yoksa bitirmiş sayılmaz

        for (Ball b : balls){
            if (groupOf(b) == group && !b.pocketed) return false;
        }
        return true;
    }

    static String groupName(int g){
        if (g == GROUP_SOLIDS)  return "Solids";
        if (g == GROUP_STRIPES) return "Stripes";
        return "Table open";
    }

    // Mesaj 2.5 saniye ekranda kalır
    void showMessage(String text){
        message = text;
        messageUntil = System.currentTimeMillis() + 2500;
    }

    boolean hasMessage(){
        return message != null && System.currentTimeMillis() < messageUntil;
    }

    // Yeni oyunda aynı nesne kullanılır, önceki oyundan bir şey kalmamalı
    void reset(){
        currentPlayer = 0;
        playerGroup[0] = GROUP_NONE;
        playerGroup[1] = GROUP_NONE;
        gameOver = false;
        winner = -1;
        endReason = "";
        isBreak = true;
        message = null;
        messageUntil = 0;

        firstHit = null;
        shotInProgress = false;
        clearedAtStart = false;
        pocketedThisShot.clear();
    }
}
