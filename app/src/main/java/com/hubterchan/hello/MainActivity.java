package com.hubterchan.hello;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Setup screen: grant permissions, switch the unlock screen on or off, preview it. */
public class MainActivity extends Activity {

    private static final String PREFS = "settings";
    private static final String KEY_ENABLED = "enabled";
    private static final int CYAN = 0xFF00FFFF;

    private TextView status;
    private Button overlayBtn, toggleBtn;

    static boolean isEnabled(Context c) {
        return c.getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(KEY_ENABLED, false);
    }

    /** Records the latest service event so the setup screen can show it. */
    static void log(Context c, String msg) {
        String time = new java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(new java.util.Date());
        c.getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("last_event", time + " " + msg).apply();
    }

    private void setEnabled(boolean on) {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(KEY_ENABLED, on).apply();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = dp(24);
        root.setPadding(pad, pad * 2, pad, pad);

        TextView title = text(getString(R.string.app_name), 28);
        title.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        root.addView(title);

        TextView info = text(getString(R.string.setup_info), 14);
        info.setPadding(0, dp(16), 0, dp(16));
        root.addView(info);

        status = text("", 14);
        status.setPadding(0, 0, 0, dp(16));
        root.addView(status);

        Button wallpaper = button(getString(R.string.btn_wallpaper));
        wallpaper.setOnClickListener(v -> setWallpaper());
        root.addView(wallpaper);

        Button pick = button(getString(R.string.btn_background));
        pick.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("image/*");
            startActivityForResult(i, PICK_IMAGE);
        });
        root.addView(pick);

        overlayBtn = button(getString(R.string.btn_overlay));
        overlayBtn.setOnClickListener(v -> startActivity(new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()))));
        root.addView(overlayBtn);

        toggleBtn = button("");
        toggleBtn.setOnClickListener(v -> toggle());
        root.addView(toggleBtn);

        Button preview = button(getString(R.string.btn_preview));
        preview.setOnClickListener(v -> startActivity(new Intent(this, PreviewActivity.class)));
        root.addView(preview);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.BLACK);
        scroll.addView(root);
        setContentView(scroll);

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private static final int PICK_IMAGE = 7;

    static java.io.File backgroundFile(Context c) {
        return new java.io.File(c.getFilesDir(), "background.jpg");
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != PICK_IMAGE || resultCode != RESULT_OK || data == null || data.getData() == null) return;
        try {
            saveBackground(data.getData());
            android.widget.Toast.makeText(this, R.string.background_saved, android.widget.Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            android.widget.Toast.makeText(this, "Couldn't use that picture: " + e.getMessage(), android.widget.Toast.LENGTH_LONG).show();
        }
    }

    /** Copies the chosen picture into app storage, scaled to about screen size and rotated upright. */
    private void saveBackground(Uri uri) throws java.io.IOException {
        android.content.ContentResolver cr = getContentResolver();
        android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        try (java.io.InputStream in = cr.openInputStream(uri)) {
            android.graphics.BitmapFactory.decodeStream(in, null, o);
        }
        android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
        int target = Math.max(dm.widthPixels, dm.heightPixels);
        int sample = 1;
        while (Math.max(o.outWidth, o.outHeight) / (sample * 2) >= target) sample *= 2;
        o = new android.graphics.BitmapFactory.Options();
        o.inSampleSize = sample;
        android.graphics.Bitmap bmp;
        try (java.io.InputStream in = cr.openInputStream(uri)) {
            bmp = android.graphics.BitmapFactory.decodeStream(in, null, o);
        }
        if (bmp == null) throw new java.io.IOException("not an image");
        int rotation = 0;
        try (java.io.InputStream in = cr.openInputStream(uri)) {
            int ori = new android.media.ExifInterface(in).getAttributeInt(
                    android.media.ExifInterface.TAG_ORIENTATION, android.media.ExifInterface.ORIENTATION_NORMAL);
            if (ori == android.media.ExifInterface.ORIENTATION_ROTATE_90) rotation = 90;
            else if (ori == android.media.ExifInterface.ORIENTATION_ROTATE_180) rotation = 180;
            else if (ori == android.media.ExifInterface.ORIENTATION_ROTATE_270) rotation = 270;
        } catch (Exception ignored) {
        }
        if (rotation != 0) {
            android.graphics.Matrix m = new android.graphics.Matrix();
            m.postRotate(rotation);
            bmp = android.graphics.Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), m, true);
        }
        java.io.File tmp = new java.io.File(getFilesDir(), "background.tmp");
        try (java.io.FileOutputStream out = new java.io.FileOutputStream(tmp)) {
            bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, out);
        }
        if (!tmp.renameTo(backgroundFile(this))) throw new java.io.IOException("save failed");
    }

    private void setWallpaper() {
        Intent i = new Intent(android.app.WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER);
        i.putExtra(android.app.WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                new android.content.ComponentName(this, HackerWallpaperService.class));
        try {
            startActivity(i);
        } catch (android.content.ActivityNotFoundException e) {
            startActivity(new Intent(android.app.WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER));
        }
    }

    private boolean canOverlay() {
        return Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(this);
    }

    private void toggle() {
        boolean on = !isEnabled(this);
        setEnabled(on);
        if (on) UnlockService.start(this);
        else stopService(new Intent(this, UnlockService.class));
        refresh();
        status.postDelayed(this::refresh, 1500); // service starts asynchronously
    }

    private void refresh() {
        boolean overlay = canOverlay();
        boolean on = isEnabled(this);
        if (on && overlay) UnlockService.start(this); // make sure it's running
        overlayBtn.setEnabled(!overlay);
        overlayBtn.setAlpha(overlay ? 0.4f : 1f);
        toggleBtn.setEnabled(overlay);
        toggleBtn.setAlpha(overlay ? 1f : 0.4f);
        toggleBtn.setText(getString(on ? R.string.btn_turn_off : R.string.btn_turn_on));
        String s = "> OVERLAY PERMISSION: " + (overlay ? "GRANTED" : "MISSING")
                + "\n> UNLOCK SCREEN: " + (on && overlay ? "ON" : "OFF")
                + "\n> SERVICE: " + (UnlockService.running ? "RUNNING" : "NOT RUNNING")
                + "\n> LAST EVENT: " + getSharedPreferences(PREFS, MODE_PRIVATE).getString("last_event", "none")
                + "\n> ANDROID " + Build.VERSION.RELEASE + " / " + Build.MANUFACTURER + " " + Build.MODEL;
        status.setText(s);
    }

    private int dp(float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private TextView text(String s, float size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(CYAN);
        t.setTypeface(Typeface.MONOSPACE);
        return t;
    }

    private Button button(String s) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTypeface(Typeface.MONOSPACE);
        b.setTextColor(Color.BLACK);
        b.setBackgroundColor(CYAN);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(12);
        b.setLayoutParams(lp);
        return b;
    }
}
