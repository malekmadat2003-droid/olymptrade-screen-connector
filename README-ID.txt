OLYMPTRADE AI CONNECTOR - ANDROID (TAHAP 1)

Tujuan:
- Meminta izin Screen Capture resmi Android.
- Menampilkan pratinjau layar di aplikasi.
- Belum ada analisis AI, koneksi server, login broker, atau transaksi otomatis.

MEMBANGUN APK GRATIS DENGAN GITHUB
1. Ekstrak ZIP ini di HP.
2. Buka repository GitHub kamu: olymptrade-screen-connector.
3. Upload seluruh ISI folder proyek ini ke root repository (jangan upload folder pembungkusnya).
4. Pastikan file .github/workflows/build-apk.yml ikut ter-upload. Jika folder .github tidak terlihat, aktifkan tampilan file tersembunyi atau upload lewat browser desktop mode.
5. Buka tab Actions di repository.
6. Pilih workflow "Build Android APK" lalu tekan Run workflow. Jika upload file memicu workflow otomatis, buka hasil run terbaru.
7. Tunggu sampai tanda hijau/Success.
8. Buka hasil run, cari bagian Artifacts, unduh olymptrade-connector-debug-apk, lalu ekstrak ZIP artifact.
9. Pasang app-debug.apk. Android mungkin meminta izin instalasi dari sumber ini.

PENGUJIAN
1. Buka Olymptrade di aplikasi/browser seperti biasa.
2. Buka aplikasi Olymptrade AI Connector.
3. Tekan MULAI AKSES LAYAR.
4. Android menampilkan dialog berbagi layar. Pilih seluruh layar jika tersedia, lalu mulai sekarang.
5. Kembali ke aplikasi connector. Pratinjau akan muncul.
6. Tekan HENTIKAN AKSES untuk berhenti.

CATATAN KEAMANAN
- Berbagi layar dapat menangkap informasi yang tampil di layar, jadi tutup halaman sensitif sebelum memberi izin.
- Jangan bagikan password, OTP, cookie, token, atau data akun.
- Gunakan akun demo untuk pengujian.
- APK debug ini untuk uji coba, bukan aplikasi produksi.
