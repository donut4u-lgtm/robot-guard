package com.donut4u.robotguard;

import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;

import java.io.File;
import java.util.Random;

public class RobotWallpaper extends WallpaperService {

    // Order: City, Space, Matrix, Ocean, Love, Forest
    private static final String[][] SKY = {
            {"#050818", "#1B1450", "#6A1B7A", "#FF6B6B"},
            {"#000000", "#070B2A", "#14145A", "#2A0E4F"},
            {"#000000", "#001406", "#002A0D", "#003D14"},
            {"#7FE7FF", "#1593C7", "#07558A", "#031B3A"},
            {"#3A0D3F", "#8E1B6B", "#E0457B", "#FFB3C1"},
            {"#020B16", "#0B2B3F", "#14524F", "#3B8E6E"}};
    private static final String[] ACCENT =
            {"#35E6FF", "#B388FF", "#39FF6A", "#FFD166", "#FF4E8A", "#B6FF5C"};

    @Override
    public Engine onCreateEngine() {
        return new RobotEngine();
    }

    private class RobotEngine extends Engine {
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Runnable frame = this::draw;
        private boolean visible;
        private Bitmap photo;
        private long photoTime;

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

        // Draws the sky and scenery of the chosen style
        private void background(Canvas c, float w, float h, long now, int theme) {
            int[] sky = new int[4];
            for (int i = 0; i < 4; i++) sky[i] = Color.parseColor(SKY[theme][i]);
            paint.setColor(Color.WHITE);
            paint.setShader(new LinearGradient(0, 0, 0, h, sky,
                    new float[]{0f, 0.35f, 0.7f, 1f}, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, paint);
            paint.setShader(null);

            if (theme == 0) {
                stars(c, w, h, now);
                moon(c, w, h);
                city(c, w, h);
            } else if (theme == 1) {
                stars(c, w, h, now);
                planet(c, w, h);
            } else if (theme == 2) {
                matrix(c, w, h, now);
            } else if (theme == 3) {
                bubbles(c, w, h, now);
            } else if (theme == 4) {
                hearts(c, w, h, now);
            } else {
                stars(c, w, h, now);
                moon(c, w, h);
                forest(c, w, h, now);
            }
        }

        private void dot(Canvas c, float x, float y, float size, String color, int alpha) {
            paint.setColor(Color.parseColor(color));
            paint.setAlpha(alpha);
            c.drawCircle(x, y, size, paint);
        }

        private void stars(Canvas c, float w, float h, long now) {
            Random r = new Random(7);   // same places every time
            for (int i = 0; i < 90; i++) {
                float x = r.nextFloat() * w;
                float y = r.nextFloat() * h * 0.6f;
                dot(c, x, y, 1.5f + r.nextFloat() * 3, "#FFFFFF",
                        (int) (150 + 100 * Math.sin(now / 500.0 + i)));
            }
        }

        private void moon(Canvas c, float w, float h) {
            glow(c, w * 0.8f, h * 0.13f, w * 0.22f, "#66FFF3C4");
            dot(c, w * 0.8f, h * 0.13f, w * 0.07f, "#FFF3C4", 255);
        }

        private void city(Canvas c, float w, float h) {
            Random r = new Random(3);
            float x = 0;
            while (x < w) {
                float wide = w * (0.08f + r.nextFloat() * 0.08f);
                float top = h * (0.74f + r.nextFloat() * 0.14f);
                box(c, x, top, x + wide - 4, h, 6, "#0A0A23");
                for (float wy = top + 20; wy < h; wy += 36) {
                    for (float wx = x + 14; wx < x + wide - 20; wx += 28) {
                        if (r.nextInt(3) == 0) box(c, wx, wy, wx + 10, wy + 14, 2, "#FFD166");
                    }
                }
                x += wide;
            }
        }

        private void planet(Canvas c, float w, float h) {
            glow(c, w * 0.2f, h * 0.15f, w * 0.28f, "#66FF9E5E");
            dot(c, w * 0.2f, h * 0.15f, w * 0.13f, "#FF9E5E", 255);
            box(c, w * 0.01f, h * 0.147f, w * 0.39f, h * 0.155f, 20, "#FFE0B2");
            dot(c, w * 0.5f, h * 1.2f, h * 0.38f, "#3D5AFE", 255);
            dot(c, w * 0.35f, h * 0.9f, w * 0.08f, "#2EC4A0", 255);
            dot(c, w * 0.68f, h * 0.93f, w * 0.12f, "#2EC4A0", 255);
        }

        private void matrix(Canvas c, float w, float h, long now) {
            Random r = new Random(11);
            paint.setTextSize(w / 26f);
            paint.setTextAlign(Paint.Align.CENTER);
            float step = w / 22f;
            for (int col = 0; col < 22; col++) {
                float speed = 0.2f + r.nextFloat() * 0.5f;
                float head = (now * speed + r.nextFloat() * h * 1.5f) % (h * 1.5f);
                for (int i = 0; i < 14; i++) {
                    paint.setColor(Color.parseColor("#39FF6A"));
                    paint.setAlpha(230 - i * 16);
                    c.drawText((col + i) % 2 == 0 ? "1" : "0",
                            col * step + step / 2, head - i * step, paint);
                }
            }
        }

        private void bubbles(Canvas c, float w, float h, long now) {
            Random r = new Random(5);
            for (int i = 0; i < 40; i++) {
                float speed = 0.03f + r.nextFloat() * 0.08f;
                float y = h - (now * speed + r.nextFloat() * h) % h;
                float x = r.nextFloat() * w + (float) Math.sin(now / 700.0 + i) * 15;
                dot(c, x, y, 5 + r.nextFloat() * 20, "#FFFFFF", 70);
            }
            for (int i = 0; i < 9; i++) {
                float x = i * w / 8f;
                box(c, x - 14, h * (0.82f + r.nextFloat() * 0.1f), x + 14, h, 14, "#0E7C5A");
            }
        }

        private void hearts(Canvas c, float w, float h, long now) {
            Random r = new Random(9);
            paint.setTextAlign(Paint.Align.CENTER);
            for (int i = 0; i < 30; i++) {
                float speed = 0.03f + r.nextFloat() * 0.07f;
                float y = h - (now * speed + r.nextFloat() * h) % h;
                paint.setTextSize(w * (0.04f + r.nextFloat() * 0.06f));
                paint.setColor(Color.WHITE);
                paint.setAlpha(140);
                c.drawText("\u2665", r.nextFloat() * w, y, paint);
            }
        }

        private void forest(Canvas c, float w, float h, long now) {
            Random r = new Random(13);
            for (int i = 0; i < 14; i++) {
                float x = i * w / 13f;
                float top = h * (0.72f + r.nextFloat() * 0.12f);
                for (int level = 0; level < 5; level++) {
                    float half = w * (0.02f + level * 0.012f);
                    box(c, x - half, top + level * 40, x + half, top + level * 40 + 48,
                            20, "#04150F");
                }
                box(c, x - 8, top + 200, x + 8, h, 4, "#04150F");
            }
            box(c, 0, h * 0.93f, w, h, 0, "#04150F");
            for (int i = 0; i < 25; i++) {
                float x = r.nextFloat() * w + (float) Math.sin(now / 900.0 + i) * 30;
                float y = h * (0.55f + r.nextFloat() * 0.4f)
                        + (float) Math.cos(now / 800.0 + i) * 20;
                dot(c, x, y, 4, "#EEFF41", (int) (150 + 100 * Math.sin(now / 300.0 + i)));
            }
        }

        // Loads the chosen photo again only when it changes
        private Bitmap myPhoto() {
            File file = new File(getFilesDir(), "photo.jpg");
            if (file.lastModified() != photoTime) {
                photoTime = file.lastModified();
                photo = BitmapFactory.decodeFile(file.getPath());
            }
            return photo;
        }

        private void ring(Canvas c, float x, float y, float radius, float thick, String color) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(thick);
            paint.setColor(Color.parseColor(color));
            c.drawCircle(x, y, radius, paint);
            paint.setStyle(Paint.Style.FILL);
        }

        private void robotEye(Canvas c, float x, float y, float r, long now) {
            glow(c, x, y, r * 2, "#AA35E6FF");
            dot(c, x, y, r, "#0E1530", 230);
            ring(c, x, y, r, r * 0.18f, "#C7D2F0");
            ring(c, x, y, r * 0.65f, r * 0.12f, "#35E6FF");
            dot(c, x, y, r * (0.28f + 0.08f * (float) Math.sin(now / 250.0)), "#35E6FF", 255);
            dot(c, x - r * 0.1f, y - r * 0.1f, r * 0.08f, "#FFFFFF", 255);

            c.save();
            c.rotate((now / 12) % 360, x, y);
            for (int i = 0; i < 4; i++) {
                box(c, x - r * 0.05f, y - r * 1.45f, x + r * 0.05f, y - r * 1.1f, 2, "#35E6FF");
                c.rotate(90, x, y);
            }
            c.restore();
        }

        // Your photo, with robot eyes and a scanning line
        private void photoScene(Canvas c, float w, float h, long now,
                                Bitmap picture, SharedPreferences prefs) {
            float scale = Math.max(w / picture.getWidth(), h / picture.getHeight());
            float left = (w - picture.getWidth() * scale) / 2;
            float top = (h - picture.getHeight() * scale) / 2;
            paint.setColor(Color.WHITE);
            c.drawBitmap(picture, null, new RectF(left, top,
                    left + picture.getWidth() * scale,
                    top + picture.getHeight() * scale), paint);

            float x = left + prefs.getFloat("eyeX", 0) * scale;
            float y = top + prefs.getFloat("eyeY", 0) * scale;
            float d = prefs.getFloat("eyeD", 0) * scale;
            robotEye(c, x - d / 2, y, d * 0.24f, now);
            robotEye(c, x + d / 2, y, d * 0.24f, now);

            float move = (float) (Math.sin(now / 700.0) + 1) / 2;   // 0 to 1
            float line = y - d + move * d * 2.6f;
            box(c, x - d * 1.3f, line - 10, x + d * 1.3f, line + 10, 10, "#4435E6FF");
            box(c, x - d * 1.3f, line - 2, x + d * 1.3f, line + 2, 2, "#35E6FF");

            paint.setTextSize(w / 22f);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setColor(Color.parseColor("#35E6FF"));
            c.drawText("SCANNING... donut4u protected", w / 2, h * 0.88f, paint);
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

            SharedPreferences prefs = getSharedPreferences("guard", MODE_PRIVATE);
            int theme = prefs.getInt("theme", 0);
            Bitmap picture = theme == 6 ? myPhoto() : null;
            if (picture != null) {
                photoScene(c, w, h, now, picture, prefs);
                holder.unlockCanvasAndPost(c);
                if (visible) handler.postDelayed(frame, 80);
                return;
            }
            theme = Math.max(0, Math.min(theme, SKY.length - 1));
            String accent = ACCENT[theme];
            String soft = "#88" + accent.substring(1);

            background(c, w, h, now, theme);

            c.save();
            c.translate(w / 2f - 100 * s, h * 0.5f - 125 * s + bob * s);
            c.scale(s, s);

            glow(c, 100, 115, 135, soft);       // light behind robot

            box(c, 97, 15, 103, 42, 2, "#C7D2F0");     // antenna
            glow(c, 100, 14, 24, accent);
            box(c, 91, 5, 109, 23, 9, accent);
            box(c, 12, 82, 30, 130, 8, accent);     // ears
            box(c, 170, 82, 188, 130, 8, accent);
            box(c, 22, 37, 178, 173, 31, accent);   // neon edge
            box(c, 25, 40, 175, 170, 28, "#6C7FA8");   // head
            box(c, 40, 58, 160, 154, 18, "#0E1530");   // face
            if (blink) {
                box(c, 54, 90, 90, 95, 2, accent);
                box(c, 110, 90, 146, 95, 2, accent);
            } else {
                glow(c, 72, 92, 30, soft);
                glow(c, 128, 92, 30, soft);
                box(c, 54, 74, 90, 110, 18, accent);
                box(c, 110, 74, 146, 110, 18, accent);
                box(c, 62, 80, 72, 90, 5, "#FFFFFF");  // eye shine
                box(c, 118, 80, 128, 90, 5, "#FFFFFF");
            }
            box(c, 70, 128, 130, 140, 6, accent);   // mouth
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
