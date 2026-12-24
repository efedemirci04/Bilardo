# Bilardo

Android için iki oyunculu 8-ball bilardo oyunu. Tek cihazda sırayla oynanır.
Java ile yazıldı. Çizim `Canvas` ile, fizik ise oyunun kendi kodu ile yapılıyor.
Hiçbir oyun motoru kullanılmıyor.

## Özellikler

- **Fizik:** sürtünme, toplar arası çarpışma, bantlardan sekme ve cepler
- **Spin:** vuruş noktası seçiciyle follow, draw ve sağ/sol yan spin
- **Nişan yardımı:** hayalet top ve atıştan sonra topların gideceği yönü gösteren çizgiler
- **Görünüm:** ahşap çerçeveli masa, gölgeli ve parlamalı toplar, çektikçe geri giden isteka
- **8-ball kuralları:**
  - İlk topunu kurala uygun sokan oyuncu o grubu alır (düz 1–7 / çizgili 9–15)
  - Açılış atışında (break) top sokan oyuncu devam eder ama grup atanmaz
  - Kendi topunu sokan oyuncu tekrar atar, sokamazsa sıra rakibe geçer
  - Faul sayılanlar: beyazın cebe girmesi, hiçbir topa değmemesi, önce yanlış topa değmesi
  - Faulden sonra rakip beyazı masada istediği yere koyabilir (ball in hand)
  - Grubunu bitirip 8'i kurala uygun sokan kazanır. 8'i erken ya da faulle sokan kaybeder
  - Break'te 8'i sokan kazanır, beyaz da cebe girdiyse kaybeder
- **Oyun bilgisi:** sıranın kimde olduğu ve oyuncunun grubu masanın solunda görünür
- **Mesajlar:** fauller ve grup ataması kısa süreliğine masanın ortasında gösterilir
- **Oyun sonu:** kazanan ve oyunun bitiş sebebi gösterilir, ekrana dokununca yeni oyun başlar

## Nasıl oynanır

1. Masaya dokun ve parmağını beyaz topun gitmesini istediğin yönün tersine çek.
   Bıraktığında atış yapılır. Parmağın toptan ne kadar uzaktaysa atış o kadar sert olur.
2. Spin vermek için sağ alt köşedeki vuruş noktası seçicide beyaz topun neresine vurulacağını seç.
3. Faulden sonra beyazı parmağınla sürükleyip boş bir yere bırak. Top kırmızı
   görünüyorsa oraya bırakılamaz (başka bir topun ya da cebin üstünde).

## Proje yapısı

`app/src/main/java/com/efe/bilardo/` altında:

| Sınıf | Görevi |
|---|---|
| `MainActivity` | Uygulamayı başlatır, `TableView`'u ekrana koyar |
| `TableView` | Dokunuşları işler, atışı başlatır, diğer sınıfları birbirine bağlar |
| `GameState` | Oyun kuralları: sıra, gruplar, fauller, kazanan |
| `PhysicsEngine` | Hareket, çarpışma, bant, spin ve cepler |
| `Table` | Masa ölçüleri ve cep kontrolü |
| `Ball` | Tek bir topun konumu, hızı ve durumu |
| `BallRack` | Top renkleri ve başlangıç dizilişi |
| `SpinSelector` | Vuruş noktası seçici |
| `AimPredictor` | Hayalet top ve tahmin çizgisi hesapları |
| `TableRenderer` | Masa, toplar, nişan çizgileri ve isteka çizimi |
| `HudRenderer` | Arayüz çizimi: spin seçici, sıra bilgisi, mesajlar, oyun sonu ekranı |

## Çalıştırma

Gerekenler: Android Studio ve Android 7.0 (API 24) ya da üstü bir cihaz veya emülatör.

```
git clone https://github.com/efedemirci04/Bilardo.git
```

Projeyi Android Studio'da aç ve **Run** ile çalıştır. Komut satırından derlemek için:

```
./gradlew assembleDebug
```

## Yapılacaklar

- Ses efektleri
