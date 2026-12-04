package com.example.flappybird;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import java.util.ArrayList;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setContentView(new GameView(this));
    }

    @Override
    public void onBackPressed() {
        finishAffinity();
        System.exit(0);
    }

    static class Skin {
        int id, price, bodyColor, wingColor, beakColor;
        String name;
        boolean unlocked;

        Skin(int id, String name, int price, int bodyColor, int wingColor, int beakColor, boolean unlocked) {
            this.id = id;
            this.name = name;
            this.price = price;
            this.bodyColor = bodyColor;
            this.wingColor = wingColor;
            this.beakColor = beakColor;
            this.unlocked = unlocked;
        }
    }

    static class Level {
        int number, price, targetPipes, rewardCoins, skyColor, pipeGap, coinMult;
        float speed;
        String title;
        boolean unlocked, movingPipes;

        Level(int number, String title, int price, boolean unlocked, int targetPipes, int rewardCoins,
              int skyColor, float speed, int pipeGap, boolean movingPipes, int coinMult) {
            this.number = number;
            this.title = title;
            this.price = price;
            this.unlocked = unlocked;
            this.targetPipes = targetPipes;
            this.rewardCoins = rewardCoins;
            this.skyColor = skyColor;
            this.speed = speed;
            this.pipeGap = pipeGap;
            this.movingPipes = movingPipes;
            this.coinMult = coinMult;
        }
    }

    static class Pipe {
        float x, y, width, height;
        int moveDir;
        boolean isTop;

        Pipe(float x, float y, float width, float height, boolean isTop, int moveDir) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.isTop = isTop;
            this.moveDir = moveDir;
        }

        RectF getBounds() {
            return new RectF(x, y, x + width, y + height);
        }
    }

    static class Coin {
        float x, y, size = 22f;
        boolean collected = false;

        Coin(float x, float y) {
            this.x = x;
            this.y = y;
        }

        RectF getBounds() {
            return new RectF(x, y, x + size, y + size);
        }
    }

    static class GameView extends View {
        float boardWidth = 360f, boardHeight = 640f, groundHeight = 80f;

        enum GameState { START, SHOP, PLAYING, PAUSED, VICTORY, GAME_OVER }
        GameState state = GameState.START;
        boolean isArcadeMode = false;

        // 18 уникальных скинов
        Skin[] skins = {
                new Skin(0, "Классика", 0, Color.rgb(248, 200, 34), Color.rgb(255, 240, 150), Color.rgb(235, 90, 40), true),
                new Skin(1, "Кардинал", 10, Color.rgb(220, 45, 45), Color.rgb(170, 25, 25), Color.rgb(255, 180, 30), false),
                new Skin(2, "Ниндзя", 20, Color.rgb(45, 48, 55), Color.rgb(80, 85, 95), Color.rgb(235, 90, 40), false),
                new Skin(3, "Кибер-бот", 30, Color.rgb(45, 145, 235), Color.rgb(130, 215, 255), Color.rgb(180, 190, 200), false),
                new Skin(4, "Король", 40, Color.rgb(255, 195, 15), Color.rgb(255, 235, 120), Color.rgb(235, 90, 40), false),
                new Skin(5, "Токсик", 50, Color.rgb(90, 235, 40), Color.rgb(170, 255, 100), Color.rgb(40, 40, 40), false),
                new Skin(6, "Призрак", 60, Color.rgb(210, 235, 255), Color.rgb(240, 250, 255), Color.rgb(130, 180, 220), false),
                new Skin(7, "Демон", 75, Color.rgb(165, 20, 35), Color.rgb(110, 10, 20), Color.rgb(255, 140, 0), false),
                new Skin(8, "Ангел", 90, Color.rgb(250, 250, 255), Color.rgb(255, 245, 190), Color.rgb(255, 200, 60), false),
                new Skin(9, "Пират", 110, Color.rgb(135, 85, 50), Color.rgb(95, 55, 30), Color.rgb(235, 160, 40), false),
                new Skin(10, "Маг", 130, Color.rgb(125, 55, 200), Color.rgb(175, 110, 245), Color.rgb(255, 210, 50), false),
                new Skin(11, "Пингвин", 150, Color.rgb(35, 40, 50), Color.rgb(235, 240, 245), Color.rgb(255, 145, 20), false),
                new Skin(12, "Фламинго", 175, Color.rgb(255, 115, 175), Color.rgb(255, 175, 210), Color.rgb(50, 50, 60), false),
                new Skin(13, "Изумруд", 200, Color.rgb(20, 175, 110), Color.rgb(90, 235, 170), Color.rgb(255, 215, 40), false),
                new Skin(14, "Космонавт", 230, Color.rgb(235, 240, 245), Color.rgb(255, 120, 30), Color.rgb(120, 130, 140), false),
                new Skin(15, "Дракон", 270, Color.rgb(35, 120, 55), Color.rgb(215, 65, 30), Color.rgb(255, 80, 20), false),
                new Skin(16, "Лайм", 310, Color.rgb(130, 225, 70), Color.rgb(190, 250, 140), Color.rgb(255, 160, 30), false),
                new Skin(17, "Император", 350, Color.rgb(195, 25, 65), Color.rgb(255, 215, 60), Color.rgb(255, 190, 30), false)
        };
        int selectedSkin = 0, shopIndex = 0;

        // 18 отдельных уровней
        Level[] levels = {
                new Level(1, "1. Утро", 0, true, 8, 5, Color.rgb(135, 215, 235), -4.0f, 170, false, 1),
                new Level(2, "2. Полдень", 10, false, 10, 8, Color.rgb(112, 197, 206), -4.1f, 165, false, 1),
                new Level(3, "3. Закат", 20, false, 12, 10, Color.rgb(235, 130, 88), -4.2f, 160, true, 1),
                new Level(4, "4. Сумерки", 30, false, 14, 12, Color.rgb(125, 85, 155), -4.3f, 155, true, 1),
                new Level(5, "5. Ночь (x2)", 45, false, 15, 15, Color.rgb(22, 32, 64), -4.5f, 155, false, 2),
                new Level(6, "6. Пустыня", 60, false, 16, 18, Color.rgb(235, 195, 110), -4.6f, 150, false, 1),
                new Level(7, "7. Джунгли", 75, false, 18, 20, Color.rgb(55, 145, 85), -4.8f, 150, true, 1),
                new Level(8, "8. Океан", 95, false, 20, 22, Color.rgb(35, 125, 195), -5.0f, 145, true, 1),
                new Level(9, "9. Арктика (x2)", 115, false, 22, 25, Color.rgb(175, 225, 245), -5.1f, 145, false, 2),
                new Level(10, "10. Вулкан (x2)", 140, false, 24, 28, Color.rgb(145, 35, 25), -5.3f, 145, true, 2),
                new Level(11, "11. Кибер (x2)", 165, false, 25, 32, Color.rgb(25, 20, 55), -5.5f, 140, true, 2),
                new Level(12, "12. Космос (x2)", 195, false, 28, 35, Color.rgb(12, 14, 28), -5.7f, 140, true, 2),
                new Level(13, "13. Марс (x2)", 225, false, 30, 40, Color.rgb(185, 75, 45), -5.8f, 138, true, 2),
                new Level(14, "14. Матрица (x3)", 260, false, 32, 45, Color.rgb(10, 35, 15), -6.0f, 138, true, 3),
                new Level(15, "15. Бездна (x3)", 300, false, 35, 50, Color.rgb(18, 10, 25), -6.2f, 135, true, 3),
                new Level(16, "16. Туман (x3)", 340, false, 36, 55, Color.rgb(110, 130, 145), -6.3f, 135, true, 3),
                new Level(17, "17. Небула (x3)", 380, false, 38, 65, Color.rgb(75, 25, 110), -6.4f, 133, true, 3),
                new Level(18, "18. Олимп (x3)", 420, false, 40, 80, Color.rgb(245, 215, 130), -6.6f, 130, true, 3)
        };
        int selectedLevel = 0;

        int daySky = Color.rgb(112, 197, 206);
        int eveningSky = Color.rgb(235, 130, 88);
        int nightSky = Color.rgb(22, 32, 64);
        int currentSky = daySky;

        float birdX = boardWidth / 8f, birdY = boardHeight / 2f;
        float birdWidth = 34f, birdHeight = 24f;
        float velocityY = 0f, gravity = 0.85f, jumpForce = -11f;

        ArrayList<Pipe> pipes = new ArrayList<>();
        ArrayList<Coin> coinsList = new ArrayList<>();
        float pipeWidth = 64f, pipeHeight = 512f;
        long lastPipeTime = 0;

        int score = 0, bestArcadeScore = 0, totalCoins = 0, hoverTick = 0;

        SharedPreferences prefs;
        ToneGenerator toneGen;
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        RectF houseBtn = new RectF(12, 42, 64, 92);
        RectF pauseBtn = new RectF(boardWidth - 52, 42, boardWidth - 12, 82);
        RectF prevLvlBtn = new RectF(32, 200, 72, 244);
        RectF levelActionBtn = new RectF(76, 200, boardWidth - 76, 244);
        RectF nextLvlBtn = new RectF(boardWidth - 72, 200, boardWidth - 32, 244);
        RectF openShopBtn = new RectF(35, 258, boardWidth - 35, 298);
        RectF exitBtn = new RectF(95, 365, boardWidth - 95, 402);
        RectF pauseExitBtn = new RectF(95, boardHeight / 2f + 35, boardWidth - 95, boardHeight / 2f + 73);

        RectF prevSkinBtn = new RectF(40, 270, 90, 315);
        RectF nextSkinBtn = new RectF(boardWidth - 90, 270, boardWidth - 40, 315);
        RectF buySelectBtn = new RectF(65, 355, boardWidth - 65, 399);
        RectF closeShopBtn = new RectF(85, 420, boardWidth - 85, 458);

        public GameView(Context context) {
            super(context);
            prefs = context.getSharedPreferences("FlappyWorlds18Prefs", Context.MODE_PRIVATE);
            loadProgress();
            try { toneGen = new ToneGenerator(AudioManager.STREAM_MUSIC, 70); } catch (Exception ignored) {}
        }

        private void loadProgress() {
            bestArcadeScore = prefs.getInt("best_arcade", 0);
            totalCoins = prefs.getInt("total_coins", 0);
            selectedSkin = prefs.getInt("selected_skin", 0);
for (int i = 1; i < skins.length; i++) skins[i].unlocked = prefs.getBoolean("skin_" + i, false);
for (int i = 1; i < levels.length; i++) levels[i].unlocked = prefs.getBoolean("level_" + i, false);
if (selectedSkin >= skins.length || !skins[selectedSkin].unlocked) selectedSkin = 0;
shopIndex = selectedSkin;
}
private void saveProgress() {
SharedPreferences.Editor ed = prefs.edit();
ed.putInt("best_arcade", bestArcadeScore);
ed.putInt("total_coins", totalCoins);
ed.putInt("selected_skin", selectedSkin);
for (int i = 0; i < skins.length; i++) ed.putBoolean("skin_" + i, skins[i].unlocked);
for (int i = 0; i < levels.length; i++) ed.putBoolean("level_" + i, levels[i].unlocked);
ed.apply();
}
private void spawnPipes() {
int gap = isArcadeMode ? 155 : levels[selectedLevel].pipeGap;
boolean moving = isArcadeMode ? (score >= 10) : levels[selectedLevel].movingPipes;
float minVisible = 65f;
float maxTopY = boardHeight - groundHeight - gap - minVisible - pipeHeight;
float minTopY = minVisible - pipeHeight;
float randomPipeY = (float) (minTopY + Math.random() * (maxTopY - minTopY));
int moveDir = moving ? (Math.random() < 0.5 ? 1 : -1) : 0;
pipes.add(new Pipe(boardWidth, randomPipeY, pipeWidth, pipeHeight, true, moveDir));
pipes.add(new Pipe(boardWidth, randomPipeY + pipeHeight + gap, pipeWidth, pipeHeight, false, moveDir));
// В Аркаде монеты появляются реже (шанс 35%)
double coinChance = isArcadeMode ? 0.35 : 0.80;
if (Math.random() < coinChance) {
coinsList.add(new Coin(boardWidth + pipeWidth / 2f - 11f, randomPipeY + pipeHeight + gap / 2f - 11f));
}
lastPipeTime = System.currentTimeMillis();
}
private int blendColors(int c1, int c2, float ratio) {
ratio = Math.max(0f, Math.min(1f, ratio));
return Color.rgb(
(int) (Color.red(c1) * (1 - ratio) + Color.red(c2) * ratio),
(int) (Color.green(c1) * (1 - ratio) + Color.green(c2) * ratio),
(int) (Color.blue(c1) * (1 - ratio) + Color.blue(c2) * ratio)
);
}
private void updateGame() {
hoverTick++;
if (state == GameState.START || state == GameState.SHOP) {
birdY = (boardHeight / 2f) + (float) (Math.sin(hoverTick * 0.12) * 8);
return;
}
if (state != GameState.PLAYING) return;
if (System.currentTimeMillis() - lastPipeTime > 1550) spawnPipes();
float speed = isArcadeMode ? (-4f - Math.min(3.5f, (score / 5) * 0.7f)) : levels[selectedLevel].speed;
int coinReward = isArcadeMode ? 1 : levels[selectedLevel].coinMult;
velocityY += gravity;
birdY = Math.max(0f, birdY + velocityY);
RectF birdRect = new RectF(birdX + 3, birdY + 3, birdX + birdWidth - 3, birdY + birdHeight - 3);
for (int i = 0; i < pipes.size(); i += 2) {
Pipe top = pipes.get(i);
Pipe bottom = (i + 1 < pipes.size()) ? pipes.get(i + 1) : null;
float prevRight = top.x + top.width;
top.x += speed;
if (bottom != null) bottom.x += speed;
if (top.moveDir != 0 && bottom != null) {
if (top.y + top.height <= 60) top.moveDir = 1;
if (bottom.y >= boardHeight - groundHeight - 60) top.moveDir = -1;
top.y += top.moveDir;
bottom.y += top.moveDir;
}
if (prevRight >= birdX && top.x + top.width < birdX) {
score++;
if (isArcadeMode && score > bestArcadeScore) {
bestArcadeScore = score;
saveProgress();
}
if (!isArcadeMode && score >= levels[selectedLevel].targetPipes) {
totalCoins += levels[selectedLevel].rewardCoins;
saveProgress();
state = GameState.VICTORY;
playTone(ToneGenerator.TONE_PROP_ACK, 200);
return;
}
}
if (RectF.intersects(birdRect, top.getBounds()) ||
(bottom != null && RectF.intersects(birdRect, bottom.getBounds()))) {
state = GameState.GAME_OVER;
saveProgress();
playTone(ToneGenerator.TONE_PROP_NACK, 180);
}
}
for (Coin coin : coinsList) {
coin.x += speed;
if (!coin.collected && RectF.intersects(birdRect, coin.getBounds())) {
coin.collected = true;
totalCoins += coinReward;
saveProgress();
playTone(ToneGenerator.TONE_PROP_BEEP2, 70);
}
}
for (int i = pipes.size() - 1; i >= 0; i--) {
if (pipes.get(i).x + pipes.get(i).width < 0) pipes.remove(i);
}
for (int i = coinsList.size() - 1; i >= 0; i--) {
if (coinsList.get(i).x + coinsList.get(i).size < 0 || coinsList.get(i).collected) coinsList.remove(i);
}
if (birdY + birdHeight >= boardHeight - groundHeight) {
birdY = boardHeight - groundHeight - birdHeight;
state = GameState.GAME_OVER;
saveProgress();
playTone(ToneGenerator.TONE_PROP_NACK, 180);
}
}
private void playTone(int tone, int ms) {
if (toneGen != null) {
try { toneGen.startTone(tone, ms); } catch (Exception ignored) {}
}
}
@Override
protected void onDraw(Canvas c) {
super.onDraw(c);
updateGame();
c.save();
c.scale(getWidth() / boardWidth, getHeight() / boardHeight);
if (isArcadeMode) {
float cycle = score % 30f;
int target = (cycle < 10f) ? daySky : (cycle < 20f) ? eveningSky : nightSky;
currentSky = blendColors(currentSky, target, 0.03f);
} else {
currentSky = levels[selectedLevel].skyColor;
}
paint.setStyle(Paint.Style.FILL);
paint.setColor(currentSky);
c.drawRect(0, 0, boardWidth, boardHeight, paint);
if (Color.red(currentSky) < 95 && Color.blue(currentSky) < 125) {
paint.setColor(Color.argb(200, 255, 255, 220));
for (int i = 0; i < 14; i++) {
c.drawCircle((i * 53 + 20) % boardWidth, (i * 37 + 30) % 240, 2f, paint);
}
}
for (Pipe p : pipes) drawPipe(c, p);
for (Coin coin : coinsList) if (!coin.collected) drawCoin(c, coin);
drawGround(c);
if (state != GameState.SHOP) drawBirdAt(c, skins[selectedSkin], birdX, birdY, 1.0f, true);
drawUI(c);
c.restore();
postInvalidateDelayed(16);
}
private void drawCoin(Canvas c, Coin coin) {
float currentW = Math.max(8f, coin.size * (float) Math.abs(Math.cos(hoverTick * 0.1)));
float offsetX = (coin.size - currentW) / 2f;
RectF r = new RectF(coin.x + offsetX, coin.y, coin.x + offsetX + currentW, coin.y + coin.size);
paint.setStyle(Paint.Style.FILL);
paint.setColor(Color.rgb(255, 215, 0));
c.drawOval(r, paint);
paint.setStyle(Paint.Style.STROKE);
paint.setStrokeWidth(2f);
paint.setColor(Color.rgb(180, 130, 10));
c.drawOval(r, paint);
}
private void drawPipe(Canvas c, Pipe p) {
RectF rect = p.getBounds();
paint.setStyle(Paint.Style.FILL);
paint.setColor(Color.rgb(105, 180, 42));
c.drawRect(rect, paint);
paint.setStyle(Paint.Style.STROKE);
paint.setStrokeWidth(2f);
paint.setColor(Color.BLACK);
c.drawRect(rect, paint);
float capH = 24f;
float capTop = p.isTop ? (p.y + p.height - capH) : p.y;
RectF cap = new RectF(p.x - 4, capTop, p.x + p.width + 4, capTop + capH);
paint.setStyle(Paint.Style.FILL);
paint.setColor(Color.rgb(125, 205, 55));
c.drawRect(cap, paint);
paint.setStyle(Paint.Style.STROKE);
paint.setColor(Color.BLACK);
c.drawRect(cap, paint);
}
private void drawGround(Canvas c) {
float groundY = boardHeight - groundHeight;
paint.setStyle(Paint.Style.FILL);
paint.setColor(Color.rgb(222, 216, 149));
c.drawRect(0, groundY, boardWidth, boardHeight, paint);
paint.setColor(Color.rgb(115, 191, 46));
c.drawRect(0, groundY, boardWidth, groundY + 16, paint);
paint.setColor(Color.BLACK);
paint.setStrokeWidth(2f);
c.drawLine(0, groundY, boardWidth, groundY, paint);
}
private void drawHouseButton(Canvas c) {
paint.setStyle(Paint.Style.FILL);
paint.setColor(Color.argb(145, 0, 0, 0));
c.drawRoundRect(houseBtn, 14, 14, paint);
paint.setStyle(Paint.Style.STROKE);
paint.setStrokeWidth(2f);
paint.setColor(isArcadeMode ? Color.rgb(110, 200, 255) : Color.rgb(130, 235, 110));
c.drawRoundRect(houseBtn, 14, 14, paint);
float cx = houseBtn.centerX();
float topY = houseBtn.top + 6;
paint.setStyle(Paint.Style.FILL);
paint.setColor(isArcadeMode ? Color.rgb(70, 160, 240) : Color.rgb(220, 75, 65));
Path roof = new Path();
roof.moveTo(cx, topY);
roof.lineTo(cx - 13, topY + 11);
roof.lineTo(cx + 13, topY + 11);
roof.close();
c.drawPath(roof, paint);
paint.setColor(Color.rgb(245, 235, 210));
c.drawRect(cx - 9, topY + 11, cx + 9, topY + 24, paint);
paint.setColor(Color.rgb(140, 85, 45));
c.drawRect(cx - 3, topY + 16, cx + 3, topY + 24, paint);
paint.setTextSize(9f);
paint.setTextAlign(Paint.Align.CENTER);
paint.setColor(Color.WHITE);
c.drawText(isArcadeMode ? "АРКАДА" : "УРОВНИ", cx, houseBtn.bottom - 5, paint);
}
private void drawBirdAt(Canvas c, Skin s, float x, float y, float scale, boolean rotate) {
c.save();
c.translate(x + (birdWidth * scale) / 2f, y + (birdHeight * scale) / 2f);
if (rotate && state == GameState.PLAYING) {
c.rotate(Math.max(-25, Math.min(70, velocityY * 3.5f)));
}
c.scale(scale, scale);
c.translate(-birdWidth / 2f, -birdHeight / 2f);
paint.setStyle(Paint.Style.FILL);
if (s.id == 1 || s.id == 5 || s.id == 12 || s.id == 16) {
paint.setColor(s.bodyColor);
Path crest = new Path();
crest.moveTo(8, 2);
crest.lineTo(16, -8);
crest.lineTo(19, 3);
crest.close();
c.drawPath(crest, paint);
} else if (s.id == 2) {
paint.setColor(Color.rgb(210, 30, 30));
float wave = (hoverTick / 6) % 2 == 0 ? 0 : 3;
Path rib = new Path();
rib.moveTo(2, 6);
rib.lineTo(-10, 2 + wave);
rib.lineTo(3, 11);
rib.close();
c.drawPath(rib, paint);
} else if (s.id == 3) {
paint.setColor(Color.CYAN);
c.drawCircle(10, -8, 3, paint);
} else if (s.id == 4 || s.id == 13 || s.id == 17) {
paint.setColor(Color.rgb(255, 230, 40));
Path crown = new Path();
crown.moveTo(8, 2);
crown.lineTo(8, -7);
crown.lineTo(13, -2);
crown.lineTo(17, -8);
crown.lineTo(21, -2);
crown.lineTo(26, -7);
crown.lineTo(26, 2);
crown.close();
c.drawPath(crown, paint);
} else if (s.id == 6 || s.id == 8) {
paint.setStyle(Paint.Style.STROKE);
paint.setStrokeWidth(2.2f);
paint.setColor(Color.rgb(255, 235, 80));
c.drawOval(9, -8, 25, -3, paint);
paint.setStyle(Paint.Style.FILL);
} else if (s.id == 7 || s.id == 15) {
paint.setColor(Color.rgb(240, 220, 180));
Path h1 = new Path();
h1.moveTo(10, 2);
h1.lineTo(6, -9);
h1.lineTo(15, 1);
h1.close();
c.drawPath(h1, paint);
} else if (s.id == 9) {
paint.setColor(Color.rgb(30, 30, 35));
Path hat = new Path();
hat.moveTo(4, 3);
hat.lineTo(17, -8);
hat.lineTo(30, 3);
hat.close();
c.drawPath(hat, paint);
} else if (s.id == 10) {
paint.setColor(Color.rgb(75, 25, 135));
Path wiz = new Path();
wiz.moveTo(7, 2);
wiz.lineTo(15, -13);
wiz.lineTo(25, 2);
wiz.close();
c.drawPath(wiz, paint);
}
paint.setColor(s.bodyColor);
c.drawOval(0, 0, birdWidth, birdHeight, paint);
paint.setStyle(Paint.Style.STROKE);
paint.setStrokeWidth(2f);
paint.setColor(Color.BLACK);
c.drawOval(0, 0, birdWidth, birdHeight, paint);
paint.setStyle(Paint.Style.FILL);
if (s.id == 2) {
paint.setColor(Color.rgb(210, 30, 30));
c.drawRect(2, 4, 31, 9, paint);
}
if (s.id == 3) {
paint.setColor(Color.rgb(0, 255, 240));
c.drawRoundRect(18, 4, 31, 12, 4, 4, paint);
} else if (s.id == 9) {
paint.setColor(Color.BLACK);
c.drawCircle(24, 8, 5, paint);
paint.setStrokeWidth(2f);
c.drawLine(10, 5, 28, 8, paint);
} else {
paint.setColor(Color.WHITE);
c.drawCircle(24, 8, 5, paint);
paint.setColor(Color.BLACK);
c.drawCircle(26, 8, 2, paint);
}
if (s.id == 14) {
paint.setColor(Color.argb(110, 180, 240, 255));
c.drawOval(14, -1, 33, 17, paint);
}
paint.setColor(s.beakColor);
Path beak = new Path();
beak.moveTo(28, 12);
beak.lineTo(38, 16);
beak.lineTo(28, 20);
beak.close();
c.drawPath(beak, paint);
paint.setColor(s.wingColor);
float wingY = (velocityY < 0) ? 12 : 8;
c.drawOval(6, wingY, 20, wingY + 9, paint);
c.restore();
}
private void drawUI(Canvas c) {
paint.setStyle(Paint.Style.FILL);
paint.setTypeface(Typeface.DEFAULT_BOLD);
paint.setTextSize(15f);
paint.setTextAlign(Paint.Align.LEFT);
drawShadowText(c, "Рекорд Аркады: " + bestArcadeScore, 12, 26);
paint.setColor(Color.rgb(255, 215, 0));
c.drawCircle(boardWidth - 88, 21, 7.5f, paint);
drawShadowText(c, String.valueOf(totalCoins), boardWidth - 75, 26);
if (state != GameState.SHOP) drawHouseButton(c);
if (state == GameState.START) {
paint.setTextAlign(Paint.Align.CENTER);
paint.setTextSize(32f);
drawShadowText(c, isArcadeMode ? "АРКАДНЫЙ МИР" : "МИР УРОВНЕЙ", boardWidth / 2f, 130);
paint.setColor(Color.argb(135, 0, 0, 0));
c.drawRoundRect(25, 155, boardWidth - 25, 415, 20, 20, paint);
paint.setTextSize(12f);
paint.setColor(Color.rgb(210, 235, 255));
c.drawText("Нажмите на домик слева для смены мира", boardWidth / 2f, 180, paint);
if (isArcadeMode) {
paint.setColor(Color.rgb(70, 145, 220));
c.drawRoundRect(35, 200, boardWidth - 35, 244, 12, 12, paint);
paint.setColor(Color.WHITE);
paint.setTextSize(13f);
c.drawText("Бесконечно • Редкие монеты", boardWidth / 2f, 227, paint);
} else {
paint.setColor(Color.rgb(80, 95, 125));
c.drawRoundRect(prevLvlBtn, 10, 10, paint);
c.drawRoundRect(nextLvlBtn, 10, 10, paint);
paint.setColor(Color.WHITE);
paint.setTextSize(18f);
c.drawText("<", prevLvlBtn.centerX(), prevLvlBtn.centerY() + 6, paint);
c.drawText(">", nextLvlBtn.centerX(), nextLvlBtn.centerY() + 6, paint);
Level lvl = levels[selectedLevel];
String lvlLabel;
if (lvl.unlocked) {
paint.setColor(Color.rgb(255, 230, 90));
lvlLabel = lvl.title + " (" + lvl.targetPipes + " тр.)";
} else if (totalCoins >= lvl.price) {
paint.setColor(Color.rgb(255, 170, 40));
lvlLabel = lvl.title + " — Купить (" + lvl.price + ")";
} else {
paint.setColor(Color.rgb(160, 160, 160));
lvlLabel = lvl.title + " (" + lvl.price + " мон.)";
}
c.drawRoundRect(levelActionBtn, 10, 10, paint);
paint.setColor(Color.BLACK);
paint.setTextSize(12f);
c.drawText(lvlLabel, levelActionBtn.centerX(), levelActionBtn.top + 27, paint);
}
paint.setColor(Color.rgb(255, 195, 25));
c.drawRoundRect(openShopBtn, 12, 12, paint);
paint.setColor(Color.BLACK);
paint.setTextSize(14f);
c.drawText("МАГАЗИН СКИНОВ (" + skins.length + " шт.)", boardWidth / 2f, openShopBtn.top + 25, paint);
paint.setColor(Color.WHITE);
paint.setTextSize(16f);
c.drawText("Коснитесь экрана для старта", boardWidth / 2f, 340, paint);
paint.setColor(Color.rgb(210, 65, 65));
c.drawRoundRect(exitBtn, 12, 12, paint);
paint.setColor(Color.WHITE);
paint.setTextSize(14f);
c.drawText("ВЫХОД", exitBtn.centerX(), exitBtn.centerY() + 5, paint);
} else if (state == GameState.SHOP) {
paint.setColor(Color.argb(175, 0, 0, 0));
c.drawRect(0, 0, boardWidth, boardHeight, paint);
paint.setColor(Color.rgb(40, 45, 60));
c.drawRoundRect(25, 125, boardWidth - 25, 480, 24, 24, paint);
paint.setTextAlign(Paint.Align.CENTER);
paint.setTextSize(24f);
drawShadowText(c, "МАГАЗИН СКИНОВ", boardWidth / 2f, 165);
Skin viewSkin = skins[shopIndex];
paint.setTextSize(20f);
paint.setColor(Color.WHITE);
c.drawText(viewSkin.name + " (" + (shopIndex + 1) + "/" + skins.length + ")", boardWidth / 2f, 205, paint);
drawBirdAt(c, viewSkin, boardWidth / 2f - 34, 255, 2.0f, false);
paint.setColor(Color.rgb(80, 90, 115));
c.drawRoundRect(prevSkinBtn, 12, 12, paint);
c.drawRoundRect(nextSkinBtn, 12, 12, paint);
paint.setColor(Color.WHITE);
paint.setTextSize(22f);
c.drawText("<", prevSkinBtn.centerX(), prevSkinBtn.centerY() + 8, paint);
c.drawText(">", nextSkinBtn.centerX(), nextSkinBtn.centerY() + 8, paint);
String actionText;
if (selectedSkin == shopIndex) {
paint.setColor(Color.rgb(100, 180, 255));
actionText = "НАДЕТО ✔";
} else if (viewSkin.unlocked) {
paint.setColor(Color.rgb(115, 210, 70));
actionText = "ВЫБРАТЬ СКИН";
} else if (totalCoins >= viewSkin.price) {
paint.setColor(Color.rgb(255, 200, 40));
actionText = "КУПИТЬ ЗА " + viewSkin.price + " МОН.";
} else {
paint.setColor(Color.rgb(130, 130, 130));
actionText = "НУЖНО " + viewSkin.price + " МОН.";
}
c.drawRoundRect(buySelectBtn, 14, 14, paint);
paint.setColor(Color.BLACK);
paint.setTextSize(15f);
c.drawText(actionText, boardWidth / 2f, buySelectBtn.top + 28, paint);
paint.setColor(Color.rgb(220, 80, 80));
c.drawRoundRect(closeShopBtn, 12, 12, paint);
paint.setColor(Color.WHITE);
c.drawText("НАЗАД", boardWidth / 2f, closeShopBtn.top + 24, paint);
} else if (state == GameState.PLAYING) {
paint.setTextAlign(Paint.Align.CENTER);
paint.setTextSize(40f);
drawShadowText(c, isArcadeMode ? String.valueOf(score) : (score + " / " + levels[selectedLevel].targetPipes), boardWidth / 2f, 75);
paint.setColor(Color.argb(130, 0, 0, 0));
c.drawRoundRect(pauseBtn, 10, 10, paint);
paint.setColor(Color.WHITE);
paint.setTextSize(20f);
c.drawText("||", pauseBtn.centerX(), pauseBtn.centerY() + 7, paint);
} else if (state == GameState.PAUSED) {
paint.setColor(Color.argb(150, 0, 0, 0));
c.drawRect(0, 0, boardWidth, boardHeight, paint);
paint.setTextAlign(Paint.Align.CENTER);
paint.setTextSize(34f);
drawShadowText(c, "ПАУЗА", boardWidth / 2f, boardHeight / 2f - 15);
paint.setTextSize(16f);
c.drawText("Нажмите выше, чтобы продолжить", boardWidth / 2f, boardHeight / 2f + 18, paint);
paint.setColor(Color.rgb(210, 65, 65));
c.drawRoundRect(pauseExitBtn, 12, 12, paint);
paint.setColor(Color.WHITE);
paint.setTextSize(14f);
c.drawText("ВЫЙТИ ИЗ ИГРЫ", pauseExitBtn.centerX(), pauseExitBtn.centerY() + 5, paint);
} else if (state == GameState.VICTORY) {
Level lvl = levels[selectedLevel];
paint.setColor(Color.argb(165, 0, 0, 0));
c.drawRoundRect(30, boardHeight / 2f - 95, boardWidth - 30, boardHeight / 2f + 95, 20, 20, paint);
paint.setTextAlign(Paint.Align.CENTER);
paint.setTextSize(26f);
paint.setColor(Color.rgb(120, 240, 100));
c.drawText("УРОВЕНЬ ПРОЙДЕН!", boardWidth / 2f, boardHeight / 2f - 45, paint);
paint.setTextSize(18f);
paint.setColor(Color.WHITE);
c.drawText("Награда: +" + lvl.rewardCoins + " монет", boardWidth / 2f, boardHeight / 2f - 5, paint);
paint.setTextSize(15f);
paint.setColor(Color.rgb(255, 225, 80));
c.drawText("Нажмите для возврата в меню", boardWidth / 2f, boardHeight / 2f + 50, paint);
} else if (state == GameState.GAME_OVER) {
paint.setColor(Color.argb(165, 0, 0, 0));
c.drawRoundRect(30, boardHeight / 2f - 95, boardWidth - 30, boardHeight / 2f + 95, 20, 20, paint);
paint.setTextAlign(Paint.Align.CENTER);
paint.setTextSize(28f);
drawShadowText(c, "GAME OVER", boardWidth / 2f, boardHeight / 2f - 50);
paint.setTextSize(18f);
drawShadowText(c, "Счет: " + score + "  |  Монеты: " + totalCoins, boardWidth / 2f, boardHeight / 2f - 15);
paint.setTextSize(14f);
paint.setColor(Color.LTGRAY);
c.drawText("Домик сверху — сменить мир", boardWidth / 2f, boardHeight / 2f + 20, paint);
paint.setTextSize(16f);
paint.setColor(Color.WHITE);
c.drawText("Нажмите ниже для рестарта", boardWidth / 2f, boardHeight / 2f + 60, paint);
}
}
private void drawShadowText(Canvas c, String text, float x, float y) {
paint.setColor(Color.BLACK);
c.drawText(text, x + 2, y + 2, paint);
paint.setColor(Color.WHITE);
c.drawText(text, x, y, paint);
}
@Override
public boolean onTouchEvent(MotionEvent event) {
if (event.getAction() == MotionEvent.ACTION_DOWN) {
float tx = event.getX() * (boardWidth / getWidth());
float ty = event.getY() * (boardHeight / getHeight());
if (state == GameState.SHOP) {
if (prevSkinBtn.contains(tx, ty)) {
shopIndex = (shopIndex - 1 + skins.length) % skins.length;
} else if (nextSkinBtn.contains(tx, ty)) {
shopIndex = (shopIndex + 1) % skins.length;
} else if (buySelectBtn.contains(tx, ty)) {
Skin s = skins[shopIndex];
if (s.unlocked) {
selectedSkin = shopIndex;
saveProgress();
playTone(ToneGenerator.TONE_PROP_BEEP, 60);
} else if (totalCoins >= s.price) {
totalCoins -= s.price;
s.unlocked = true;
selectedSkin = shopIndex;
saveProgress();
playTone(ToneGenerator.TONE_PROP_ACK, 120);
} else {
playTone(ToneGenerator.TONE_PROP_NACK, 100);
}
} else if (closeShopBtn.contains(tx, ty)) {
state = GameState.START;
}
return true;
}
if (state == GameState.PAUSED) {
if (pauseExitBtn.contains(tx, ty)) {
((Activity) getContext()).finishAffinity();
System.exit(0);
return true;
}
state = GameState.PLAYING;
lastPipeTime = System.currentTimeMillis();
return true;
}
if (houseBtn.contains(tx, ty)) {
isArcadeMode = !isArcadeMode;
pipes.clear();
coinsList.clear();
score = 0;
velocityY = 0;
birdY = boardHeight / 2f;
state = GameState.START;
playTone(ToneGenerator.TONE_PROP_BEEP2, 80);
return true;
}
if (state == GameState.PLAYING) {
if (pauseBtn.contains(tx, ty)) {
state = GameState.PAUSED;
return true;
}
velocityY = jumpForce;
playTone(ToneGenerator.TONE_PROP_BEEP, 50);
} else if (state == GameState.START) {
if (exitBtn.contains(tx, ty)) {
((Activity) getContext()).finishAffinity();
System.exit(0);
return true;
}
if (!isArcadeMode) {
if (prevLvlBtn.contains(tx, ty)) {
selectedLevel = (selectedLevel - 1 + levels.length) % levels.length;
playTone(ToneGenerator.TONE_PROP_BEEP, 40);
return true;
}
if (nextLvlBtn.contains(tx, ty)) {
selectedLevel = (selectedLevel + 1) % levels.length;
playTone(ToneGenerator.TONE_PROP_BEEP, 40);
return true;
}
if (levelActionBtn.contains(tx, ty)) {
Level cur = levels[selectedLevel];
if (!cur.unlocked && totalCoins >= cur.price) {
totalCoins -= cur.price;
cur.unlocked = true;
saveProgress();
playTone(ToneGenerator.TONE_PROP_ACK, 120);
} else {
selectedLevel = (selectedLevel + 1) % levels.length;
playTone(ToneGenerator.TONE_PROP_BEEP, 40);
}
return true;
}
}
if (openShopBtn.contains(tx, ty)) {
shopIndex = selectedSkin;
state = GameState.SHOP;
return true;
}
startNewRun();
} else if (state == GameState.VICTORY) {
state = GameState.START;
} else if (state == GameState.GAME_OVER) {
startNewRun();
}
}
return true;
}
private void startNewRun() {
if (!isArcadeMode && !levels[selectedLevel].unlocked) {
if (totalCoins >= levels[selectedLevel].price) {
totalCoins -= levels[selectedLevel].price;
levels[selectedLevel].unlocked = true;
saveProgress();
} else {
selectedLevel = 0;
}
}
birdY = boardHeight / 2f;
velocityY = jumpForce;
pipes.clear();
coinsList.clear();
score = 0;
currentSky = daySky;
state = GameState.PLAYING;
spawnPipes();
playTone(ToneGenerator.TONE_PROP_BEEP, 50);
}
}
}
