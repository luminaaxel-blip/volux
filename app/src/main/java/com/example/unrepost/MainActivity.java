package com.example.unrepost;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.IntentFilter;

public class MainActivity extends Activity {
    private TextView status, count, log;
    private BroadcastReceiver receiver;

    private int dp(int v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().setStatusBarColor(0xff101318);
        getWindow().setNavigationBarColor(0xff101318);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22), dp(30), dp(22), dp(24));
        page.setBackgroundColor(0xff101318);

        TextView title = new TextView(this);
        title.setText("UnRepost");
        title.setTextSize(29);
        title.setTextColor(Color.WHITE);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        page.addView(title);

        TextView sub = text("Bantu membatalkan repost TikTok dengan kontrol manual.", 14, 0xffaab3c0);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = dp(6); sp.bottomMargin = dp(24);
        page.addView(sub, sp);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(17), dp(17), dp(17), dp(17));
        GradientDrawable panelBg = new GradientDrawable();
        panelBg.setColor(0xff1b222c); panelBg.setCornerRadius(dp(18));
        panel.setBackground(panelBg);

        panel.addView(text("STATUS LAYANAN", 11, 0xff8f9bab));
        status = text("Tidak aktif", 18, Color.WHITE);
        status.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(7); panel.addView(status, p);
        count = text("Tindakan berhasil dikirim: 0", 13, 0xffc0cad6);
        p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = dp(12); panel.addView(count, p);
        page.addView(panel);

        Button access = button("BUKA PENGATURAN ACCESSIBILITY", 0xff303b4a, Color.WHITE);
        addButton(page, access, 18);
        access.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

        Button start = button("MULAI", 0xffdce7f3, 0xff111923);
        addButton(page, start, 9);
        start.setOnClickListener(v -> {
            getSharedPreferences("unrepost", MODE_PRIVATE).edit().putBoolean("running", true).apply();
            status.setText("Aktif — buka menu repost di TikTok");
            RepostAccessibilityService.requestScan();
        });

        Button stop = button("BERHENTI", 0xff303b4a, Color.WHITE);
        addButton(page, stop, 9);
        stop.setOnClickListener(v -> {
            getSharedPreferences("unrepost", MODE_PRIVATE).edit().putBoolean("running", false).apply();
            status.setText("Dihentikan");
            RepostAccessibilityService.stopAutomation();
        });

        TextView note = text("Cara pakai: aktifkan layanan UnRepost di pengaturan Accessibility. Di TikTok, buka repost milikmu lalu buka menu bagikan/opsi sampai tombol Batalkan Repost terlihat. UnRepost hanya menekan label yang cocok persis. Pindah ke repost berikutnya secara manual.", 13, 0xffaab3c0);
        p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = dp(18); page.addView(note, p);

        TextView logTitle = text("LOG", 11, 0xff8f9bab);
        p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = dp(22); page.addView(logTitle, p);
        log = text("Belum ada aktivitas.", 12, 0xffc0cad6);
        p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = dp(7); page.addView(log, p);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(page);
        setContentView(scroll);

        receiver = new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) { refresh(); }
        };
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            registerReceiver(receiver, new IntentFilter("com.example.unrepost.UPDATE"), Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(receiver, new IntentFilter("com.example.unrepost.UPDATE"));
        }
        refresh();
    }

    private void refresh() {
        if (status == null) return;
        android.content.SharedPreferences prefs = getSharedPreferences("unrepost", MODE_PRIVATE);
        status.setText(prefs.getBoolean("running", false) ? "Aktif" : "Tidak aktif");
        count.setText("Tindakan berhasil dikirim: " + prefs.getInt("count", 0));
        log.setText(prefs.getString("log", "Belum ada aktivitas."));
    }

    private TextView text(String s, int size, int color) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); return t;
    }
    private Button button(String s, int bg, int fg) {
        Button b = new Button(this); b.setText(s); b.setTextSize(12); b.setAllCaps(false);
        b.setTextColor(fg); b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        GradientDrawable d = new GradientDrawable(); d.setColor(bg); d.setCornerRadius(dp(14)); b.setBackground(d); return b;
    }
    private void addButton(LinearLayout page, Button b, int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(50)); p.topMargin = dp(top); page.addView(b, p);
    }
    @Override protected void onDestroy() {
        if (receiver != null) unregisterReceiver(receiver);
        super.onDestroy();
    }
}
