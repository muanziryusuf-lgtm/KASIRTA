# KASIRTA

Aplikasi Biling, Kasir, Top Up, Dll — aplikasi kasir (POS) untuk UMKM Indonesia. Platform pertama: **Android**.

## Unduh APK

Cara termudah dari HP: buka halaman **Releases** repo ini dan unduh `kasirta.apk` dari rilis terbaru. Selain itu, setiap push membangun APK lewat GitHub Actions: buka tab **Actions** → run terbaru **Build APK** → bagian *Artifacts* → unduh `kasirta-apk` (zip berisi `kasirta.apk`). Pasang di HP Android 8.0 ke atas (izinkan "pasang dari sumber tidak dikenal").

## Yang sudah ada (MVP)

- **Laci** (beranda): kas laci seharusnya, modal, tunai masuk, kas keluar, omzet hari ini, porsi metode bayar, QRIS yang perlu dicek, struk terakhir.
- **Shift**: buka shift dengan modal awal; kas keluar/masuk wajib keterangan; tutup shift dengan hitung per pecahan (blind count), rekap, selisih wajib alasan, selisih di atas Rp10.000 butuh PIN pemilik.
- **Transaksi**: pilih produk / cari / scan barcode (pemindai USB/Bluetooth), item manual, ubah qty, diskon transaksi.
- **Bayar tunai**: tombol "Uang pas" + nominal cepat, kembalian tampil besar.
- **QRIS statis**: konfirmasi manual "Sudah diterima" atau "Cek nanti" (menunggu verifikasi, dicocokkan kemudian).
- **Struk**: nomor `OUTLET-YYMMDD-NNNN`, cetak ke printer thermal Bluetooth ESC/POS (58/80 mm), kirim lewat WhatsApp, cetak ulang ditandai SALINAN.
- **Void** dengan PIN supervisor/pemilik + alasan, stok kembali, tercatat di log audit.
- **Offline-first**: semua data di HP (Room/SQLite), tanpa server.

Belum: split payment, kasbon, refund, transfer/EDC, QRIS dinamis, sinkronisasi server (lihat urutan di [konsep pembayaran](docs/konsep-pembayaran.md)).

## Build sendiri

Butuh JDK 17 dan Android SDK (API 35).

```bash
./gradlew testDebugUnitTest assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Stack: Kotlin, Jetpack Compose (Material 3), Room. Desain mengikuti mockup "Laci & Struk".
