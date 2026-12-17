# UnRepost

Aplikasi Android sederhana untuk membantu menghapus repost dari akun TikTok milik sendiri melalui Accessibility Service. Aplikasi tidak meminta username, password, atau kode login.

## Fitur
- Tombol Mulai dan Berhenti.
- Status layanan dan jumlah tindakan yang berhasil diketuk.
- Membuka pengaturan Accessibility Android.
- Pencocokan label tombol yang spesifik dalam bahasa Indonesia dan Inggris (bukan koordinat layar).
- Jeda acak 2–5 detik.
- Berhenti otomatis setelah 3 kali pemindaian tidak menemukan tombol yang cocok.
- Log aktivitas sederhana.

## Cara mendapatkan APK
1. Buka tab **Actions** di repository GitHub.
2. Pilih workflow **Build UnRepost APK**.
3. Buka run terbaru yang selesai dengan status hijau.
4. Unduh artifact **UnRepost-debug-apk** lalu ekstrak ZIP-nya.

## Instalasi dan penggunaan
1. Instal APK di Android.
2. Buka UnRepost, lalu tekan **Buka Pengaturan Accessibility**.
3. Cari **UnRepost automation**, lalu aktifkan.
4. Kembali ke aplikasi dan tekan **Mulai**.
5. Buka TikTok dan periksa prosesnya. Tekan **Berhenti** kapan saja untuk menghentikan.

## Batasan dan keselamatan
- Gunakan hanya pada akun milik sendiri.
- Aplikasi hanya menekan tombol yang label aksesibilitasnya cocok persis dengan daftar di app/src/main/java/com/example/unrepost/RepostKeywords.java.
- Jika TikTok menampilkan dialog konfirmasi, aplikasi tidak menekan tombol konfirmasi secara otomatis. Selesaikan secara manual.
- Label dan struktur antarmuka TikTok dapat berubah menurut versi/bahasa. Jika tidak menemukan tombol, aplikasi berhenti setelah 3 pemindaian.
- Jumlah pada aplikasi menghitung tindakan klik yang berhasil dikirim, bukan verifikasi dari server bahwa repost sudah terhapus.
- Jeda 2–5 detik bukan jaminan bebas pembatasan platform.
- Accessibility memberi kemampuan membaca elemen layar dan menekan tombol. Aktifkan hanya jika memahami izin ini; matikan layanan setelah selesai.

## Build lokal
Gunakan Android Studio dengan JDK 17 dan Android SDK 35, lalu jalankan task assembleDebug.
