package com.volux.app;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.*;
import android.view.*;
import android.widget.*;

public class FloatingVolumeService extends Service {
    private WindowManager wm;
    private AudioManager audio;
    private View bubble, panel;
    private WindowManager.LayoutParams bubbleLp, panelLp;
    private boolean opened = false;
    private int selected = AudioManager.STREAM_MUSIC;
    private VerticalBar volumeBar;
    private TextView valueText, titleText;
    private final int[] streams = {AudioManager.STREAM_MUSIC, AudioManager.STREAM_RING,
            AudioManager.STREAM_NOTIFICATION, AudioManager.STREAM_ALARM, AudioManager.STREAM_SYSTEM};
    private final String[] names = {"Media", "Dering", "Notifikasi", "Alarm", "Sistem"};

    private int dp(float n) {
        return (int)(n * getResources().getDisplayMetrics().density + .5f);
    }

    @Override public void onCreate() {
        super.onCreate();
        wm = (WindowManager)getSystemService(WINDOW_SERVICE);
        audio = (AudioManager)getSystemService(AUDIO_SERVICE);
        startForeground(9, makeNotification());
        showBubble();
    }

    private Notification makeNotification() {
        String channel = "volux_controls";
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel c = new NotificationChannel(channel, "VOLUX controls", NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
        }
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, channel) : new Notification.Builder(this);
        return b.setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
                .setContentTitle("VOLUX aktif")
                .setContentText("Kontrol volume melayang siap digunakan")
                .setOngoing(true).build();
    }

    private int windowType() {
        return Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
    }

    private void showBubble() {
        android.content.SharedPreferences prefs = getSharedPreferences("volux", MODE_PRIVATE);
        int size = 40 + prefs.getInt("size", 8);
        int opacity = prefs.getInt("opacity", 18);

        TextView b = new TextView(this);
        b.setText("V");
        b.setTextSize(11);
        b.setTypeface(null, 1);
        b.setGravity(Gravity.CENTER);
        b.setTextColor(Color.argb(Math.max(35, opacity * 255 / 100), 255, 255, 255));
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(Color.argb(Math.max(18, opacity * 150 / 100), 75, 87, 105));
        bg.setStroke(dp(1), Color.argb(Math.max(25, opacity * 210 / 100), 225, 232, 242));
        b.setBackground(bg);
        bubble = b;

        bubbleLp = new WindowManager.LayoutParams(dp(size), dp(size), windowType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        bubbleLp.gravity = Gravity.TOP | Gravity.LEFT;
        bubbleLp.x = prefs.getInt("x", dp(120));
        bubbleLp.y = prefs.getInt("y", dp(260));

        b.setOnTouchListener(new View.OnTouchListener() {
            float downX, downY;
            int originX, originY;
            boolean dragged;
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    downX = e.getRawX(); downY = e.getRawY();
                    originX = bubbleLp.x; originY = bubbleLp.y; dragged = false;
                    return true;
                }
                if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    int dx = (int)(e.getRawX() - downX), dy = (int)(e.getRawY() - downY);
                    if (Math.abs(dx) + Math.abs(dy) > dp(5)) dragged = true;
                    int sw = getResources().getDisplayMetrics().widthPixels;
                    int sh = getResources().getDisplayMetrics().heightPixels;
                    bubbleLp.x = Math.max(0, Math.min(sw - dp(size), originX + dx));
                    bubbleLp.y = Math.max(0, Math.min(sh - dp(size), originY + dy));
                    try { wm.updateViewLayout(bubble, bubbleLp); } catch (Exception ignored) {}
                    return true;
                }
                if (e.getAction() == MotionEvent.ACTION_UP) {
                    if (dragged) {
                        getSharedPreferences("volux", MODE_PRIVATE).edit()
                                .putInt("x", bubbleLp.x).putInt("y", bubbleLp.y).apply();
                    } else togglePanel();
                    return true;
                }
                return true;
            }
        });
        wm.addView(b, bubbleLp);
    }

    private void togglePanel() {
        if (opened) hidePanel(); else showPanel();
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(null, 1);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private void showPanel() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(16), dp(13), dp(16), dp(12));
        root.setBackground(rounded(0xf21b2029, 25));
        root.setElevation(dp(18));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);
        TextView brand = text("VOLUX", 11, 0xffaeb9c8, true);
        brand.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        header.addView(brand, new LinearLayout.LayoutParams(0, dp(25), 1));
        TextView close = text("×", 23, 0xffaeb9c8, false);
        header.addView(close, new LinearLayout.LayoutParams(dp(28), dp(28)));
        root.addView(header, new LinearLayout.LayoutParams(-1, dp(28)));
        close.setOnClickListener(v -> hidePanel());

        titleText = text(currentName(), 14, Color.WHITE, true);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, dp(24));
        tp.topMargin = dp(3);
        root.addView(titleText, tp);

        valueText = text(currentVolume() + " / " + maxVolume(), 12, 0xff9da8b7, false);
        LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(-1, dp(21));
        root.addView(valueText, vp);

        volumeBar = new VerticalBar(this);
        volumeBar.setMax(maxVolume());
        volumeBar.setProgress(currentVolume());
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(dp(68), dp(142));
        bp.topMargin = dp(9);
        root.addView(volumeBar, bp);
        volumeBar.setOnProgressChanged(value -> {
            try {
                audio.setStreamVolume(selected, value, AudioManager.FLAG_SHOW_UI);
                int actual = audio.getStreamVolume(selected);
                volumeBar.setProgress(actual);
                valueText.setText(actual + " / " + maxVolume());
            } catch (Exception ex) {
                Toast.makeText(this, "Volume tidak bisa diubah oleh sistem.", Toast.LENGTH_SHORT).show();
            }
        });

        TextView mute = text("MUTE", 10, 0xffd5dce6, true);
        mute.setBackground(rounded(0xff303946, 18));
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(dp(76), dp(29));
        mp.topMargin = dp(8);
        root.addView(mute, mp);
        mute.setOnClickListener(v -> {
            try {
                audio.setStreamVolume(selected, 0, AudioManager.FLAG_SHOW_UI);
                refreshVolumeDisplay();
            } catch (Exception ignored) {}
        });

        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout choices = new LinearLayout(this);
        choices.setOrientation(LinearLayout.HORIZONTAL);
        choices.setGravity(Gravity.CENTER_VERTICAL);
        for (int i = 0; i < names.length; i++) {
            final int index = i;
            TextView chip = text(names[i], 10, i == indexOf(selected) ? Color.WHITE : 0xff9ca7b6, i == indexOf(selected));
            chip.setPadding(dp(11), 0, dp(11), 0);
            chip.setBackground(rounded(i == indexOf(selected) ? 0xff465366 : 0xff282f39, 18));
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, dp(32));
            cp.setMargins(dp(3), 0, dp(3), 0);
            choices.addView(chip, cp);
            chip.setOnClickListener(v -> {
                selected = streams[index];
                hidePanel();
                showPanel();
            });
        }
        scroll.addView(choices);
        LinearLayout.LayoutParams scp = new LinearLayout.LayoutParams(-1, dp(36));
        scp.topMargin = dp(12);
        root.addView(scroll, scp);

        panel = root;
        panelLp = new WindowManager.LayoutParams(dp(224), WindowManager.LayoutParams.WRAP_CONTENT,
                windowType(), WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT);
        panelLp.gravity = Gravity.TOP | Gravity.LEFT;
        int sw = getResources().getDisplayMetrics().widthPixels;
        panelLp.x = Math.max(0, Math.min(sw - dp(224), bubbleLp.x + dp(20) - dp(112)));
        panelLp.y = Math.max(dp(8), bubbleLp.y - dp(365));
        wm.addView(panel, panelLp);
        opened = true;
    }

    private String currentName() { return names[indexOf(selected)]; }
    private int maxVolume() { return Math.max(1, audio.getStreamMaxVolume(selected)); }
    private int currentVolume() { return audio.getStreamVolume(selected); }

    private void refreshVolumeDisplay() {
        if (volumeBar != null) volumeBar.setProgress(currentVolume());
        if (valueText != null) valueText.setText(currentVolume() + " / " + maxVolume());
    }

    private int indexOf(int stream) {
        for (int i = 0; i < streams.length; i++) if (streams[i] == stream) return i;
        return 0;
    }

    private void hidePanel() {
        if (panel != null) {
            try { wm.removeView(panel); } catch (Exception ignored) {}
            panel = null;
        }
        volumeBar = null; valueText = null; titleText = null;
        opened = false;
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (bubble != null) {
            try { wm.removeView(bubble); } catch (Exception ignored) {}
            bubble = null;
            showBubble();
        }
        return START_STICKY;
    }

    @Override public void onDestroy() {
        hidePanel();
        if (bubble != null) { try { wm.removeView(bubble); } catch (Exception ignored) {} }
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }

    private interface BarListener { void change(int value); }

    private class VerticalBar extends View {
        private int max = 100, progress = 50;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private BarListener listener;
        VerticalBar(Context context) { super(context); setClickable(true); }
        void setMax(int value) { max = Math.max(1, value); invalidate(); }
        void setProgress(int value) { progress = Math.max(0, Math.min(max, value)); invalidate(); }
        void setOnProgressChanged(BarListener callback) { listener = callback; }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight();
            float inset = dp(3), top = inset, bottom = h - inset;
            paint.setColor(0xff343c48);
            canvas.drawRoundRect(inset, top, w - inset, bottom, w / 2, w / 2, paint);
            float fill = (bottom - top) * progress / (float)max;
            paint.setColor(Color.WHITE);
            canvas.save();
            canvas.clipRect(0, bottom - fill, w, bottom);
            canvas.drawRoundRect(inset, top, w - inset, bottom, w / 2, w / 2, paint);
            canvas.restore();
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            if (event.getAction() == MotionEvent.ACTION_DOWN ||
                    event.getAction() == MotionEvent.ACTION_MOVE ||
                    event.getAction() == MotionEvent.ACTION_UP) {
                float ratio = 1f - Math.max(0f, Math.min(1f, event.getY() / Math.max(1, getHeight())));
                progress = Math.round(ratio * max);
                invalidate();
                if (listener != null) listener.change(progress);
                return true;
            }
            return true;
        }
    }
}