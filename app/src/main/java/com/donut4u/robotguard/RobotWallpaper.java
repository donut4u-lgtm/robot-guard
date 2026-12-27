package com.donut4u.robotguard;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;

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

        private void draw() {
            handler.removeCallbacks(frame);
            SurfaceHolder holder = getSurfaceHolder();
            Canvas c = holder.lockCanvas();
            if (c == null) return;

            long now = SystemClock.uptimeMillis();
            float s = c.getWidth() / 200f;
            float bob = (float) Math.sin(now / 600.0) * 4;
            boolean blink = now % 3500 < 180;

            c.drawColor(Color.parseColor("#0B1020"));
            c.save();
            c.translate(0, c.getHeight() / 2f - 110 * s + bob * s);
            c.scale(s, s);

            box(c, 97, 15, 103, 42, 2, "#9FB0D0");     // antenna
            box(c, 91, 5, 109, 23, 9, "#35E6FF");
            box(c, 25, 40, 175, 170, 28, "#5B6B8C");   // head
            box(c, 40, 58, 160, 154, 18, "#141C33");   // face
            if (blink) {
                box(c, 54, 90, 90, 95, 2, "#35E6FF");
                box(c, 110, 90, 146, 95, 2, "#35E6FF");
            } else {
                box(c, 54, 74, 90, 110, 18, "#35E6FF");
                box(c, 110, 74, 146, 110, 18, "#35E6FF");
            }
            box(c, 70, 128, 130, 140, 6, "#35E6FF");   // mouth
            box(c, 60, 176, 140, 215, 12, "#5B6B8C");  // body

            paint.setColor(Color.parseColor("#35E6FF"));
            paint.setTextSize(14);
            paint.setTextAlign(Paint.Align.CENTER);
            c.drawText("donut4u is protected", 100, 240, paint);
            c.restore();

            holder.unlockCanvasAndPost(c);
            if (visible) handler.postDelayed(frame, 80);
        }
    }
}
