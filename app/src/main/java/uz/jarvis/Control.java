package uz.jarvis;

import android.accessibilityservice.*;
import android.content.Intent;
import android.graphics.Path;
import android.provider.Settings;
import android.view.accessibility.*;

public class Control extends AccessibilityService {
    static Control on;

    @Override protected void onServiceConnected() { on = this; }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
    @Override public void onInterrupt() {}
    @Override public boolean onUnbind(Intent i) { on = null; return false; }

    static boolean knows(String c) {
        return c.matches("(go )?(back|home)|recent apps|notifications|lock (the )?(screen|phone)"
                + "|(take a )?screenshot|scroll (up|down)|swipe (left|right)|(tap|click) .+");
    }

    static boolean fromApp(MainActivity a, String c) {
        if (c.contains("phone control") || (knows(c) && on == null)) {
            a.say("Turn on Jarvis in accessibility settings");
            a.startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            return true;
        }
        if (!knows(c)) return false;
        a.moveTaskToBack(true);
        a.handler.postDelayed(() -> on.act(c), 900);
        return true;
    }

    void act(String c) {
        if (c.endsWith("back")) performGlobalAction(GLOBAL_ACTION_BACK);
        else if (c.endsWith("home")) performGlobalAction(GLOBAL_ACTION_HOME);
        else if (c.equals("recent apps")) performGlobalAction(GLOBAL_ACTION_RECENTS);
        else if (c.equals("notifications")) performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS);
        else if (c.startsWith("lock")) performGlobalAction(8); // LOCK_SCREEN
        else if (c.endsWith("screenshot")) performGlobalAction(9); // SCREENSHOT
        else if (c.equals("scroll down")) swipe(.5f, .75f, .5f, .3f);
        else if (c.equals("scroll up")) swipe(.5f, .3f, .5f, .75f);
        else if (c.equals("swipe left")) swipe(.85f, .5f, .15f, .5f);
        else if (c.equals("swipe right")) swipe(.15f, .5f, .85f, .5f);
        else tap(c.substring(c.indexOf(' ') + 1));
    }

    void swipe(float x1, float y1, float x2, float y2) {
        int w = getResources().getDisplayMetrics().widthPixels;
        int h = getResources().getDisplayMetrics().heightPixels;
        Path p = new Path();
        p.moveTo(x1 * w, y1 * h);
        p.lineTo(x2 * w, y2 * h);
        dispatchGesture(new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(p, 0, 300)).build(), null, null);
    }

    void tap(String text) {
        // pul va o'chirish tugmalarini faqat qo'lda bosing
        if (text.matches(".*\\b(pay|buy|transfer|delete)\\b.*")) return;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;
        for (AccessibilityNodeInfo n : root.findAccessibilityNodeInfosByText(text)) {
            for (AccessibilityNodeInfo x = n; x != null; x = x.getParent()) {
                if (x.isClickable()) {
                    x.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                    return;
                }
            }
        }
    }
}
