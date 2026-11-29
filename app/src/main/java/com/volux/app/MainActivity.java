package com.volux.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.media.AudioManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private AudioManager audio;
    private final int bg = Color.rgb(10, 13, 17);
    private final int panel = Color.rgb(23, 29, 36);
    private final int accent = Color.rgb(67, 220, 160);
    private final int muted = Color.rgb(151, 164, 176);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(28), dp(22), dp(28));
        root.setBackgroundColor(bg);
        scroll.addView(root);

        TextView brand = new TextView(this);
        brand.setText("VOLUX"); brand.setTextColor(accent); brand.setTextSize(30);
        brand.setTypeface(Typeface.DEFAULT, Typeface.BOLD); root.addView(brand);
        TextView subtitle = new TextView(this);
        subtitle.setText("Kontrol volume, tanpa tombol fisik."); subtitle.setTextColor(muted);
        subtitle.setTextSize(14); subtitle.setPadding(0, dp(4), 0, dp(22)); root.addView(subtitle);

        addFloatingCard(root);
        addMasterCard(root);
        addSlider(root, "Media", AudioManager.STREAM_MUSIC, "Musik, video, dan game");
        addSlider(root, "Nada dering", AudioManager.STREAM_RING, "Panggilan masuk");
        addSlider(root, "Notifikasi", AudioManager.STREAM_NOTIFICATION, "Suara pemberitahuan");
        addSlider(root, "Alarm", AudioManager.STREAM_ALARM, "Alarm dan pengingat");
        addSlider(root, "Sistem", AudioManager.STREAM_SYSTEM, "Suara sistem perangkat");

        TextView note = new TextView(this);
        note.setText("Tombol melayang bisa digunakan di atas aplikasi lain. Aktifkan izin tampil di atas aplikasi saat diminta.");
        note.setTextColor(muted); note.setTextSize(12); note.setPadding(2, dp(18), 2, dp(8)); root.addView(note);
        setContentView(scroll);
    }

    private void addFloatingCard(LinearLayout root) {
        LinearLayout card = card(root);
        TextView title = new TextView(this);
        title.setText("FLOATING CONTROL"); title.setTextColor(Color.WHITE);
        title.setTextSize(16); title.setTypeface(null, Typeface.BOLD); card.addView(title);
        TextView desc = new TextView(this);
        desc.setText("Akses kontrol volume dari layar mana pun tanpa membuka VOLUX.");
        desc.setTextColor(muted); desc.setTextSize(12); desc.setPadding(0, dp(6), 0, dp(14)); card.addView(desc);
        Button enable = new Button(this);
        enable.setText("AKTIFKAN TOMBOL MELAYANG");
        enable.setTextColor(Color.WHITE);
        enable.setAllCaps(false);
        enable.setBackground(round(Color.rgb(40, 91, 111), 14));
        card.addView(enable, new LinearLayout.LayoutParams(-1, dp(48)));
        enable.setOnClickListener(v -> enableFloating());
        Button disable = new Button(this);
        disable.setText("Matikan tombol melayang");
        disable.setTextColor(muted); disable.setAllCaps(false);
        disable.setBackground(round(Color.rgb(35, 39, 48), 14));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(44));
        p.topMargin = dp(8); card.addView(disable, p);
        disable.setOnClickListener(v -> {
            stopService(new Intent(this, FloatingVolumeService.class));
            Toast.makeText(this, "Tombol melayang dimatikan", Toast.LENGTH_SHORT).show();
        });
    }

    private void enableFloating() {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivity(intent);
            Toast.makeText(this, "Izinkan VOLUX tampil di atas aplikasi lain, lalu kembali ke VOLUX dan tekan Aktifkan.", Toast.LENGTH_LONG).show();
            return;
        }
        Intent service = new Intent(this, FloatingVolumeService.class);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(service);
        else startService(service);
        Toast.makeText(this, "Tombol VOLUX aktif", Toast.LENGTH_SHORT).show();
    }

    private void addMasterCard(LinearLayout root) {
        LinearLayout card = card(root);
        TextView title = new TextView(this); title.setText("AKSES CEPAT"); title.setTextColor(muted); title.setTextSize(11); title.setTypeface(null, Typeface.BOLD); card.addView(title);
        LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER); row.setPadding(0, dp(14), 0, 0); card.addView(row);
        addAction(row, "BISUKAN", () -> { for (int stream : streams()) audio.setStreamVolume(stream, 0, 0); recreate(); Toast.makeText(this, "Semua volume dibisukan", Toast.LENGTH_SHORT).show(); });
        addAction(row, "VOLUME +", () -> { for (int stream : streams()) { int max=audio.getStreamMaxVolume(stream); audio.setStreamVolume(stream, Math.min(max, audio.getStreamVolume(stream)+1), 0); } recreate(); });
        addAction(row, "VOLUME −", () -> { for (int stream : streams()) audio.setStreamVolume(stream, Math.max(0, audio.getStreamVolume(stream)-1), 0); recreate(); });
    }

    private int[] streams() { return new int[]{AudioManager.STREAM_MUSIC, AudioManager.STREAM_RING, AudioManager.STREAM_NOTIFICATION, AudioManager.STREAM_ALARM, AudioManager.STREAM_SYSTEM}; }

    private void addAction(LinearLayout row, String label, Runnable action) {
        TextView b = new TextView(this); b.setText(label); b.setTextColor(accent); b.setTextSize(10); b.setTypeface(null, Typeface.BOLD); b.setGravity(Gravity.CENTER);
        b.setPadding(dp(8), dp(13), dp(8), dp(13)); b.setBackground(round(Color.rgb(33, 48, 47), 12));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1); p.setMargins(dp(3), 0, dp(3), 0); row.addView(b, p); b.setOnClickListener(v -> action.run());
    }

    private void addSlider(LinearLayout root, String name, int stream, String description) {
        LinearLayout card = card(root);
        LinearLayout top = new LinearLayout(this); top.setOrientation(LinearLayout.HORIZONTAL); top.setGravity(Gravity.CENTER_VERTICAL); card.addView(top);
        TextView title = new TextView(this); title.setText(name); title.setTextColor(Color.WHITE); title.setTextSize(16); title.setTypeface(null, Typeface.BOLD); top.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        TextView value = new TextView(this); value.setTextColor(accent); value.setTextSize(14); value.setTypeface(null, Typeface.BOLD); top.addView(value);
        TextView desc = new TextView(this); desc.setText(description); desc.setTextColor(muted); desc.setTextSize(12); desc.setPadding(0, dp(4), 0, dp(8)); card.addView(desc);
        SeekBar bar = new SeekBar(this); int max = audio.getStreamMaxVolume(stream); bar.setMax(max); bar.setProgress(audio.getStreamVolume(stream)); bar.setProgressTintList(android.content.res.ColorStateList.valueOf(accent)); bar.setThumbTintList(android.content.res.ColorStateList.valueOf(accent)); card.addView(bar);
        value.setText(percent(bar.getProgress(), max));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) { value.setText(percent(progress, max)); if (fromUser) audio.setStreamVolume(stream, progress, 0); }
            public void onStartTrackingTouch(SeekBar seekBar) {}
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    private String percent(int value, int max) { return (max == 0 ? 0 : Math.round(value * 100f / max)) + "%"; }
    private LinearLayout card(LinearLayout root) { LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(dp(16), dp(15), dp(16), dp(14)); c.setBackground(round(panel, 18)); c.setElevation(dp(5)); LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.setMargins(0, 0, 0, dp(12)); root.addView(c, p); return c; }
    private GradientDrawable round(int color, int radius) { GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d; }
    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }
}
