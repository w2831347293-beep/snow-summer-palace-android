package com.skydive.android;
import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.os.Bundle;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
public class SkydiveAccessibilityService extends AccessibilityService {
 private static volatile SkydiveAccessibilityService instance;
 public static SkydiveAccessibilityService get(){return instance;}
 @Override public void onServiceConnected(){super.onServiceConnected();instance=this;}
 @Override public void onAccessibilityEvent(AccessibilityEvent e){}
 @Override public void onInterrupt(){}
 @Override public void onDestroy(){if(instance==this)instance=null;super.onDestroy();}
 public boolean tap(float x,float y){Path p=new Path();p.moveTo(x,y);return dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(p,0,90)).build(),null,null);}
 public boolean swipe(float x1,float y1,float x2,float y2,long d){Path p=new Path();p.moveTo(x1,y1);p.lineTo(x2,y2);return dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(p,0,Math.max(120,d))).build(),null,null);}
 public boolean typeText(String s){AccessibilityNodeInfo r=getRootInActiveWindow();if(r==null)return false;AccessibilityNodeInfo n=findEditable(r);if(n==null){r.recycle();return false;}Bundle b=new Bundle();b.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,s);boolean ok=n.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,b);n.recycle();r.recycle();return ok;}
 private AccessibilityNodeInfo findEditable(AccessibilityNodeInfo n){if(n.isEditable()&&n.isVisibleToUser())return AccessibilityNodeInfo.obtain(n);for(int i=0;i<n.getChildCount();i++){AccessibilityNodeInfo c=n.getChild(i);if(c==null)continue;AccessibilityNodeInfo f=findEditable(c);c.recycle();if(f!=null)return f;}return null;}
 public boolean openApp(String pkg){PackageManager pm=getPackageManager();Intent i=pm.getLaunchIntentForPackage(pkg);if(i==null)return false;i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);return true;}
}
