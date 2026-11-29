package com.hubterchan.hello;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.util.TypedValue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Full-screen retro hacker animation: cyan falling characters behind
 * terminal log lines that type out and scroll, with CRT scanlines,
 * a rolling bright band, flicker, glitches and a blinking ACCESS GRANTED.
 */
public class HackerRenderer {

    private final Context ctx;
    private int width, height;
    /** After a tap: fade to the user's picture (or dim, if none was chosen). */
    public boolean calm = false;
    private long calmSince;
    private Bitmap background;
    private final Matrix bgMatrix = new Matrix();
    private final Paint bgPaint = new Paint(Paint.FILTER_BITMAP_FLAG);

    private static final int CYAN = 0xFF00FFFF;
    private static final int CYAN_DIM = 0xFF008B8B;
    private static final int CYAN_WHITE = 0xFFD8FFFF;
    private static final String RAIN_CHARS =
            "01ABCDEF#$%&*+<>/\\|=アイウエオカキクケコサシスセソ0123456789";

    private final Random rnd = new Random();
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rainPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bigPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint();
    private final Paint scanPaint = new Paint();
    private final Paint rollPaint = new Paint();
    private final Matrix rollMatrix = new Matrix();

    private float charW, lineH, rainSize;
    private int cols, rows;
    private float[] dropY, dropSpeed;
    private char[][] grid;

    private final List<String> lines = new ArrayList<>();
    private String typing = "";
    private int typed = 0;
    private int maxLines = 1;
    private int linesSinceGrant = 0;

    private long lastFrame, lastType, grantUntil, startTime;
    private int glitchLine = -1;
    private float glitchOffset = 0;

    public HackerRenderer(Context context) {
        ctx = context;
        Typeface mono = Typeface.MONOSPACE;

        float textPx = sp(13);
        textPaint.setTypeface(mono);
        textPaint.setTextSize(textPx);
        textPaint.setColor(CYAN);
        textPaint.setShadowLayer(dp(6), 0, 0, CYAN);

        rainSize = sp(15);
        rainPaint.setTypeface(Typeface.create(mono, Typeface.BOLD));
        rainPaint.setTextSize(rainSize);

        bigPaint.setTypeface(Typeface.create(mono, Typeface.BOLD));
        bigPaint.setTextAlign(Paint.Align.CENTER);
        bigPaint.setColor(CYAN_WHITE);
        bigPaint.setShadowLayer(dp(14), 0, 0, CYAN);

        charW = textPaint.measureText("M");
        lineH = textPx * 1.35f;

        // 1x4 pattern: one dark row out of four gives the scanline look.
        Bitmap scan = Bitmap.createBitmap(1, 4, Bitmap.Config.ARGB_8888);
        scan.setPixel(0, 3, 0x66000000);
        scanPaint.setShader(new BitmapShader(scan, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));

        startTime = SystemClock.uptimeMillis();
        nextLine();
    }

    private float sp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, ctx.getResources().getDisplayMetrics());
    }

    private float dp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, ctx.getResources().getDisplayMetrics());
    }

    public void resize(int w, int h) {
        if (w == width && h == height) return;
        width = w;
        height = h;
        float rainW = rainPaint.measureText("M");
        cols = Math.max(1, (int) (w / rainW));
        rows = Math.max(1, (int) (h / rainSize) + 1);
        dropY = new float[cols];
        dropSpeed = new float[cols];
        grid = new char[cols][rows];
        for (int c = 0; c < cols; c++) {
            dropY[c] = -rnd.nextInt(rows * 2);
            dropSpeed[c] = 8f + rnd.nextFloat() * 18f; // rows per second
            for (int r = 0; r < rows; r++) grid[c][r] = randChar();
        }
        maxLines = Math.max(1, (int) ((h - dp(90)) / lineH));
        bigPaint.setTextSize(Math.min(w / 9f, sp(40)));

        float band = h * 0.18f;
        rollPaint.setShader(new LinearGradient(0, 0, 0, band,
                new int[]{0x0000FFFF, 0x1A00FFFF, 0x0000FFFF}, null, Shader.TileMode.CLAMP));
    }

    private char randChar() {
        return RAIN_CHARS.charAt(rnd.nextInt(RAIN_CHARS.length()));
    }

    // ---- fake terminal output ----

    private String hex(int digits) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < digits; i++) sb.append("0123456789ABCDEF".charAt(rnd.nextInt(16)));
        return sb.toString();
    }

    private String ip() {
        return (rnd.nextInt(223) + 1) + "." + rnd.nextInt(256) + "." + rnd.nextInt(256) + "." + rnd.nextInt(256);
    }

    private String bar() {
        int pct = rnd.nextInt(101);
        int fill = pct / 10;
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < 10; i++) sb.append(i < fill ? '#' : '.');
        return sb.append("] ").append(pct).append('%').toString();
    }

    private static final String[] BOOT = {
            "> INIT SECURE_SHELL v4.2.0",
            "> LOADING KERNEL MODULES ........ OK",
            "> HANDSHAKE WITH UPLINK",
    };

    private int bootIndex = 0;

    private void nextLine() {
        typed = 0;
        if (bootIndex < BOOT.length) {
            typing = BOOT[bootIndex++];
            return;
        }
        switch (rnd.nextInt(9)) {
            case 0: typing = "> CONNECT " + ip() + ":" + (1024 + rnd.nextInt(60000)) + " ... OK"; break;
            case 1: typing = "  0x" + hex(4) + "  " + hex(2) + " " + hex(2) + " " + hex(2) + " " + hex(2)
                    + " " + hex(2) + " " + hex(2) + " " + hex(2) + " " + hex(2); break;
            case 2: typing = "> DECRYPT BLOCK 0x" + hex(6) + " " + bar(); break;
            case 3: typing = "> TRACE HOP " + (1 + rnd.nextInt(30)) + "  " + ip() + "  " + (1 + rnd.nextInt(300)) + "ms"; break;
            case 4: typing = "> SHA256 " + hex(24).toLowerCase(Locale.US) + "..."; break;
            case 5: typing = "> FIREWALL RULE " + (100 + rnd.nextInt(900)) + " ... BYPASSED"; break;
            case 6: typing = "> INJECT PAYLOAD pid=" + (1000 + rnd.nextInt(9000)) + " " + bar(); break;
            case 7: typing = "> SCAN PORTS " + ip() + " [" + (rnd.nextInt(20) + 1) + " OPEN]"; break;
            default: typing = "  " + hex(8) + " " + hex(8) + " " + hex(8) + " " + hex(8); break;
        }
    }

    private void pushLine(String s) {
        lines.add(s);
        while (lines.size() > maxLines) lines.remove(0);
    }

    // ---- drawing ----

    /** Starts the show from the top: boot lines, then ACCESS GRANTED soon after. */
    public void reset() {
        lines.clear();
        bootIndex = 0;
        linesSinceGrant = 18;
        grantUntil = 0;
        calm = false;
        startTime = SystemClock.uptimeMillis();
        nextLine();
    }

    public void setCalm(boolean on) {
        if (on && !calm) calmSince = SystemClock.uptimeMillis();
        calm = on;
    }

    public void setBackground(Bitmap bmp) {
        background = bmp;
    }

    /** True once the picture has fully faded in, so the caller can slow the frame rate. */
    public boolean isResting() {
        return calm && (background == null || SystemClock.uptimeMillis() - calmSince > 800);
    }

    private void drawBackground(Canvas canvas, int w, int h, int alpha) {
        float scale = Math.max(w / (float) background.getWidth(), h / (float) background.getHeight());
        bgMatrix.setScale(scale, scale);
        bgMatrix.postTranslate((w - background.getWidth() * scale) / 2f, (h - background.getHeight() * scale) / 2f);
        bgPaint.setAlpha(alpha);
        canvas.drawBitmap(background, bgMatrix, bgPaint);
    }

    public void draw(Canvas canvas) {
        long now = SystemClock.uptimeMillis();
        float dt = lastFrame == 0 ? 0.016f : Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        int w = width, h = height;
        if (w == 0 || h == 0) return;
        float fade = calm && background != null ? Math.min(1f, (now - calmSince) / 800f) : 0f;
        if (fade >= 1f) {
            canvas.drawColor(Color.BLACK);
            drawBackground(canvas, w, h, 255);
            return;
        }
        canvas.drawColor(Color.BLACK);

        drawRain(canvas, dt, h);

        // Dark wash keeps the terminal text readable over the rain.
        fillPaint.setColor(0x99000000);
        canvas.drawRect(0, 0, w, h, fillPaint);

        updateTyping(now);
        drawTerminal(canvas, now);

        if (now < grantUntil) drawGranted(canvas, now, w, h);

        if (!calm) drawHint(canvas, now, w, h);

        // CRT effects.
        canvas.drawRect(0, 0, w, h, scanPaint);
        float band = h * 0.18f;
        float rollY = ((now - startTime) / 6000f % 1f) * (h + band) - band;
        rollMatrix.setTranslate(0, rollY);
        rollPaint.getShader().setLocalMatrix(rollMatrix);
        canvas.drawRect(0, rollY, w, rollY + band, rollPaint);

        // Flicker: occasional dim frames and rare bright flashes.
        float f = rnd.nextFloat();
        if (f < 0.06f) {
            fillPaint.setColor(Color.argb(40 + rnd.nextInt(90), 0, 0, 0));
            canvas.drawRect(0, 0, w, h, fillPaint);
        } else if (f < 0.07f) {
            fillPaint.setColor(0x1500FFFF);
            canvas.drawRect(0, 0, w, h, fillPaint);
        }

        if (fade > 0f) {
            drawBackground(canvas, w, h, (int) (fade * 255));
        } else if (calm) {
            fillPaint.setColor(0xB0000000);
            canvas.drawRect(0, 0, w, h, fillPaint);
        }
    }

    private void drawRain(Canvas canvas, float dt, int h) {
        if (grid == null) return;
        float colW = width / (float) cols;
        int trail = 14;
        for (int c = 0; c < cols; c++) {
            dropY[c] += dropSpeed[c] * dt;
            int head = (int) dropY[c];
            if (head - trail > rows) {
                dropY[c] = -rnd.nextInt(rows);
                dropSpeed[c] = 8f + rnd.nextFloat() * 18f;
            }
            if (rnd.nextFloat() < 0.05f) grid[c][rnd.nextInt(rows)] = randChar();
            for (int t = 0; t < trail; t++) {
                int r = head - t;
                if (r < 0 || r >= rows) continue;
                if (t == 0) {
                    rainPaint.setColor(CYAN_WHITE);
                } else {
                    int a = 200 - t * 200 / trail;
                    rainPaint.setColor(Color.argb(a, 0, 200, 200));
                }
                canvas.drawText(String.valueOf(grid[c][r]), c * colW, (r + 1) * rainSize, rainPaint);
            }
        }
    }

    private void updateTyping(long now) {
        if (now < grantUntil) return;
        if (now - lastType < 28) return;
        lastType = now;
        typed += 1 + rnd.nextInt(3);
        if (typed >= typing.length()) {
            pushLine(typing);
            linesSinceGrant++;
            if (linesSinceGrant >= 22 + rnd.nextInt(10)) {
                linesSinceGrant = 0;
                grantUntil = now + 2600;
                pushLine("");
                pushLine(">>> ROOT SHELL OPENED <<<");
            }
            nextLine();
        }
        if (rnd.nextFloat() < 0.04f && !lines.isEmpty()) {
            glitchLine = rnd.nextInt(lines.size());
            glitchOffset = (rnd.nextFloat() - 0.5f) * dp(30);
        } else if (rnd.nextFloat() < 0.3f) {
            glitchLine = -1;
        }
    }

    private void drawTerminal(Canvas canvas, long now) {
        float x = dp(12);
        float y = dp(40);
        for (int i = 0; i < lines.size(); i++) {
            String s = lines.get(i);
            float gx = (i == glitchLine) ? glitchOffset : 0;
            textPaint.setColor(i == glitchLine ? CYAN_WHITE : (s.startsWith(">") ? CYAN : CYAN_DIM));
            canvas.drawText(s, x + gx, y, textPaint);
            y += lineH;
        }
        if (now >= grantUntil) {
            String part = typing.substring(0, Math.min(typed, typing.length()));
            textPaint.setColor(CYAN);
            canvas.drawText(part, x, y, textPaint);
            if ((now / 400) % 2 == 0) {
                float cx = x + textPaint.measureText(part) + dp(2);
                fillPaint.setColor(CYAN);
                canvas.drawRect(cx, y - lineH * 0.75f, cx + charW, y + lineH * 0.1f, fillPaint);
            }
        }
    }

    private void drawGranted(Canvas canvas, long now, int w, int h) {
        if ((now / 250) % 2 == 0) {
            float cy = h / 2f;
            fillPaint.setColor(0xCC000000);
            canvas.drawRect(0, cy - bigPaint.getTextSize() * 1.4f, w, cy + bigPaint.getTextSize() * 0.8f, fillPaint);
            float jitter = rnd.nextFloat() < 0.15f ? (rnd.nextFloat() - 0.5f) * dp(12) : 0;
            canvas.drawText("ACCESS GRANTED", w / 2f + jitter, cy, bigPaint);
        }
    }

    private void drawHint(Canvas canvas, long now, int w, int h) {
        if ((now / 700) % 2 == 0) {
            textPaint.setColor(CYAN_DIM);
            String hint = "[ TAP TO DISCONNECT ]";
            canvas.drawText(hint, (w - textPaint.measureText(hint)) / 2f, h - dp(28), textPaint);
        }
    }
}
