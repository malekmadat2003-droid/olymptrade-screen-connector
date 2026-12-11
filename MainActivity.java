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
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import java.io.File;

public class MainActivity extends Activity {
    private static final int REQUEST_CAPTURE = 7001;
    private TextView status, analysis;
    private ImageView preview;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable refresh = new Runnable() {
        @Override public void run() {
            File f = new File(getCacheDir(), "latest_screen.jpg");
            if (f.exists() && f.length() > 0) {
                Bitmap bmp = BitmapFactory.decodeFile(f.getAbsolutePath());
                if (bmp != null) {
                    preview.setImageBitmap(bmp);
                    status.setText("Akses layar aktif. Gambar diperbarui otomatis.");
                }
            }
            handler.postDelayed(this, 1500);
        }
    };

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28, 36, 28, 20);
        root.setBackgroundColor(0xFF101820);

        TextView title = new TextView(this);
        title.setText("OLYMPTRADE AI CONNECTOR V2");
        title.setTextSize(21); title.setTextColor(Color.WHITE);
        root.addView(title);

        status = new TextView(this);
        status.setText("Siap meminta izin berbagi layar Android.");
        status.setTextSize(15); status.setTextColor(0xFFFFD166);
        status.setPadding(0, 18, 0, 12); root.addView(status);

        Button start = new Button(this); start.setText("MULAI AKSES LAYAR"); root.addView(start);
        Button analyze = new Button(this); analyze.setText("ANALISIS CHART SEKARANG"); root.addView(analyze);
        Button stop = new Button(this); stop.setText("HENTIKAN AKSES"); root.addView(stop);

        analysis = new TextView(this);
        analysis.setText("HASIL ANALISIS: WAIT\nBelum ada analisis. Aktifkan akses layar dan tunggu chart terlihat.");
        analysis.setTextSize(16); analysis.setTextColor(0xFFFFFFFF);
        analysis.setPadding(0, 16, 0, 16); root.addView(analysis);

        preview = new ImageView(this);
        preview.setAdjustViewBounds(true);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setBackgroundColor(0xFF202020);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, 0, 1);
        lp.topMargin = 12; root.addView(preview, lp);

        TextView note = new TextView(this);
        note.setText("V2 memakai heuristik warna/pola gambar, bukan AI terlatih. Hasil CALL/PUT/WAIT hanya eksperimen, bukan rekomendasi transaksi. Gunakan akun demo. Jangan tampilkan password, OTP, atau data pribadi.");
        note.setTextColor(0xFFCCCCCC); note.setTextSize(12);
        note.setPadding(0, 12, 0, 0); root.addView(note);
        setContentView(root);

        start.setOnClickListener(v -> {
            MediaProjectionManager mgr = (MediaProjectionManager)getSystemService(Context.MEDIA_PROJECTION_SERVICE);
            status.setText("Menunggu persetujuan berbagi layar...");
            startActivityForResult(mgr.createScreenCaptureIntent(), REQUEST_CAPTURE);
        });
        analyze.setOnClickListener(v -> analyzeLatest());
        stop.setOnClickListener(v -> {
            stopService(new Intent(this, CaptureService.class));
            handler.removeCallbacks(refresh);
            status.setText("Akses layar dihentikan.");
            preview.setImageDrawable(null);
        });
    }

    private void analyzeLatest() {
        File f = new File(getCacheDir(), "latest_screen.jpg");
        if (!f.exists() || f.length() == 0) {
            analysis.setText("HASIL ANALISIS: WAIT\nBelum ada gambar. Mulai akses layar terlebih dahulu.");
            return;
        }
        Bitmap bmp = BitmapFactory.decodeFile(f.getAbsolutePath());
        if (bmp == null) {
            analysis.setText("HASIL ANALISIS: WAIT\nGambar belum dapat dibaca.");
            return;
        }
        int w = bmp.getWidth(), h = bmp.getHeight();
        // Ignore outer edges and split the central chart-like area into horizontal time bins.
        int left = (int)(w * 0.12), right = (int)(w * 0.88);
        int top = (int)(h * 0.18), bottom = (int)(h * 0.86);
        int bins = 8;
        double[] centers = new double[bins];
        int[] counts = new int[bins];
        int green = 0, red = 0;
        int stepX = Math.max(1, (right-left)/240);
        int stepY = Math.max(1, (bottom-top)/180);
        for (int y=top; y<bottom; y+=stepY) {
            for (int x=left; x<right; x+=stepX) {
                int c = bmp.getPixel(x,y);
                int r=Color.red(c), g=Color.green(c), b=Color.blue(c);
                boolean isGreen = g > 105 && g > r*1.28 && g > b*1.12;
                boolean isRed = r > 125 && r > g*1.30 && r > b*1.18;
                if (isGreen || isRed) {
                    int bin = Math.min(bins-1, (x-left)*bins/Math.max(1,right-left));
                    centers[bin] += y;
                    counts[bin]++;
                    if (isGreen) green++; else red++;
                }
            }
        }
        bmp.recycle();
        int valid=0;
        double meanX=0, meanY=0;
        for (int i=0;i<bins;i++) if(counts[i]>=2) {
            centers[i] /= counts[i];
            valid++; meanX += i; meanY += centers[i];
        }
        if (valid < 4 || green+red < 35) {
            analysis.setText("HASIL ANALISIS: WAIT\nPola candle belum cukup jelas terdeteksi. Pastikan chart terlihat besar dan tidak tertutup menu.");
            return;
        }
        meanX/=valid; meanY/=valid;
        double numerator=0, denominator=0;
        for(int i=0;i<bins;i++) if(counts[i]>=2) {
            numerator += (i-meanX)*(centers[i]-meanY);
            denominator += (i-meanX)*(i-meanX);
        }
        double slope = denominator==0 ? 0 : numerator/denominator;
        double greenRatio = (double)green/Math.max(1,red);
        String signal="WAIT";
        String reason="Arah visual belum cukup konsisten.";
        int confidence= Math.min(69, (int)(35 + Math.abs(slope)/Math.max(1,h)*500 + Math.abs(greenRatio-1)*10));
        if (slope < -h*0.012 && greenRatio > 1.12) {
            signal="CALL"; reason="Titik warna candle cenderung bergerak naik dan warna hijau lebih dominan.";
        } else if (slope > h*0.012 && greenRatio < 0.89) {
            signal="PUT"; reason="Titik warna candle cenderung bergerak turun dan warna merah lebih dominan.";
        } else {
            confidence=Math.min(confidence,49);
        }
        analysis.setText("HASIL ANALISIS: "+signal+
            "\nKeyakinan visual (perkiraan): "+confidence+"%"+
            "\nAlasan: "+reason+
            "\nDeteksi warna hijau: "+green+" | merah: "+red+
            "\nCatatan: pembacaan screenshot eksperimental; WAIT lebih aman saat pola tidak jelas.");
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CAPTURE) {
            if (resultCode == RESULT_OK && data != null) {
                Intent service = new Intent(this, CaptureService.class);
                service.putExtra("resultCode", resultCode); service.putExtra("data", data);
                startForegroundService(service);
                status.setText("Izin diberikan. Mengambil pratinjau layar...");
                handler.removeCallbacks(refresh); handler.post(refresh);
            } else status.setText("Izin tidak diberikan. Tekan MULAI AKSES LAYAR untuk mencoba lagi.");
        }
    }
    @Override protected void onDestroy() {
        handler.removeCallbacks(refresh);
        super.onDestroy();
    }
}
