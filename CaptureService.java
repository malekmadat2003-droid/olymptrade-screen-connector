package com.olymptrade.connector;

import android.app.Service;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.graphics.Bitmap;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.IBinder;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;

public class CaptureService extends Service {
    private MediaProjection projection;
    private VirtualDisplay display;
    private ImageReader reader;
    private static final String CHANNEL = "screen_capture";

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        createNotification();
        int resultCode = intent.getIntExtra("resultCode", 0);
        Intent data = intent.getParcelableExtra("data");
        if (data == null) { stopSelf(); return START_NOT_STICKY; }
        MediaProjectionManager mgr = (MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);
        projection = mgr.getMediaProjection(resultCode, data);
        DisplayMetrics metrics = new DisplayMetrics();
        WindowManager wm = (WindowManager)getSystemService(WINDOW_SERVICE);
        wm.getDefaultDisplay().getRealMetrics(metrics);
        int width = metrics.widthPixels, height = metrics.heightPixels, density = metrics.densityDpi;
        reader = ImageReader.newInstance(width, height, android.graphics.PixelFormat.RGBA_8888, 2);
        reader.setOnImageAvailableListener(r -> {
            Image image = null;
            try {
                image = r.acquireLatestImage();
                if (image == null) return;
                Image.Plane plane = image.getPlanes()[0];
                ByteBuffer buffer = plane.getBuffer();
                int pixelStride = plane.getPixelStride(), rowStride = plane.getRowStride();
                int rowPadding = rowStride - pixelStride * width;
                Bitmap full = Bitmap.createBitmap(width + rowPadding / pixelStride, height, Bitmap.Config.ARGB_8888);
                full.copyPixelsFromBuffer(buffer);
                Bitmap cropped = Bitmap.createBitmap(full, 0, 0, width, height);
                File out = new File(getCacheDir(), "latest_screen.jpg");
                try (FileOutputStream fos = new FileOutputStream(out)) { cropped.compress(Bitmap.CompressFormat.JPEG, 65, fos); }
                full.recycle(); cropped.recycle();
            } catch (Exception ignored) { }
            finally { if (image != null) image.close(); }
        }, null);
        projection.registerCallback(new MediaProjection.Callback() { @Override public void onStop() { stopSelf(); } }, null);
        display = projection.createVirtualDisplay("OlymptradeScreen", width, height, density, DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader.getSurface(), null, null);
        return START_NOT_STICKY;
    }

    private void createNotification() {
        NotificationManager nm = (NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Screen capture", NotificationManager.IMPORTANCE_LOW));
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        b.setContentTitle("Olymptrade AI Connector").setContentText("Akses layar sedang aktif").setSmallIcon(android.R.drawable.ic_menu_view).setOngoing(true);
        startForeground(22, b.build());
    }
    @Override public void onDestroy() {
        if (display != null) display.release(); if (reader != null) reader.close(); if (projection != null) projection.stop(); super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent) { return null; }
}
