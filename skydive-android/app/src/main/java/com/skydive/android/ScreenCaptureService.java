package com.skydive.android;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;

/** Low-rate, downscaled screen capture. Never retains full-resolution Bitmaps. */
public class ScreenCaptureService extends Service {
    private static volatile ScreenCaptureService instance;
    private static volatile byte[] latestFrameJpeg;
    private static volatile int frameWidth, frameHeight, screenWidth, screenHeight;
    private static volatile float coordinateScaleX = 1f, coordinateScaleY = 1f;
    private MediaProjection projection;
    private VirtualDisplay display;
    private ImageReader reader;
    private HandlerThread captureThread;
    private Handler captureHandler;
    private volatile long lastFrameAt;
    private static final long MIN_FRAME_INTERVAL_MS = 900;
    private static final int MAX_FRAME_EDGE = 900;

    public static ScreenCaptureService get() { return instance; }
    public static byte[] copyLatestFrame() {
        byte[] frame = latestFrameJpeg;
        return frame == null ? null : frame.clone();
    }
    public static float mapX(float x) { return Math.max(0, Math.min(screenWidth - 1, x * coordinateScaleX)); }
    public static float mapY(float y) { return Math.max(0, Math.min(screenHeight - 1, y * coordinateScaleY)); }

    @Override public void onCreate() {
        super.onCreate();
        instance = this;
        captureThread = new HandlerThread("SkydiveCapture", android.os.Process.THREAD_PRIORITY_BACKGROUND);
        captureThread.start();
        captureHandler = new Handler(captureThread.getLooper());
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        createNotification();
        if (intent == null || !intent.hasExtra("resultCode")) { stopSelf(startId); return START_NOT_STICKY; }
        int code = intent.getIntExtra("resultCode", Activity.RESULT_CANCELED);
        Intent data = Build.VERSION.SDK_INT >= 33 ? intent.getParcelableExtra("data", Intent.class) : intent.getParcelableExtra("data");
        if (data == null || code != Activity.RESULT_OK) { stopSelf(startId); return START_NOT_STICKY; }
        try { startProjection(code, data); } catch (Exception e) { stopSelf(startId); }
        return START_NOT_STICKY;
    }

    private void createNotification() {
        String channel = "skydive_capture";
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel c = new NotificationChannel(channel, "屏幕共享", NotificationManager.IMPORTANCE_LOW);
            getSystemService(NotificationManager.class).createNotificationChannel(c);
        }
        Notification n = new Notification.Builder(this, channel).setContentTitle("Skydive 屏幕观察已开启")
                .setContentText("低频采集；点击应用内停止按钮可立即关闭")
                .setSmallIcon(android.R.drawable.ic_menu_view).build();
        if (Build.VERSION.SDK_INT >= 29) startForeground(22, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
        else startForeground(22, n);
    }

    private void startProjection(int code, Intent data) {
        MediaProjectionManager manager = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
        projection = manager.getMediaProjection(code, data);
        if (projection == null) throw new IllegalStateException("MediaProjection unavailable");
        projection.registerCallback(new MediaProjection.Callback() { @Override public void onStop() { stopSelf(); } }, captureHandler);
        WindowManager wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        DisplayMetrics dm = new DisplayMetrics();
        wm.getDefaultDisplay().getRealMetrics(dm);
        screenWidth = dm.widthPixels; screenHeight = dm.heightPixels;
        int dpi = dm.densityDpi;
        float scale = Math.min(1f, MAX_FRAME_EDGE / (float) Math.max(screenWidth, screenHeight));
        frameWidth = Math.max(1, Math.round(screenWidth * scale));
        frameHeight = Math.max(1, Math.round(screenHeight * scale));
        coordinateScaleX = screenWidth / (float) frameWidth;
        coordinateScaleY = screenHeight / (float) frameHeight;
        reader = ImageReader.newInstance(screenWidth, screenHeight, PixelFormat.RGBA_8888, 2);
        display = projection.createVirtualDisplay("SkydiveScreen", screenWidth, screenHeight, dpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader.getSurface(), null, captureHandler);
        reader.setOnImageAvailableListener(this::consumeFrame, captureHandler);
    }

    private void consumeFrame(ImageReader source) {
        Image image = null;
        Bitmap full = null, scaled = null;
        try {
            long now = android.os.SystemClock.elapsedRealtime();
            if (now - lastFrameAt < MIN_FRAME_INTERVAL_MS) { image = source.acquireLatestImage(); return; }
            image = source.acquireLatestImage();
            if (image == null) return;
            lastFrameAt = now;
            Image.Plane plane = image.getPlanes()[0];
            ByteBuffer src = plane.getBuffer().duplicate();
            int pixelStride = plane.getPixelStride(), rowStride = plane.getRowStride();
            int width = image.getWidth(), height = image.getHeight();
            byte[] compactPixels = new byte[width * height * pixelStride];
            for (int y = 0; y < height; y++) {
                src.position(y * rowStride);
                src.get(compactPixels, y * width * pixelStride, width * pixelStride);
            }
            full = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            full.copyPixelsFromBuffer(ByteBuffer.wrap(compactPixels));
            scaled = Bitmap.createScaledBitmap(full, frameWidth, frameHeight, false);
            ByteArrayOutputStream out = new ByteArrayOutputStream(160 * 1024);
            scaled.compress(Bitmap.CompressFormat.JPEG, 58, out);
            latestFrameJpeg = out.toByteArray();
        } catch (Throwable ignored) {
            // Dropping a frame is preferable to crashing the capture service.
        } finally {
            if (image != null) image.close();
            if (scaled != null && scaled != full) scaled.recycle();
            if (full != null) full.recycle();
        }
    }

    @Override public void onDestroy() {
        latestFrameJpeg = null; screenWidth = screenHeight = frameWidth = frameHeight = 0;
        if (display != null) { display.release(); display = null; }
        if (reader != null) { reader.setOnImageAvailableListener(null, null); reader.close(); reader = null; }
        if (projection != null) { projection.stop(); projection = null; }
        if (captureThread != null) { captureThread.quitSafely(); captureThread = null; }
        if (instance == this) instance = null;
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent) { return null; }
}
