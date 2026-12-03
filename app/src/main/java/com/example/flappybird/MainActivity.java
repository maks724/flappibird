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

    static class GameView extends View {
        float boardWidth = 360f;
        float boardHeight = 640f;
        float groundHeight = 80f;

        enum GameState { START, PLAYING, PAUSED, GAME_OVER }
        GameState state = GameState.START;

        int difficulty = 2;
        String[] diffNames = {"", "ЛЕГКО", "НОРМА", "СЛОЖНО"};

        float birdX = boardWidth / 8f;
        float birdY = boardHeight / 2f;
        float birdWidth = 34f;
        float birdHeight = 24f;

        float velocityY = 0f;
        float gravity = 0.85f;
        float jumpForce = -11f;
        float baseVelocityX = -4f;
        float currentVelocityX = -4f;

        ArrayList<RectF> pipes = new ArrayList<>();
        float pipeWidth = 64f;
        float pipeHeight = 512f;
        float openingSpace = boardHeight / 4f;
        long lastPipeTime = 0;

        double score = 0;
        int bestScore = 0;
        float groundOffset = 0;
        int hoverTick = 0;

        SharedPreferences prefs;
        ToneGenerator toneGen;
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        int daySky = Color.rgb(112, 197, 206);
        int eveningSky = Color.rgb(235, 130, 88);
        int nightSky = Color.rgb(22, 32, 64);
        int currentSky = daySky;

        float[][] stars = {
                {45, 60}, {110, 40}, {180, 75}, {260, 45}, {310, 90},
                {75, 130}, {150, 115}, {230, 140}, {295, 165}, {30, 180}
        };

        RectF pauseBtnRect = new RectF(boardWidth - 52, 42, boardWidth - 12, 82);
        RectF diffBtnRect = new RectF(55, 225, boardWidth - 55, 275);

        public GameView(Context context) {
            super(context);
            prefs = context.getSharedPreferences("FlappyPrefs", Context.MODE_PRIVATE);
            bestScore = prefs.getInt("best_score", 0);
            try {
                toneGen = new ToneGenerator(AudioManager.STREAM_MUSIC, 70);
            } catch (Exception ignored) {}
            applyDifficulty(2);
        }

        private void applyDifficulty(int level) {
            difficulty = level;
            if (level == 1) {
                baseVelocityX = -3.2f;
                openingSpace = boardHeight / 3.1f;
            } else if (level == 2) {
                baseVelocityX = -4.0f;
                openingSpace = boardHeight / 3.8f;
            } else {
                baseVelocityX = -4.8f;
                openingSpace = boardHeight / 4.6f;
            }
            currentVelocityX = baseVelocityX;
        }

        private void spawnPipes() {
            float minVisible = 60f;
            float maxTopY = boardHeight - groundHeight - openingSpace - minVisible - pipeHeight;
            float minTopY = minVisible - pipeHeight;
            float randomPipeY = (float) (minTopY + Math.random() * (maxTopY - minTopY));

            pipes.add(new RectF(boardWidth, randomPipeY, boardWidth + pipeWidth, randomPipeY + pipeHeight));
            pipes.add(new RectF(boardWidth, randomPipeY + pipeHeight + openingSpace,
                    boardWidth + pipeWidth, randomPipeY + pipeHeight * 2 + openingSpace));
            lastPipeTime = System.currentTimeMillis();
        }

        private int blendColors(int c1, int c2, float ratio) {
            ratio = Math.max(0f, Math.min(1f, ratio));
            int r = (int) (Color.red(c1) * (1 - ratio) + Color.red(c2) * ratio);
            int g = (int) (Color.green(c1) * (1 - ratio) + Color.green(c2) * ratio);
            int b = (int) (Color.blue(c1) * (1 - ratio) + Color.blue(c2) * ratio);
            return Color.rgb(r, g, b);
        }

        private void updateSkyColor() {
            float cycle = (float) (score % 30.0);
            int target = (cycle < 10f) ? daySky : (cycle < 20f) ? eveningSky : nightSky;
            currentSky = blendColors(currentSky, target, 0.03f);
        }

        private void updateGame() {
            updateSkyColor();

            if (state == GameState.START) {
                hoverTick++;
                birdY = (boardHeight / 2f) + (float) (Math.sin(hoverTick * 0.12) * 8);
                groundOffset = (groundOffset + baseVelocityX) % 20;
                return;
            }

            if (state != GameState.PLAYING) return;

            if (System.currentTimeMillis() - lastPipeTime > 1550) {
                spawnPipes();
            }

            float speedBonus = Math.min(3.5f, (int) (score / 5) * 0.7f);
            currentVelocityX = baseVelocityX - speedBonus;

            velocityY += gravity;
            birdY += velocityY;
            if (birdY < 0) birdY = 0;

            groundOffset = (groundOffset + currentVelocityX) % 20;
            RectF birdRect = new RectF(birdX + 3, birdY + 3, birdX + birdWidth - 3, birdY + birdHeight - 3);

            for (int i = 0; i < pipes.size(); i++) {
                RectF pipe = pipes.get(i);
                float prevRight = pipe.right;
                pipe.left += currentVelocityX;
                pipe.right += currentVelocityX;

                if (prevRight >= birdX && pipe.right < birdX) {
                    score += 0.5;
                    if ((int) score > bestScore) {
                        bestScore = (int) score;
                        prefs.edit().putInt("best_score", bestScore).apply();
                    }
                }

                if (RectF.intersects(birdRect, pipe)) {
                    triggerGameOver();
                }
            }

            for (int i = pipes.size() - 1; i >= 0; i--) {
                if (pipes.get(i).right < 0) pipes.remove(i);
            }

            if (birdY + birdHeight >= boardHeight - groundHeight) {
                birdY = boardHeight - groundHeight - birdHeight;
                triggerGameOver();
            }
        }

        private void triggerGameOver() {
            if (state != GameState.GAME_OVER) {
                state = GameState.GAME_OVER;
                if (toneGen != null) toneGen.startTone(ToneGenerator.TONE_PROP_NACK, 180);
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            updateGame();

            float scaleX = getWidth() / boardWidth;
            float scaleY = getHeight() / boardHeight;
            canvas.save();
            canvas.scale(scaleX, scaleY);

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(currentSky);
            canvas.drawRect(0, 0, boardWidth, boardHeight, paint);

            if (Color.red(currentSky) < 90 && Color.blue(currentSky) < 120) {
                paint.setColor(Color.argb(210, 255, 255, 220));
                for (float[] s : stars) canvas.drawCircle(s[0], s[1], 2f, paint);
                paint.setColor(Color.rgb(250, 245, 200));
                canvas.drawCircle(boardWidth - 65, 80, 18, paint);
                paint.setColor(currentSky);
                canvas.drawCircle(boardWidth - 57, 75, 16, paint);
            }

            paint.setColor(Color.argb(130, 255, 255, 255));
            canvas.drawOval(40, 100, 130, 140, paint);
            canvas.drawOval(70, 85, 140, 130, paint);
            canvas.drawOval(220, 160, 320, 205, paint);

            for (int i = 0; i < pipes.size(); i++) {
                drawPipe(canvas, pipes.get(i), i % 2 == 0);
            }

            drawGround(canvas);
            drawBird(canvas);
            drawUI(canvas);

            canvas.restore();
            postInvalidateDelayed(16);
        }

        private void drawPipe(Canvas c, RectF pipe, boolean isTop) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.rgb(105, 180, 42));
            c.drawRect(pipe, paint);

            paint.setColor(Color.rgb(156, 230, 89));
            c.drawRect(pipe.left + 6, pipe.top, pipe.left + 14, pipe.bottom, paint);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2f);
            paint.setColor(Color.BLACK);
            c.drawRect(pipe, paint);

            float capH = 26f;
            float over = 4f;
            float capTop = isTop ? (pipe.bottom - capH) : pipe.top;
            RectF cap = new RectF(pipe.left - over, capTop, pipe.right + over, capTop + capH);

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.rgb(105, 180, 42));
            c.drawRect(cap, paint);
            paint.setColor(Color.rgb(156, 230, 89));
            c.drawRect(cap.left + 6, cap.top + 2, cap.left + 14, cap.bottom - 2, paint);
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

        private void drawBird(Canvas c) {
            c.save();
            float angle = (state == GameState.START) ? 0 : Math.max(-25, Math.min(70, velocityY * 3.5f));
            c.rotate(angle, birdX + birdWidth / 2f, birdY + birdHeight / 2f);

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.rgb(248, 200, 34));
            c.drawOval(birdX, birdY, birdX + birdWidth, birdY + birdHeight, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2f);
            paint.setColor(Color.BLACK);
            c.drawOval(birdX, birdY, birdX + birdWidth, birdY + birdHeight, paint);

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.WHITE);
            c.drawCircle(birdX + 24, birdY + 8, 5, paint);
            paint.setColor(Color.BLACK);
            c.drawCircle(birdX + 26, birdY + 8, 2, paint);

            paint.setColor(Color.rgb(235, 90, 40));
            Path beak = new Path();
            beak.moveTo(birdX + 28, birdY + 12);
            beak.lineTo(birdX + 38, birdY + 16);
            beak.lineTo(birdX + 28, birdY + 20);
            beak.close();
            c.drawPath(beak, paint);

            paint.setColor(Color.rgb(255, 240, 150));
            float wingY = (velocityY < 0) ? birdY + 12 : birdY + 8;
            c.drawOval(birdX + 6, wingY, birdX + 20, wingY + 9, paint);

            c.restore();
        }

        private void drawUI(Canvas c) {
            paint.setStyle(Paint.Style.FILL);
            paint.setTextSize(18f);
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setTextAlign(Paint.Align.LEFT);
            drawShadowText(c, "Рекорд: " + bestScore, 14, 30);

            if (state == GameState.START) {
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setTextSize(38f);
                drawShadowText(c, "FLAPPY BIRD", boardWidth / 2f, 150);

                paint.setColor(Color.argb(130, 0, 0, 0));
                c.drawRoundRect(35, 190, boardWidth - 35, 345, 20, 20, paint);

                paint.setColor(Color.argb(180, 255, 210, 50));
                c.drawRoundRect(diffBtnRect, 12, 12, paint);
                paint.setColor(Color.BLACK);
                paint.setTextSize(18f);
                c.drawText("Сложность: " + diffNames[difficulty] + " ↻", boardWidth / 2f, 257, paint);

                paint.setColor(Color.WHITE);
                paint.setTextSize(17f);
                c.drawText("Коснитесь экрана для взлета", boardWidth / 2f, 315, paint);

            } else if (state == GameState.PLAYING) {
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setTextSize(44f);
                drawShadowText(c, String.valueOf((int) score), boardWidth / 2f, 80);

                paint.setColor(Color.argb(130, 0, 0, 0));
                c.drawRoundRect(pauseBtnRect, 10, 10, paint);
                paint.setColor(Color.WHITE);
                paint.setTextSize(20f);
                c.drawText("||", pauseBtnRect.centerX(), pauseBtnRect.centerY() + 7, paint);

            } else if (state == GameState.PAUSED) {
                paint.setColor(Color.argb(150, 0, 0, 0));
                c.drawRect(0, 0, boardWidth, boardHeight, paint);
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setTextSize(36f);
                drawShadowText(c, "ПАУЗА", boardWidth / 2f, boardHeight / 2f - 10);
                paint.setTextSize(18f);
                c.drawText("Нажмите, чтобы продолжить", boardWidth / 2f, boardHeight / 2f + 30, paint);

            } else if (state == GameState.GAME_OVER) {
                paint.setColor(Color.argb(165, 0, 0, 0));
                c.drawRoundRect(35, boardHeight / 2f - 95, boardWidth - 35, boardHeight / 2f + 95, 20, 20, paint);

                paint.setTextAlign(Paint.Align.CENTER);
                paint.setTextSize(30f);
                drawShadowText(c, "GAME OVER", boardWidth / 2f, boardHeight / 2f - 45);

                paint.setTextSize(20f);
                drawShadowText(c, "Счет: " + (int) score + "   Рекорд: " + bestScore, boardWidth / 2f, boardHeight / 2f - 5);

                paint.setColor(Color.argb(180, 255, 210, 50));
                c.drawRoundRect(55, boardHeight / 2f + 12, boardWidth - 55, boardHeight / 2f + 48, 10, 10, paint);
                paint.setColor(Color.BLACK);
                paint.setTextSize(16f);
                c.drawText("Сложность: " + diffNames[difficulty] + " ↻", boardWidth / 2f, boardHeight / 2f + 35, paint);

                paint.setColor(Color.WHITE);
                paint.setTextSize(17f);
                c.drawText("Нажмите ниже для рестарта", boardWidth / 2f, boardHeight / 2f + 78, paint);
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
                float touchX = event.getX() * (boardWidth / getWidth());
                float touchY = event.getY() * (boardHeight / getHeight());

                if (state == GameState.PLAYING) {
                    if (pauseBtnRect.contains(touchX, touchY)) {
                        state = GameState.PAUSED;
                        return true;
                    }
                    velocityY = jumpForce;
                    if (toneGen != null) toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 50);

                } else if (state == GameState.PAUSED) {
                    state = GameState.PLAYING;
                    lastPipeTime = System.currentTimeMillis();

                } else if (state == GameState.START) {
                    if (diffBtnRect.contains(touchX, touchY)) {
                        applyDifficulty(difficulty % 3 + 1);
                        return true;
                    }
                    startNewRun();

                } else if (state == GameState.GAME_OVER) {
                    RectF overDiffRect = new RectF(55, boardHeight / 2f + 12, boardWidth - 55, boardHeight / 2f + 48);
                    if (overDiffRect.contains(touchX, touchY)) {
                        applyDifficulty(difficulty % 3 + 1);
                        return true;
                    }
                    startNewRun();
                }
            }
            return true;
        }

        private void startNewRun() {
            birdY = boardHeight / 2f;
            velocityY = jumpForce;
            pipes.clear();
            score = 0;
            currentSky = daySky;
            currentVelocityX = baseVelocityX;
            state = GameState.PLAYING;
            spawnPipes();
            if (toneGen != null) toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 50);
        }
    }
}
