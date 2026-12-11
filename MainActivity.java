package com.olymptrade.connector;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import java.io.File;

public class MainActivity extends Activity {
    private static final int REQUEST_CAPTURE = 7001;
    private TextView status;
    private ImageView preview;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable refresh = new Runnable() {
        @Override public void run() {
            File f = new File(getCacheDir(), "latest_screen.jpg");
            if (f.exists() && f.length() > 0) {
                preview.setImageBitmap(BitmapFactory.decodeFile(f.getAbsolutePath()));
                status.setText("Akses layar aktif. Gambar diperbarui otomatis.\nAnalisis AI belum diaktifkan.");
            }
            handler.postDelayed(this, 1200);
        }
    };

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 48, 32, 24);
        root.setBackgroundColor(0xFF101820);
        TextView title = new TextView(this);
        title.setText("OLYMPTRADE AI CONNECTOR"); title.setTextSize(23); title.setTextColor(0xFFFFFFFF);
        root.addView(title);
        status = new TextView(this); status.setText("Siap meminta izin berbagi layar Android."); status.setTextSize(16); status.setTextColor(0xFFFFD166); status.setPadding(0,24,0,24); root.addView(status);
        Button start = new Button(this); start.setText("MULAI AKSES LAYAR"); root.addView(start);
        Button stop = new Button(this); stop.setText("HENTIKAN AKSES"); root.addView(stop);
        preview = new ImageView(this); preview.setAdjustViewBounds(true); preview.setScaleType(ImageView.ScaleType.FIT_CENTER); preview.setBackgroundColor(0xFF202020);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, 0, 1); lp.topMargin = 24; root.addView(preview, lp);
        TextView note = new TextView(this); note.setText("Gunakan hanya pada chart milik sendiri. Android akan menampilkan dialog izin resmi. Aplikasi ini tidak meminta password, OTP, cookie, atau melakukan transaksi."); note.setTextColor(0xFFCCCCCC); note.setTextSize(13); note.setPadding(0,18,0,0); root.addView(note);
        setContentView(root);
        start.setOnClickListener(v -> {
            MediaProjectionManager mgr = (MediaProjectionManager)getSystemService(Context.MEDIA_PROJECTION_SERVICE);
            status.setText("Menunggu persetujuan berbagi layar...");
            startActivityForResult(mgr.createScreenCaptureIntent(), REQUEST_CAPTURE);
        });
        stop.setOnClickListener(v -> { stopService(new Intent(this, CaptureService.class)); status.setText("Akses layar dihentikan."); preview.setImageDrawable(null); });
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CAPTURE) {
            if (resultCode == RESULT_OK && data != null) {
                Intent service = new Intent(this, CaptureService.class);
                service.putExtra("resultCode", resultCode); service.putExtra("data", data);
                startForegroundService(service);
                status.setText("Izin diberikan. Mengambil pratinjau layar...");
                handler.post(refresh);
            } else status.setText("Izin tidak diberikan. Tekan MULAI AKSES LAYAR untuk mencoba lagi.");
        }
    }
    @Override protected void onDestroy() { handler.removeCallbacks(refresh); super.onDestroy(); }
}
