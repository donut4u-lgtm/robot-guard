package com.donut4u.robotguard;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;

import java.util.Random;

public class RobotWallpaper extends WallpaperService {

    @Override
    public Engine onCreateEngine() {
        return new RobotEngine();
    }

    private class RobotEngine extends Engine {
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Runnable frame = this::draw;
        private boolean visible;

        @Override
        public void onVisibilityChanged(boolean v) {
            visible = v;
            handler.removeCallbacks(frame);
            if (v) draw();
        }

        @Override
        public void onSurfaceChanged(SurfaceHolder holder, int format, int w, int h) {
            draw();
        }

        @Override
        public void onSurfaceDestroyed(SurfaceHolder holder) {
            visible = false;
            handler.removeCallbacks(frame);
        }

        private void box(Canvas c, float l, float t, float r, float b,
                         float round, String color) {
            paint.setColor(Color.parseColor(color));
            c.drawRoundRect(l, t, r, b, round, round, paint);
        }

        private void glow(Canvas c, float x, float y, float radius, String color) {
            paint.setColor(Color.WHITE);
            paint.setShader(new RadialGradient(x, y, radius,
                    Color.parseColor(color), Color.TRANSPARENT, Shader.TileMode.CLAMP));
            c.drawCircle(x, y, radius, paint);
            paint.setShader(null);
        }

        // Sunset sky, stars, moon and a city
        private void background(Canvas c, float w, float h, long now) {
            paint.setColor(Color.WHITE);
            paint.setShader(new LinearGradient(0, 0, 0, h,
                    new int[]{Color.parseColor("#050818"), Color.parseColor("#1B1450"),
                            Color.parseColor("#6A1B7A"), Color.parseColor("#FF6B6B")},
                    new float[]{0f, 0.35f, 0.7f, 1f}, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, paint);
            paint.setShader(null);

            Random stars = new Random(7);   // same places every time
            for (int i = 0; i < 90; i++) {
                float x = stars.nextFloat() * w;
                float y = stars.nextFloat() * h * 0.6f;
                float size = 1.5f + stars.nextFloat() * 3;
                paint.setColor(Color.WHITE);
                paint.setAlpha((int) (150 + 100 * Math.sin(now / 500.0 + i)));
                c.drawCircle(x, y, size, paint);
            }

            glow(c, w * 0.8f, h * 0.13f, w * 0.22f, "#66FFF3C4");
            paint.setColor(Color.parseColor("#FFF3C4"));
            c.drawCircle(w * 0.8f, h * 0.13f, w * 0.07f, paint);

            Random city = new Random(3);
            float x = 0;
            while (x < w) {
                float wide = w * (0.08f + city.nextFloat() * 0.08f);
                float top = h * (0.74f + city.nextFloat() * 0.14f);
                box(c, x, top, x + wide - 4, h, 6, "#0A0A23");
                for (float wy = top + 20; wy < h; wy += 36) {
                    for (float wx = x + 14; wx < x + wide - 20; wx += 28) {
                        if (city.nextInt(3) == 0) box(c, wx, wy, wx + 10, wy + 14, 2, "#FFD166");
                    }
                }
                x += wide;
            }
        }

        private void draw() {
            handler.removeCallbacks(frame);
            SurfaceHolder holder = getSurfaceHolder();
            Canvas c = holder.lockCanvas();
            if (c == null) return;

            long now = SystemClock.uptimeMillis();
            float w = c.getWidth();
            float h = c.getHeight();
            float s = w / 260f;
            float bob = (float) Math.sin(now / 600.0) * 5;
            boolean blink = now % 3500 < 180;

            background(c, w, h, now);

            c.save();
            c.translate(w / 2f - 100 * s, h * 0.5f - 125 * s + bob * s);
            c.scale(s, s);

            glow(c, 100, 115, 135, "#8835E6FF");       // light behind robot

            box(c, 97, 15, 103, 42, 2, "#C7D2F0");     // antenna
            glow(c, 100, 14, 24, "#FF35E6FF");
            box(c, 91, 5, 109, 23, 9, "#35E6FF");
            box(c, 12, 82, 30, 130, 8, "#35E6FF");     // ears
            box(c, 170, 82, 188, 130, 8, "#35E6FF");
            box(c, 22, 37, 178, 173, 31, "#35E6FF");   // neon edge
            box(c, 25, 40, 175, 170, 28, "#6C7FA8");   // head
            box(c, 40, 58, 160, 154, 18, "#0E1530");   // face
            if (blink) {
                box(c, 54, 90, 90, 95, 2, "#35E6FF");
                box(c, 110, 90, 146, 95, 2, "#35E6FF");
            } else {
                glow(c, 72, 92, 30, "#9935E6FF");
                glow(c, 128, 92, 30, "#9935E6FF");
                box(c, 54, 74, 90, 110, 18, "#35E6FF");
                box(c, 110, 74, 146, 110, 18, "#35E6FF");
                box(c, 62, 80, 72, 90, 5, "#FFFFFF");  // eye shine
                box(c, 118, 80, 128, 90, 5, "#FFFFFF");
            }
            box(c, 70, 128, 130, 140, 6, "#35E6FF");   // mouth
            box(c, 55, 176, 145, 225, 16, "#6C7FA8");  // body
            box(c, 88, 188, 112, 212, 12, "#FF4E8A");  // heart light

            paint.setColor(Color.WHITE);
            paint.setTextSize(15);
            paint.setTextAlign(Paint.Align.CENTER);
            c.drawText("donut4u is protected", 100, 250, paint);
            c.restore();

            holder.unlockCanvasAndPost(c);
            if (visible) handler.postDelayed(frame, 80);
        }
    }
}
