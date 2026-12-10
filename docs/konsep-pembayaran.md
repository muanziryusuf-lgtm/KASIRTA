# Konsep Pembayaran Kasir UMKM — KASIRTA

Versi 10 Desember 2026 · Konsep, belum ada kode.

## Ringkasan dan prinsip desain

KASIRTA menerima semua cara bayar yang lazim di UMKM Indonesia dalam satu layar bayar, dengan tunai dan QRIS sebagai jalur utama, dan setiap rupiah tercatat sampai tutup kasir. Prinsip yang dipegang:

- **Cepat:** transaksi tunai selesai dalam 3 ketukan (Bayar, pilih nominal, Selesai).
- **Jalan tanpa internet:** tunai, transfer manual, dan kasbon tetap bisa dicatat saat offline.
- **Uang bisa dicocokkan:** setiap metode punya status (menunggu, lunas, gagal, dibatalkan) dan masuk ke rekap shift.
- **Kontrol tanpa ribet:** void dan refund butuh PIN pemilik atau supervisor, dan semua tercatat di log.
- **Biaya terlihat:** biaya MDR per metode dicatat supaya pemilik tahu laba bersih, bukan hanya omzet.

## Metode pembayaran

Semua metode di bawah disiapkan, tetapi pemilik toko bisa menyalakan atau mematikan masing-masing di Pengaturan. Konfirmasi otomatis hanya mungkin bila KASIRTA terhubung ke payment gateway; tanpa itu, kasir menekan tombol konfirmasi manual.

| Metode | Cara konfirmasi | Bisa offline | Biaya ke toko | Catatan |
| --- | --- | --- | --- | --- |
| Tunai | Kasir input uang diterima | Ya | 0 | Hitung kembalian otomatis, tombol nominal cepat |
| QRIS dinamis | Otomatis via gateway (webhook/polling) | Tidak | MDR, lihat bagian biaya | QR berisi nominal pas, cocok untuk toko ramai |
| QRIS statis | Manual: kasir cek notifikasi masuk | Dicatat ya, verifikasi nanti | MDR | Stiker QR di meja, tanpa integrasi |
| Transfer bank / VA | Manual (cek mutasi) atau otomatis via VA | Dicatat ya | 0 untuk transfer manual, biaya VA bila pakai gateway | Simpan nama pengirim dan foto bukti |
| E-wallet (GoPay, OVO, DANA, ShopeePay) | Umumnya lewat QRIS; deeplink hanya bila gateway mendukung | Tidak | MDR | Sebaiknya digabung ke QRIS agar satu alur |
| Kartu debit/kredit (EDC) | Manual: kasir input nomor approval dari mesin EDC | Dicatat ya | MDR kartu | EDC milik bank berdiri sendiri, KASIRTA hanya mencatat |
| Kasbon / utang | Pilih pelanggan terdaftar + jatuh tempo | Ya | 0 | Bukan uang masuk; jadi piutang |

Status pembayaran yang dipakai semua metode: `menunggu` → `lunas` / `gagal` / `kedaluwarsa` / `dibatalkan`. Hanya pembayaran `lunas` yang menutup transaksi.

## Alur transaksi kasir

```mermaid
flowchart LR
    A[1. Pilih produk] --> B[2. Keranjang, diskon]
    B --> C[3. Layar bayar<br/>total, dibayar, sisa]
    C --> T[Tunai<br/>input uang, hitung kembalian]
    C --> Q[QRIS<br/>tampilkan QR; gagal: ganti metode]
    C --> L[Lainnya<br/>transfer/EDC: no. ref<br/>kasbon: pilih pelanggan]
    T --> S{Sisa = Rp0?}
    Q --> S
    L --> S
    S -- ya --> D[4. Simpan, struk<br/>masuk rekap shift]
    S -- belum: tambah pembayaran (split) --> C
```

Kasir mengulang langkah bayar sampai sisa tagihan Rp0; baru setelah itu transaksi tersimpan, stok berkurang, dan struk keluar.

Rincian per langkah:

1. **Pilih produk:** scan barcode, cari nama, atau ketuk tombol favorit. Bisa simpan sebagai "pesanan tertunda" (open bill) untuk warung makan.
2. **Keranjang:** ubah qty, diskon per item atau per transaksi, pilih pelanggan (wajib untuk kasbon), catatan.
3. **Layar bayar:** tampilkan total, sudah dibayar, dan sisa. Kasir memilih metode:
   - Tunai: tombol nominal cepat, kembalian langsung tampil besar.
   - QRIS dinamis: QR dengan nominal pas, hitung mundur (misalnya 5 menit), status berubah otomatis; bila kedaluwarsa, kasir bisa buat QR baru atau ganti metode.
   - QRIS statis, transfer, EDC: kasir menekan "Sudah diterima" setelah melihat notifikasi atau mesin EDC, lalu mengisi nomor referensi.
   - Kasbon: pilih pelanggan dan jatuh tempo.
4. **Simpan:** transaksi `lunas`, stok berkurang, struk dicetak atau dikirim, laci uang terbuka bila ada tunai.

Transaksi yang belum selesai tidak mengurangi stok dan tidak masuk omzet.

## Split payment dan kembalian

Satu transaksi boleh dibayar dengan beberapa metode, dan transaksi baru tertutup saat sisa tagihan = Rp0.

Aturan split payment:

1. Layar bayar menampilkan **Total**, **Sudah dibayar**, dan **Sisa**.
2. Kasir menambah pembayaran satu per satu, misalnya QRIS Rp50.000 lalu tunai untuk sisanya.
3. Pembayaran non-tunai tidak boleh melebihi sisa tagihan, karena kelebihan QRIS atau kartu tidak bisa dikembalikan sebagai kembalian.
4. Tunai dicatat paling akhir dan hanya tunai yang boleh lebih dari sisa; selisihnya menjadi kembalian.
5. Bila satu pembayaran gagal (QRIS kedaluwarsa), pembayaran yang sudah lunas tetap tersimpan dan kasir cukup mengganti bagian yang gagal.
6. Kasbon bisa jadi bagian split, misalnya bayar tunai Rp30.000 dan sisanya dicatat utang.
7. Membatalkan transaksi yang sudah punya pembayaran non-tunai lunas = refund, bukan sekadar hapus (lihat bagian void dan refund).

Perhitungan kembalian:

```latex
\text{Kembalian} = \text{Tunai diterima} - (\text{Total} - \text{Non-tunai lunas})
```

- Tombol nominal cepat: **Uang pas**, lalu pecahan terdekat di atas sisa (misalnya sisa Rp37.500 → Rp40.000, Rp50.000, Rp100.000).
- Pembulatan: opsi bulatkan ke Rp100 atau Rp500 terdekat. Selisih pembulatan dicatat terpisah, bukan disembunyikan di harga.
- Opsi "kembalian jadi donasi" atau "simpan sebagai saldo/deposit pelanggan" bisa ditambah di fase berikutnya.

## Struk

Setiap transaksi lunas menghasilkan satu struk dengan nomor unik, yang bisa dicetak atau dikirim digital.

Isi struk:

- Nama toko, alamat, nomor WA, logo (opsional)
- Nomor struk berformat `OUTLET-YYMMDD-NNNN`, tanggal dan jam, nama kasir
- Daftar item: nama, qty, harga satuan, diskon per item, subtotal
- Diskon transaksi, pajak/PB1 atau PPN (bila toko memungut), biaya layanan
- Total, rincian tiap pembayaran (metode + nominal + nomor referensi QRIS/EDC), tunai diterima, kembalian
- Untuk kasbon: sisa utang pelanggan dan jatuh tempo
- Catatan kaki: kebijakan retur, ucapan terima kasih, QR untuk struk digital

Kanal struk:

| Kanal | Kebutuhan | Kapan dipakai |
| --- | --- | --- |
| Printer thermal 58 mm / 80 mm | Bluetooth atau USB, perintah ESC/POS | Default di toko fisik |
| WhatsApp | Link struk digital lewat `wa.me` (tanpa API berbayar) | Pelanggan yang tidak mau kertas |
| Link / PDF | Halaman struk publik dengan token acak | Bisa dibagikan ke mana saja |
| Cetak ulang | Dari riwayat transaksi, ditandai "SALINAN" | Pelanggan minta ulang |

Struk refund dan void punya penanda jelas ("REFUND" / "DIBATALKAN") dan merujuk nomor struk asal.

## Void, refund, dan otorisasi

Void membatalkan transaksi di shift yang sama sebelum uang berpindah tangan secara final; refund mengembalikan uang atas transaksi yang sudah lunas. Keduanya tidak pernah menghapus data: transaksi asal tetap ada dan diberi status baru.

| Aksi | Kapan | Efek ke stok | Efek ke uang | Otorisasi |
| --- | --- | --- | --- | --- |
| Hapus item di keranjang | Belum dibayar | Tidak ada | Tidak ada | Kasir |
| Void transaksi | Sudah lunas, shift masih buka | Stok kembali | Tunai keluar dari laci; non-tunai harus direfund lewat kanalnya | PIN supervisor + alasan |
| Refund penuh | Setelah shift ditutup / hari lain | Stok kembali (atau tandai rusak) | Uang keluar, tercatat di shift saat refund | PIN pemilik + alasan |
| Refund sebagian / retur item | Sebagian item dikembalikan | Item terpilih kembali | Proporsional, termasuk diskon yang dibagi rata | PIN pemilik + alasan |

Aturan pengembalian uang:

- Default: uang dikembalikan lewat metode asal. Tunai kembali tunai.
- QRIS tidak punya refund otomatis yang seragam di semua gateway, jadi refund QRIS umumnya dibayar tunai atau transfer manual, dan dicatat sebagai "refund via tunai" agar rekap shift tetap cocok.
- Refund kasbon cukup mengurangi saldo utang pelanggan.
- Batas waktu refund diatur pemilik (misalnya 7 hari).

Kontrol:

- Setiap void/refund wajib memilih alasan (salah input, barang rusak, pelanggan batal, lainnya + catatan).
- Log audit mencatat siapa, kapan, transaksi asal, nominal, dan siapa yang menyetujui.
- Laporan harian menampilkan jumlah void/refund per kasir, sebagai sinyal kecurangan.

## Kasbon / utang pelanggan

Kasbon dicatat sebagai piutang per pelanggan, bukan sebagai uang masuk, sehingga omzet dan kas di laci tidak tercampur.

- **Pelanggan wajib terdaftar:** nama dan nomor WA. Kasbon tanpa nama tidak diizinkan.
- **Batas kasbon per pelanggan** (misalnya Rp500.000) dan opsi blokir bila ada utang lewat jatuh tempo.
- **Jatuh tempo** default 7 atau 30 hari, bisa diubah per transaksi.
- **Pelunasan** bisa sebagian atau penuh, dengan metode apa pun (tunai, QRIS, transfer). Uang pelunasan masuk ke shift saat dibayar, bukan ke shift saat kasbon dibuat.
- **Kartu utang pelanggan:** riwayat kasbon, pembayaran, dan saldo berjalan.
- **Pengingat WhatsApp:** pesan berisi rincian utang dan link pembayaran, dikirim manual oleh pemilik lewat tombol `wa.me`.
- **Laporan umur piutang:** belum jatuh tempo, 1–30 hari, 31–60 hari, lebih dari 60 hari.

## Shift, rekap, dan tutup kasir

Setiap transaksi terikat ke satu shift kasir, dan shift ditutup dengan menghitung uang fisik lalu membandingkannya dengan angka sistem.

1. **Buka shift:** kasir login dengan PIN, memasukkan modal awal (uang receh di laci).
2. **Selama shift:** semua penjualan, pelunasan kasbon, void, refund, serta kas keluar/masuk tercatat. Kas keluar (beli es batu, bayar kurir) dan kas masuk (tambah receh) wajib diberi keterangan.
3. **Tutup shift:** kasir menghitung uang per pecahan (Rp100.000, Rp50.000, … koin). Sistem menyembunyikan angka seharusnya sampai kasir selesai menghitung (blind count) agar hitungan jujur.
4. **Rekap tampil** dan selisih dicatat dengan alasan; selisih di atas ambang (misalnya Rp10.000) butuh persetujuan pemilik.
5. **Setor:** pemilik mencatat uang yang diambil dan modal yang ditinggal untuk shift berikutnya.

Rumus kas tunai seharusnya:

```latex
\text{Kas seharusnya} = \text{Modal awal} + \text{Penjualan tunai} + \text{Pelunasan kasbon tunai} + \text{Kas masuk} - \text{Kembalian refund/void tunai} - \text{Kas keluar}
```

Isi rekap shift:

| Bagian | Isi |
| --- | --- |
| Ringkasan | Jumlah transaksi, omzet kotor, diskon, pajak, omzet bersih |
| Per metode | Tunai, QRIS, transfer, EDC, kasbon: jumlah transaksi dan nominal |
| Kas tunai | Modal, seharusnya, terhitung, selisih |
| Non-tunai | Total QRIS/EDC untuk dicocokkan dengan laporan settlement bank (dana masuk H+1 umumnya) |
| Koreksi | Void, refund, kas keluar/masuk dengan alasan |
| Kasbon | Kasbon baru dan pelunasan di shift ini |

Rekap bisa dicetak di printer thermal dan dibagikan ke WhatsApp pemilik dengan satu tombol.

## Biaya MDR

Sejak 1 Oktober 2026, QRIS gratis (MDR 0%) untuk usaha mikro sampai Rp500.000 per transaksi, dan untuk usaha kecil, menengah, dan besar sampai Rp100.000 per transaksi ([BCA](https://www.bca.co.id/id/informasi/news-and-features/2026/09/01/18/50/informasi-penyesuaian-merchant-discount-rate-mdr-transaksi-qris), [KabarBursa](https://www.kabarbursa.com/makro/mdr-qris-nol-persen-diperluas-hingga-transaksi-rp500-ribu-cek-aturan-baru-bi.md)). Artinya hampir semua transaksi UMKM lewat QRIS tidak kena potongan dari bank.

| Kategori merchant QRIS | Gratis sampai | Di atas batas |
| --- | --- | --- |
| Usaha mikro (UMI) | Rp500.000 | 0,3% |
| Usaha kecil, menengah, besar | Rp100.000 | 0,7% |

Yang perlu diperhatikan di desain:

- **Simpan tarif per metode di Pengaturan** (persen + biaya tetap), karena tarif bisa berubah dan berbeda antar penyedia. KASIRTA menghitung biaya per transaksi dan menampilkan "diterima bersih" di laporan.
- **Biaya gateway terpisah dari MDR.** Payment gateway yang memberi QRIS dinamis dan konfirmasi otomatis bisa memungut biaya layanan sendiri. Bandingkan sebelum memilih; QRIS statis dari bank tidak butuh gateway.
- **Kartu (EDC)** punya MDR sendiri yang umumnya lebih tinggi dari QRIS, dan kartu kredit paling mahal. Angka pastinya tergantung bank penerbit EDC, jadi diisi pemilik.
- **Biaya tidak boleh dibebankan diam-diam ke pembeli.** Aturan QRIS melarang merchant memungut biaya MDR dari pembeli, jadi fitur "surcharge" hanya dinyalakan untuk kartu kredit dan harus tercetak di struk. Ini perlu dicek ulang ke ketentuan bank sebelum dibuat.
- **Kategori usaha toko** (mikro atau bukan) ditentukan saat daftar QRIS ke bank dan menentukan batas gratisnya; simpan di profil toko.

Transfer bank manual dan tunai tidak ada MDR. Virtual account lewat gateway biasanya kena biaya tetap per transaksi.

## Mode offline dan sinkronisasi

KASIRTA dirancang offline-first: semua transaksi disimpan dulu di perangkat, lalu dikirim ke server saat internet ada, sehingga kasir tidak pernah berhenti melayani.

| Metode | Saat offline |
| --- | --- |
| Tunai, kasbon | Normal penuh |
| Transfer manual, EDC | Dicatat dengan nomor referensi, status `lunas (manual)` |
| QRIS statis | Boleh dicatat sebagai `menunggu verifikasi`; pemilik mencocokkan dengan mutasi nanti |
| QRIS dinamis | Tidak tersedia; tombol dinonaktifkan dengan pesan "butuh internet" |

Aturan teknis:

- **Penyimpanan lokal** (SQLite di Android, IndexedDB di web) dengan antrean sinkronisasi.
- **ID dibuat di perangkat** (UUID) dan nomor struk memakai prefiks perangkat, supaya dua kasir offline tidak bentrok nomor.
- **Sinkronisasi idempoten:** server mengabaikan transaksi dengan ID yang sudah ada, jadi kirim ulang aman.
- **Stok:** penjualan offline mengurangi stok lokal; bila stok server ternyata minus setelah sinkron, tampilkan peringatan, bukan menolak transaksi.
- **Indikator status** di layar: online, offline, jumlah transaksi belum terkirim.
- **Tutup shift saat offline** tetap boleh, rekap dikirim begitu online.
- **Pembayaran QRIS dinamis yang terputus:** bila koneksi hilang saat menunggu, transaksi tetap `menunggu`, dan aplikasi mengecek ulang status ke gateway saat online sebelum kasir mengganti metode, untuk mencegah pelanggan bayar dua kali.

## Model data dan prioritas MVP

Repo [KASIRTA](https://github.com/muanziryusuf-lgtm/KASIRTA) saat ini baru berisi README ("Aplikasi Biling, Kasir, Top Up, Dll"), jadi model di bawah adalah titik awal, bukan penyesuaian dari kode yang ada. Penjualan top up atau tagihan nanti cukup menjadi jenis item lain; alur bayarnya sama.

| Tabel | Kolom penting |
| --- | --- |
| `shifts` | id, kasir\_id, perangkat\_id, dibuka\_pada, modal\_awal, ditutup\_pada, kas\_terhitung, selisih, catatan |
| `transactions` | id (UUID), no\_struk, shift\_id, pelanggan\_id, subtotal, diskon, pajak, total, status (draft/lunas/void/refund\_sebagian/refund), dibuat\_pada, tersinkron |
| `transaction_items` | transaction\_id, produk\_id, nama, qty, harga, diskon, jenis (barang/top up/tagihan) |
| `payments` | id, transaction\_id, metode, nominal, diterima (tunai), kembalian, status, ref\_eksternal (QRIS/EDC), biaya\_mdr, dibayar\_pada |
| `refunds` | id, transaction\_id, nominal, metode\_kembali, alasan, disetujui\_oleh, item yang diretur |
| `cash_movements` | shift\_id, jenis (masuk/keluar/setor), nominal, keterangan |
| `customers` + `receivables` | pelanggan, saldo utang, batas kasbon; tiap kasbon dan pelunasan sebagai baris |
| `audit_logs` | siapa, aksi, objek, sebelum/sesudah, waktu |

Platform pertama adalah aplikasi Android (diputuskan 10 Desember 2026): penyimpanan lokal SQLite, printer thermal Bluetooth ESC/POS, dan kamera HP sebagai pemindai barcode. Versi web menyusul setelah MVP. Urutan pengerjaan yang disarankan:

1. **MVP:** tunai dengan kembalian dan nominal cepat, QRIS statis dengan konfirmasi manual, struk thermal + link WhatsApp, buka/tutup shift dengan rekap, void dengan PIN, offline untuk tunai.
2. **Fase 2:** split payment, kasbon dengan kartu utang, refund sebagian, transfer/EDC manual, pencatatan MDR.
3. **Fase 3:** QRIS dinamis lewat payment gateway dengan konfirmasi otomatis, multi-outlet, laporan umur piutang, rekonsiliasi settlement.

Pertanyaan terbuka:

- Model printer thermal Bluetooth mana yang jadi acuan uji?
- Payment gateway mana yang akan dipakai untuk QRIS dinamis (perlu dibandingkan biaya dan syarat daftarnya)?
- Apakah toko pengguna KASIRTA umumnya usaha mikro (batas QRIS gratis Rp500.000)?
