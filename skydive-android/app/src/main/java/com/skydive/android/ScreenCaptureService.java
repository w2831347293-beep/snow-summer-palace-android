package com.skydive.android;
import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.*;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import java.nio.ByteBuffer;
public class ScreenCaptureService extends Service {
 public static volatile Bitmap latestFrame; private static volatile ScreenCaptureService instance;
 private MediaProjection projection; private VirtualDisplay display; private ImageReader reader; private final Handler handler=new Handler(Looper.getMainLooper());
 public static ScreenCaptureService get(){return instance;}
 @Override public void onCreate(){super.onCreate();instance=this;}
 @Override public int onStartCommand(Intent intent,int flags,int id){createNotification();if(intent!=null&&intent.hasExtra("resultCode")){int code=intent.getIntExtra("resultCode",Activity.RESULT_CANCELED);Intent data=Build.VERSION.SDK_INT>=33?intent.getParcelableExtra("data",Intent.class):intent.getParcelableExtra("data");if(data!=null)startProjection(code,data);}return START_NOT_STICKY;}
 private void createNotification(){String ch="skydive_capture";if(Build.VERSION.SDK_INT>=26){NotificationChannel c=new NotificationChannel(ch,"屏幕共享",NotificationManager.IMPORTANCE_LOW);getSystemService(NotificationManager.class).createNotificationChannel(c);}Notification n=new Notification.Builder(this,ch).setContentTitle("Skydive 正在读取屏幕").setContentText("仅在你启动的任务期间运行").setSmallIcon(android.R.drawable.ic_menu_view).build();if(Build.VERSION.SDK_INT>=29)startForeground(22,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);else startForeground(22,n);}
 private void startProjection(int code,Intent data){MediaProjectionManager m=(MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);projection=m.getMediaProjection(code,data);projection.registerCallback(new MediaProjection.Callback(){@Override public void onStop(){stopSelf();}},handler);WindowManager wm=(WindowManager)getSystemService(WINDOW_SERVICE);DisplayMetrics dm=new DisplayMetrics();wm.getDefaultDisplay().getRealMetrics(dm);int w=dm.widthPixels,h=dm.heightPixels,dpi=dm.densityDpi;reader=ImageReader.newInstance(w,h,PixelFormat.RGBA_8888,2);display=projection.createVirtualDisplay("SkydiveScreen",w,h,dpi,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader.getSurface(),null,handler);reader.setOnImageAvailableListener(r->{Image image=null;try{image=r.acquireLatestImage();if(image==null)return;Image.Plane p=image.getPlanes()[0];ByteBuffer b=p.getBuffer();int px=p.getPixelStride(),row=p.getRowStride();Bitmap raw=Bitmap.createBitmap(row/px,image.getHeight(),Bitmap.Config.ARGB_8888);raw.copyPixelsFromBuffer(b);Bitmap crop=Bitmap.createBitmap(raw,0,0,image.getWidth(),image.getHeight());if(latestFrame!=null)latestFrame.recycle();latestFrame=crop;raw.recycle();}catch(Exception ignored){}finally{if(image!=null)image.close();}},handler);}
 @Override public void onDestroy(){if(display!=null)display.release();if(reader!=null)reader.close();if(projection!=null)projection.stop();if(latestFrame!=null){latestFrame.recycle();latestFrame=null;}if(instance==this)instance=null;super.onDestroy();}
 @Override public IBinder onBind(Intent i){return null;}
}
