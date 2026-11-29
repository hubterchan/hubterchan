package com.hubterchan.hello;

import android.app.WallpaperManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Canvas;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.service.wallpaper.WallpaperService;
import android.view.MotionEvent;
import android.view.SurfaceHolder;

/**
 * Live wallpaper version of the hacker screen. Needs no special permissions.
 * Restarts at full intensity on every unlock; a tap dims it until the next unlock.
 */
public class HackerWallpaperService extends WallpaperService {

    @Override
    public Engine onCreateEngine() {
        return new HackerEngine();
    }

    private class HackerEngine extends Engine {
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final HackerRenderer renderer = new HackerRenderer(HackerWallpaperService.this);
        private boolean visible;
        private long hiddenSince;
        private long downTime;

        private final Runnable frame = this::drawFrame;

        private final BroadcastReceiver unlockReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                renderer.reset();
            }
        };

        @Override
        public void onCreate(SurfaceHolder holder) {
            super.onCreate(holder);
            setTouchEventsEnabled(true);
            loadBackground();
            IntentFilter f = new IntentFilter(Intent.ACTION_USER_PRESENT);
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(unlockReceiver, f, Context.RECEIVER_EXPORTED);
            else registerReceiver(unlockReceiver, f);
        }

        @Override
        public void onDestroy() {
            handler.removeCallbacks(frame);
            unregisterReceiver(unlockReceiver);
            super.onDestroy();
        }

        @Override
        public void onSurfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            super.onSurfaceChanged(holder, format, width, height);
            renderer.resize(width, height);
            drawFrame();
        }

        @Override
        public void onSurfaceDestroyed(SurfaceHolder holder) {
            visible = false;
            handler.removeCallbacks(frame);
            super.onSurfaceDestroyed(holder);
        }

        @Override
        public void onVisibilityChanged(boolean v) {
            visible = v;
            long now = SystemClock.uptimeMillis();
            if (v) {
                // Screen was off or an app covered it for a while: start the show again.
                loadBackground();
                if (hiddenSince > 0 && now - hiddenSince > 3000) renderer.reset();
                drawFrame();
            } else {
                hiddenSince = now;
                handler.removeCallbacks(frame);
            }
        }

        @Override
        public void onTouchEvent(MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                downTime = e.getEventTime();
            } else if (e.getAction() == MotionEvent.ACTION_UP && e.getEventTime() - downTime < 250) {
                renderer.setCalm(true);
            }
        }

        @Override
        public Bundle onCommand(String action, int x, int y, int z, Bundle extras, boolean resultRequested) {
            if (WallpaperManager.COMMAND_TAP.equals(action)) renderer.setCalm(true);
            return null;
        }

        private void drawFrame() {
            handler.removeCallbacks(frame);
            SurfaceHolder holder = getSurfaceHolder();
            Canvas c = null;
            try {
                c = Build.VERSION.SDK_INT >= 26 ? holder.lockHardwareCanvas() : holder.lockCanvas();
                if (c != null) renderer.draw(c);
            } catch (RuntimeException ignored) {
            } finally {
                if (c != null) {
                    try {
                        holder.unlockCanvasAndPost(c);
                    } catch (RuntimeException ignored) {
                    }
                }
            }
            if (visible) handler.postDelayed(frame, renderer.isResting() ? 1000 : 33);
        }

        private long bgModified = -1;

        /** Loads the picture chosen in the app, if it changed since last time. */
        private void loadBackground() {
            java.io.File f = MainActivity.backgroundFile(HackerWallpaperService.this);
            long m = f.exists() ? f.lastModified() : 0;
            if (m == bgModified) return;
            bgModified = m;
            renderer.setBackground(m == 0 ? null : android.graphics.BitmapFactory.decodeFile(f.getPath()));
        }
    }
}
