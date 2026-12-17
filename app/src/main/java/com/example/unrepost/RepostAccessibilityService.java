package com.example.unrepost;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.os.Handler;
import android.os.Looper;
import android.content.Intent;
import java.util.Random;

public class RepostAccessibilityService extends AccessibilityService {
    private static RepostAccessibilityService instance;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();
    private int misses = 0;
    private boolean scanQueued = false;
    private long lastAction = 0;

    private final Runnable scanTask = new Runnable() {
        @Override public void run() {
            scanQueued = false;
            if (!isRunning()) return;
            AccessibilityNodeInfo root = getRootInActiveWindow();
            if (root == null) { miss(); return; }
            AccessibilityNodeInfo target = findCancelNode(root);
            if (target != null && target.isClickable()) {
                boolean clicked = target.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                if (clicked) {
                    lastAction = System.currentTimeMillis();
                    misses = 0;
                    addCount();
                    log("Label pembatalan repost diketuk. Periksa hasilnya di TikTok.");
                } else {
                    miss();
                }
            } else {
                miss();
            }
        }
    };

    @Override public void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
        log("Layanan Accessibility terhubung.");
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (!isRunning() || event == null) return;
        String pkg = event.getPackageName() == null ? "" : event.getPackageName().toString();
        if (!pkg.equals("com.zhiliaoapp.musically") && !pkg.equals("com.ss.android.ugc.trill")) return;
        if (event.getEventType() == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED ||
            event.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            queueScan();
        }
    }

    @Override public void onInterrupt() { stopAutomation(); }

    private void queueScan() {
        if (scanQueued || System.currentTimeMillis() - lastAction < 2500) return;
        scanQueued = true;
        handler.postDelayed(scanTask, 2000 + random.nextInt(3001));
    }

    private AccessibilityNodeInfo findCancelNode(AccessibilityNodeInfo node) {
        if (node == null) return null;
        if (RepostKeywords.isCancelLabel(node.getText()) ||
            RepostKeywords.isCancelLabel(node.getContentDescription())) {
            if (node.isClickable()) return node;
            // Accessibility tree sometimes exposes the label on a child of the clickable row.
            AccessibilityNodeInfo parent = node.getParent();
            if (parent != null && parent.isClickable()) return parent;
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo found = findCancelNode(node.getChild(i));
            if (found != null) return found;
        }
        return null;
    }

    private boolean isRunning() {
        return getSharedPreferences("unrepost", MODE_PRIVATE).getBoolean("running", false);
    }

    private void miss() {
        misses++;
        log("Tombol pembatalan tidak ditemukan (" + misses + "/3).");
        if (misses >= 3) {
            getSharedPreferences("unrepost", MODE_PRIVATE).edit().putBoolean("running", false).apply();
            log("Dihentikan otomatis karena 3 pemindaian gagal. Periksa bahasa/tampilan TikTok.");
        }
    }

    private void addCount() {
        android.content.SharedPreferences p = getSharedPreferences("unrepost", MODE_PRIVATE);
        p.edit().putInt("count", p.getInt("count", 0) + 1).apply();
        broadcastUpdate();
    }

    private void log(String message) {
        android.content.SharedPreferences p = getSharedPreferences("unrepost", MODE_PRIVATE);
        String old = p.getString("log", "");
        String next = message + "\n" + old;
        if (next.length() > 1400) next = next.substring(0, 1400);
        p.edit().putString("log", next).apply();
        broadcastUpdate();
    }

    private void broadcastUpdate() {
        sendBroadcast(new Intent("com.example.unrepost.UPDATE"));
    }

    public static void requestScan() {
        if (instance != null) instance.queueScan();
    }

    public static void stopAutomation() {
        if (instance != null) {
            instance.handler.removeCallbacks(instance.scanTask);
            instance.scanQueued = false;
            instance.log("Dihentikan oleh pengguna.");
        }
    }
}
