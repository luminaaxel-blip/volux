package com.volux.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.*;

public class MainActivity extends Activity {
    private android.content.SharedPreferences prefs;
    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("volux", MODE_PRIVATE);
        getWindow().setStatusBarColor(0xff10141b);
        getWindow().setNavigationBarColor(0xff10141b);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(28), dp(20), dp(24));
        page.setBackgroundColor(0xff10141b);

        TextView brand = new TextView(this);
        brand.setText("VOLUX");
        brand.setTextColor(Color.WHITE);
        brand.setTextSize(28);
        brand.setTypeface(null, 1);
        page.addView(brand);

        TextView subtitle = new TextView(this);
        subtitle.setText("Kontrol volume, langsung dari layar.");
        subtitle.setTextColor(0xff9aa7b8);
        subtitle.setTextSize(13);
        LinearLayout.LayoutParams subp = new LinearLayout.LayoutParams(-1, -2);
        subp.topMargin = dp(4);
        subp.bottomMargin = dp(22);
        page.addView(subtitle, subp);

        LinearLayout feature = card();
        TextView ft = label("KONTROL AUDIO");
        feature.addView(ft);
        TextView desc = body("Atur Media, Dering, Notifikasi, Alarm, dan Sistem lewat satu tombol kecil yang bisa dipindahkan ke posisi mana pun.");
        LinearLayout.LayoutParams dp1 = new LinearLayout.LayoutParams(-1, -2);
        dp1.topMargin = dp(7);
        feature.addView(desc, dp1);
        page.addView(feature);

        LinearLayout settings = card();
        TextView st = label("TAMPILAN TOMBOL");
        settings.addView(st);

        addSettingTitle(settings, "Transparansi");
        SeekBar opacity = new SeekBar(this);
        opacity.setMax(100);
        opacity.setProgress(prefs.getInt("opacity", 18));
        settings.addView(opacity);
        TextView opValue = body(opacity.getProgress() + "%");
        settings.addView(opValue);
        opacity.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                opValue.setText(value + "%");
                prefs.edit().putInt("opacity", value).apply();
            }
            public void onStartTrackingTouch(SeekBar bar) {}
            public void onStopTrackingTouch(SeekBar bar) { refreshFloatingButton(); }
        });

        addSettingTitle(settings, "Ukuran");
        SeekBar size = new SeekBar(this);
        size.setMax(40);
        size.setProgress(prefs.getInt("size", 8));
        settings.addView(size);
        TextView sizeValue = body((40 + size.getProgress()) + " dp");
        settings.addView(sizeValue);
        size.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                sizeValue.setText((40 + value) + " dp");
                prefs.edit().putInt("size", value).apply();
            }
            public void onStartTrackingTouch(SeekBar bar) {}
            public void onStopTrackingTouch(SeekBar bar) { refreshFloatingButton(); }
        });
        page.addView(settings);

        TextView permissionInfo = body("Aktifkan izin tampil di atas aplikasi agar tombol VOLUX bisa digunakan saat membuka aplikasi lain.");
        LinearLayout.LayoutParams infoP = new LinearLayout.LayoutParams(-1, -2);
        infoP.topMargin = dp(15);
        page.addView(permissionInfo, infoP);

        Button start = actionButton("AKTIFKAN VOLUX", 0xffdce6f2, 0xff17202c);
        LinearLayout.LayoutParams startP = new LinearLayout.LayoutParams(-1, dp(50));
        startP.topMargin = dp(8);
        page.addView(start, startP);
        start.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())));
                Toast.makeText(this, "Izinkan VOLUX tampil di atas aplikasi, lalu tekan Aktifkan lagi.", Toast.LENGTH_LONG).show();
                return;
            }
            Intent service = new Intent(this, FloatingVolumeService.class);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(service);
            else startService(service);
            Toast.makeText(this, "VOLUX aktif", Toast.LENGTH_SHORT).show();
        });

        Button stop = actionButton("MATIKAN VOLUX", 0xff29313d, Color.WHITE);
        LinearLayout.LayoutParams stopP = new LinearLayout.LayoutParams(-1, dp(48));
        stopP.topMargin = dp(9);
        page.addView(stop, stopP);
        stop.setOnClickListener(v -> {
            stopService(new Intent(this, FloatingVolumeService.class));
            Toast.makeText(this, "VOLUX dimatikan", Toast.LENGTH_SHORT).show();
        });

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(page);
        setContentView(scroll);
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(16), dp(15), dp(16), dp(15));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xff1a212c);
        bg.setCornerRadius(dp(20));
        c.setBackground(bg);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = dp(13);
        c.setLayoutParams(p);
        return c;
    }

    private TextView label(String value) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextColor(0xffdce5f0);
        t.setTextSize(11);
        t.setTypeface(null, 1);
        return t;
    }

    private TextView body(String value) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextColor(0xff98a5b6);
        t.setTextSize(12);
        return t;
    }

    private void addSettingTitle(LinearLayout parent, String value) {
        TextView t = label(value);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(13);
        p.bottomMargin = dp(4);
        parent.addView(t, p);
    }

    private Button actionButton(String title, int background, int foreground) {
        Button b = new Button(this);
        b.setText(title);
        b.setTextSize(12);
        b.setTypeface(null, 1);
        b.setTextColor(foreground);
        b.setAllCaps(false);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(background);
        bg.setCornerRadius(dp(15));
        b.setBackground(bg);
        return b;
    }

    private void refreshFloatingButton() {
        if (Settings.canDrawOverlays(this)) {
            Intent service = new Intent(this, FloatingVolumeService.class);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(service);
            else startService(service);
        }
    }
}