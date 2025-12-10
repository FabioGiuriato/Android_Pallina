package com.example.pallina_facile;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.CountDownTimer;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

public class GameView extends View {

    private float ballX, ballY;
    private float speedX = 0, speedY = 0;
    private float accelX, accelY;
    private float radius = 35f;

    private List<float[]> collectibles = new ArrayList<>();
    private float collectRadius = 28;

    private List<RectF> walls = new ArrayList<>();

    private Paint ballPaint, wallPaint, collectiblePaint, textPaint;

    private int timeLeft = 30;
    private boolean timerStarted = false;
    private boolean giocoInCorso = true;  // stato del gioco
    private String gameMessage = "";       // messaggio vittoria/sconfitta

    public GameView(Context context) {
        super(context);

        ballPaint = new Paint();
        ballPaint.setColor(Color.MAGENTA);
        ballPaint.setAntiAlias(true);

        wallPaint = new Paint();
        wallPaint.setColor(Color.rgb(40, 40, 40));

        collectiblePaint = new Paint();
        collectiblePaint.setColor(Color.rgb(255, 140, 0));
        collectiblePaint.setAntiAlias(true);

        textPaint = new Paint();
        textPaint.setColor(Color.BLACK);
        textPaint.setTextSize(80f);
        textPaint.setAntiAlias(true);
    }

    public void updateAcceleration(float ax, float ay) {
        if (!giocoInCorso) return;  // blocca il gioco se finito

        accelX = ax;
        accelY = ay;

        if (!timerStarted) startTimer();
        invalidate();
    }

    private void startTimer() {
        timerStarted = true;

        new CountDownTimer(30000, 1000) {
            public void onTick(long ms) {
                timeLeft = (int)(ms / 1000);
            }

            public void onFinish() {
                timeLeft = 0;
                if (collectibles.size() > 0) {
                    giocoInCorso = false;
                    gameMessage = "HAI PERSO!";
                }
            }
        }.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (ballX == 0 && ballY == 0) {
            ballX = getWidth() / 6f;
            ballY = getHeight() / 6f;
            createMaze();
            createCollectibles();
        }

        canvas.drawColor(Color.WHITE);

        drawWalls(canvas);
        drawCollectibles(canvas);

        if (giocoInCorso) {
            updateBallPhysics();
        }

        drawBall(canvas);
        drawTimer(canvas);

        if (!giocoInCorso && !gameMessage.isEmpty()) {
            // Mostra messaggio di fine gioco
            canvas.drawText(gameMessage, getWidth()/2f - 200, getHeight()/2f, textPaint);
        }

        invalidate();
    }

    private void createMaze() {
        walls.clear();
        walls.add(new RectF(200, 200, 800, 240));
        walls.add(new RectF(200, 400, 240, 1000));
        walls.add(new RectF(400, 600, 1000, 640));
        walls.add(new RectF(600, 200, 640, 800));
    }

    private void createCollectibles() {
        collectibles.clear();
        collectibles.add(new float[]{300, 300});
        collectibles.add(new float[]{900, 300});
        collectibles.add(new float[]{300, 900});
        collectibles.add(new float[]{900, 900});
    }

    private void drawWalls(Canvas canvas) {
        for (RectF r : walls) canvas.drawRect(r, wallPaint);
    }

    private void drawCollectibles(Canvas canvas) {
        for (float[] c : collectibles)
            canvas.drawCircle(c[0], c[1], collectRadius, collectiblePaint);
    }

    private void drawBall(Canvas canvas) {
        canvas.drawCircle(ballX, ballY, radius, ballPaint);
    }

    private void drawTimer(Canvas canvas) {
        canvas.drawText("Tempo: " + timeLeft, 40, 90, textPaint);
    }

    private void updateBallPhysics() {

        // Aggiunge accelerazione
        speedX += accelX;
        speedY += accelY;

        // Attrito
        speedX *= 0.90f;
        speedY *= 0.90f;

        float nextX = ballX + speedX;
        float nextY = ballY + speedY;

        // Bordi
        if (nextX < radius) { ballX = radius; speedX = -speedX*0.55f; }
        else if (nextX > getWidth()-radius) { ballX = getWidth()-radius; speedX = -speedX*0.55f; }
        else ballX = nextX;

        if (nextY < radius) { ballY = radius; speedY = -speedY*0.55f; }
        else if (nextY > getHeight()-radius) { ballY = getHeight()-radius; speedY = -speedY*0.55f; }
        else ballY = nextY;

        // Collisione muri (Circle vs AABB)
        for (RectF wall : walls) {
            float closestX = Math.max(wall.left, Math.min(ballX, wall.right));
            float closestY = Math.max(wall.top, Math.min(ballY, wall.bottom));

            float dx = ballX - closestX;
            float dy = ballY - closestY;
            float distance = (float)Math.sqrt(dx*dx + dy*dy);

            if (distance < radius) {
                float overlap = radius - distance;
                if (distance == 0) distance = 0.1f; // sicurezza
                float nx = dx / distance;
                float ny = dy / distance;

                ballX += nx * overlap;
                ballY += ny * overlap;

                float dot = speedX*nx + speedY*ny;
                speedX -= 2*dot*nx*0.55f;
                speedY -= 2*dot*ny*0.55f;
            }
        }

        // Collisione con palline
        List<float[]> toRemove = new ArrayList<>();
        for (float[] c : collectibles) {
            float dx = ballX - c[0];
            float dy = ballY - c[1];
            float dist = (float)Math.sqrt(dx*dx + dy*dy);
            if (dist < radius + collectRadius) toRemove.add(c);
        }
        collectibles.removeAll(toRemove);

        // Controlla se tutte raccolte
        if (collectibles.isEmpty() && giocoInCorso) {
            giocoInCorso = false;
            gameMessage = "HAI VINTO!";
        }
    }
}
