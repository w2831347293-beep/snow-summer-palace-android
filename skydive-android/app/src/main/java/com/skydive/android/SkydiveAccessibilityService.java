package com.skydive.android;
import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.os.Bundle;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.content.Intent;
import android.content.pm.PackageManager;

public class SkydiveAccessibilityService extends AccessibilityService {
    private static volatile SkydiveAccessibilityService instance;
    public static SkydiveAccessibilityService get() { return instance; }
    @Override public void onServiceConnected() { super.onServiceConnected(); instance = this; }
    @Override public void onAccessibilityEvent(AccessibilityEvent event) { }
    @Override public void onInterrupt() { }
    @Override public void onDestroy() { if (instance == this) instance = null; super.onDestroy(); }

    public boolean tap(float x, float y) {
        Path p = new Path(); p.moveTo(x, y);
        return dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(p, 0, 90)).build(), null, null);
    }
    public boolean swipe(float x1, float y1, float x2, float y2, long duration) {
        Path p = new Path(); p.moveTo(x1, y1); p.lineTo(x2, y2);
        return dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(p, 0, Math.max(120, duration))).build(), null, null);
    }
    public boolean typeText(String text) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;
        AccessibilityNodeInfo target = findFocusedEditable(root);
        if (target == null) target = findEditable(root);
        if (target == null) { root.recycle(); return false; }
        Bundle args = new Bundle(); args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text);
        boolean ok = target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args);
        target.recycle(); root.recycle(); return ok;
    }
    private AccessibilityNodeInfo findFocusedEditable(AccessibilityNodeInfo node) {
        if (node.isEditable() && node.isVisibleToUser() && node.isFocused()) return AccessibilityNodeInfo.obtain(node);
        for (int i=0; i<node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i); if (child == null) continue;
            AccessibilityNodeInfo found = findFocusedEditable(child); child.recycle();
            if (found != null) return found;
        }
        return null;
    }
    private AccessibilityNodeInfo findEditable(AccessibilityNodeInfo node) {
        if (node.isEditable() && node.isVisibleToUser()) return AccessibilityNodeInfo.obtain(node);
        for (int i=0; i<node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i); if (child == null) continue;
            AccessibilityNodeInfo found = findEditable(child); child.recycle();
            if (found != null) return found;
        }
        return null;
    }
    public boolean openApp(String packageName) {
        PackageManager pm = getPackageManager(); Intent i = pm.getLaunchIntentForPackage(packageName);
        if (i == null) return false;
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i); return true;
    }
}
