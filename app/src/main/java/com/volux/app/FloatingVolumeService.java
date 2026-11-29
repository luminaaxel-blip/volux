package com.volux.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

public class FloatingVolumeService extends Service {
    private WindowManager wm;
    private AudioManager audio;
    private View bubble;
    private View panel;
    private WindowManager.LayoutParams bubbleParams;
    private WindowManager.LayoutParams panelParams;
    private final int white = Color.WHITE;
    private final int muted = Color.rgb(185, 194, 207);
    private final int cyan = Color.rgb(100, 205, 255);
    private final int purple = Color.rgb(174, 133, 255);
    private final int glass = Color.argb(242, 25, 29, 43);
    private boolean panelVisible = false;

    @Override public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        startForeground(41, makeNotification());
        showBubble();
    }

    private Notification makeNotification() {
        String channel = "volux_overlay";
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel c = new NotificationChannel(channel, "VOLUX Floating Control", NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
        }
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, channel) : new Notification.Builder(this);
        return b.setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
                .setContentTitle("VOLUX aktif")
                .setContentText("Kontrol volume melayang sedang berjalan")
                .setOngoing(true).build();
    }

    private void showBubble() {
        TextView icon = new TextView(this);
        icon.setText("♫");
        icon.setTextSize(25);
        icon.setTypeface(Typeface.DEFAULT_BOLD);
        icon.setTextColor(white);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(circle());
        icon.setElevation(dp(12));
        bubble = icon;
        bubbleParams = new WindowManager.LayoutParams(dp(58), dp(58),
                Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        bubbleParams.gravity = Gravity.TOP | Gravity.LEFT;
        bubbleParams.x = dp(12);
        bubbleParams.y = dp(240);
        icon.setOnTouchListener(new View.OnTouchListener() {
            float downX, downY;
            int startX, startY;
            boolean moved;
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    downX = e.getRawX(); downY = e.getRawY();
                    startX = bubbleParams.x; startY = bubbleParams.y; moved = false; return true;
                }
                if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    int dx = (int)(e.getRawX() - downX), dy = (int)(e.getRawY() - downY);
                    if (Math.abs(dx) + Math.abs(dy) > dp(5)) moved = true;
                    bubbleParams.x = Math.max(0, startX + dx);
                    bubbleParams.y = Math.max(0, startY + dy);
                    try { wm.updateViewLayout(bubble, bubbleParams); } catch (Exception ignored) {}
                    return true;
                }
                if (e.getAction() == MotionEvent.ACTION_UP) {
                    if (!moved) togglePanel();
                    return true;
                }
                return true;
            }
        });
        wm.addView(bubble, bubbleParams);
    }

    private void togglePanel() {
        if (panelVisible) hidePanel(); else showPanel();
    }

    private void showPanel() {
        if (panelVisible) return;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(17), dp(18), dp(16));
        box.setBackground(rounded(glass, 27, Color.argb(180, 104, 122, 166)));
        box.setElevation(dp(18));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);
        box.addView(header);
        TextView brand = new TextView(this);
        brand.setText("VOLUX");
        brand.setTextColor(white);
        brand.setTextSize(19);
        brand.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        header.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        TextView close = new TextView(this);
        close.setText("×");
        close.setTextSize(27);
        close.setTextColor(muted);
        close.setGravity(Gravity.CENTER);
        header.addView(close, new LinearLayout.LayoutParams(dp(34), dp(34)));
        close.setOnClickListener(v -> hidePanel());

        TextView caption = new TextView(this);
        caption.setText("FLOATING VOLUME CONTROL");
        caption.setTextColor(cyan);
        caption.setTextSize(9);
        caption.setTypeface(null, Typeface.BOLD);
        caption.setPadding(0, dp(2), 0, dp(13));
        box.addView(caption);

        addVolumeSlider(box, "Media", AudioManager.STREAM_MUSIC, "♫");
        addVolumeSlider(box, "Dering", AudioManager.STREAM_RING, "◖");
        addVolumeSlider(box, "Notifikasi", AudioManager.STREAM_NOTIFICATION, "✦");
        addVolumeSlider(box, "Alarm", AudioManager.STREAM_ALARM, "◷");
        addVolumeSlider(box, "Sistem", AudioManager.STREAM_SYSTEM, "⚙");

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(0, dp(12), 0, 0);
        box.addView(actions);
        TextView mute = actionButton("BISUKAN");
        actions.addView(mute, new LinearLayout.LayoutParams(0, dp(40), 1));
        TextView stop = actionButton("MATIKAN");
        LinearLayout.LayoutParams stopLp = new LinearLayout.LayoutParams(0, dp(40), 1);
        stopLp.leftMargin = dp(8);
        actions.addView(stop, stopLp);
        mute.setOnClickListener(v -> { for (int s : streams()) audio.setStreamVolume(s, 0, 0); refreshPanel(); });
        stop.setOnClickListener(v -> stopSelf());

        panel = box;
        panelParams = new WindowManager.LayoutParams(dp(292), WindowManager.LayoutParams.WRAP_CONTENT,
                Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        panelParams.gravity = Gravity.TOP | Gravity.LEFT;
        int screenW = getResources().getDisplayMetrics().widthPixels;
        panelParams.x = Math.max(dp(8), Math.min(bubbleParams.x - dp(220), screenW - dp(300)));
        panelParams.y = Math.max(dp(20), bubbleParams.y - dp(205));
        wm.addView(panel, panelParams);
        panelVisible = true;
    }

    private void addVolumeSlider(LinearLayout parent, String name, int stream, String symbol) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(dp(11), dp(8), dp(11), dp(7));
        row.setBackground(rounded(Color.argb(115, 75, 83, 111), 16, Color.argb(65, 255, 255, 255)));
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(-1, -2);
        rowLp.bottomMargin = dp(7);
        parent.addView(row, rowLp);

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(top);
        TextView label = new TextView(this);
        label.setText(symbol + "  " + name);
        label.setTextColor(white);
        label.setTextSize(12);
        label.setTypeface(null, Typeface.BOLD);
        top.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
        TextView value = new TextView(this);
        value.setTextColor(cyan);
        value.setTextSize(12);
        value.setTypeface(null, Typeface.BOLD);
        top.addView(value);

        SeekBar seek = new SeekBar(this);
        int max = audio.getStreamMaxVolume(stream);
        seek.setMax(max);
        seek.setProgress(audio.getStreamVolume(stream));
        seek.setProgressTintList(android.content.res.ColorStateList.valueOf(cyan));
        seek.setThumbTintList(android.content.res.ColorStateList.valueOf(purple));
        row.addView(seek);
        value.setText(percent(seek.getProgress(), max));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b, int progress, boolean fromUser) {
                value.setText(percent(progress, max));
                if (fromUser) audio.setStreamVolume(stream, progress, 0);
            }
            public void onStartTrackingTouch(SeekBar b) {}
            public void onStopTrackingTouch(SeekBar b) {}
        });
    }

    private void refreshPanel() {
        hidePanel();
        showPanel();
    }

    private void hidePanel() {
        if (panel != null) {
            try { wm.removeView(panel); } catch (Exception ignored) {}
            panel = null;
        }
        panelVisible = false;
    }

    private TextView actionButton(String text) {
        TextView b = new TextView(this);
        b.setText(text);
        b.setTextColor(white);
        b.setTextSize(10);
        b.setTypeface(null, Typeface.BOLD);
        b.setGravity(Gravity.CENTER);
        b.setBackground(rounded(Color.argb(170, 66, 83, 117), 13, Color.argb(100, 151, 165, 210)));
        return b;
    }

    private int[] streams() {
        return new int[]{AudioManager.STREAM_MUSIC, AudioManager.STREAM_RING, AudioManager.STREAM_NOTIFICATION, AudioManager.STREAM_ALARM, AudioManager.STREAM_SYSTEM};
    }
    private String percent(int value, int max) { return (max == 0 ? 0 : Math.round(value * 100f / max)) + "%"; }
    private GradientDrawable circle() {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Color.rgb(62, 125, 161), Color.rgb(88, 75, 144)});
        d.setShape(GradientDrawable.OVAL);
        d.setStroke(dp(1), Color.argb(150, 210, 220, 255));
        return d;
    }
    private GradientDrawable rounded(int color, int radius, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        d.setStroke(dp(1), stroke);
        return d;
    }
    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }

    @Override public int onStartCommand(Intent intent, int flags, int startId) { return START_STICKY; }
    @Override public void onDestroy() {
        hidePanel();
        if (bubble != null) {
            try { wm.removeView(bubble); } catch (Exception ignored) {}
            bubble = null;
        }
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent) { return null; }
}
