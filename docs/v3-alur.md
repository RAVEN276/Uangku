# Uangku 3.0: alur pemakaian

Dibaca bersama `DESIGN.md`. Ini rancangan alur dan susunan layar. Pola deteksi notifikasi belum ada di sini karena datanya belum dikumpulkan; yang dirancang adalah apa yang terjadi di layar setelah mesin memutuskan.

## Prinsip

1. **Catat dengan sesedikit mungkin ketukan.** Pencatatan manual maksimal 3 langkah. Notifikasi yang yakin tercatat sendiri.
2. **Mesin boleh ragu, tapi tidak boleh diam-diam.** Yang tidak pasti masuk antrean "Perlu dicek", bukan ke laporan dan bukan ke tempat sampah.
3. **Uang punya tempat.** Setiap catatan menempel ke satu rekening. Transfer memindahkan, tidak menambah atau mengurangi pemasukan dan pengeluaran.
4. **Semua tindakan bisa dibatalkan.** Hapus dan konfirmasi memakai "Batalkan" selama beberapa detik, bukan dialog "Yakin?" yang diklik tanpa dibaca.
5. **Jujur soal keterbatasan.** Tidak semua aplikasi bank mengirim notifikasi lengkap. Aplikasi bilang begitu dan tetap berguna secara manual.

## Navigasi

Empat tab, label selalu terlihat (bukan hanya pada tab terpilih). Pengaturan dibuka dari ikon di kepala Beranda, bukan tab.

| Tab | Isi | Alasan ada |
|---|---|---|
| Beranda | Saldo total, antrean Perlu dicek, ringkasan hari ini, catat cepat | Layar yang dibuka tiap hari |
| Buku | Semua catatan dan transfer per hari, saring dan cari | Tempat mengecek dan mengoreksi |
| Rencana | Anggaran, target menabung, tagihan rutin | Hal yang terjadi ke depan |
| Dompet | Daftar rekening, saldo per rekening, riwayat per rekening | Inti v3: uang ada di banyak tempat |

Layar sempit (di bawah 600dp): bilah bawah dengan ruang cadangan agar isi tidak tertutup. Layar lebar: rel navigasi di kiri, dan di Buku daftar di kiri dengan rincian di kanan.

## Alur 1: pertama kali

Tiga langkah, bisa dilewati kecuali nama.

1. **Kenalan.** Nama panggilan. PIN dan sidik jari ditawarkan sebagai pilihan, dengan satu kalimat jujur: PIN mengunci layar aplikasi, tidak mengenkripsi data.
2. **Pilih rekening.** Daftar chip: Tunai, BCA, Mandiri, BNI, BRI, ShopeePay, GoPay, OVO, DANA, dan lainnya. Yang dipilih membuat rekening dengan saldo awal opsional ("Isi nanti" tersedia). Tidak ada saldo contoh.
3. **Notifikasi (opsional).** Jelaskan yang dibaca (hanya aplikasi bank dan dompet digital di daftar resmi) dan yang tidak (OTP, promo, aplikasi lain). Tombol "Buka pengaturan akses notifikasi" dan "Catat manual saja". Memilih manual tetap masuk aplikasi penuh.

Keadaan: izin ditolak, izin dicabut kemudian (Beranda menampilkan satu baris ajakan, bukan spanduk besar).

## Alur 2: hari-hari biasa

**Beranda**, dari atas ke bawah:
1. Satu angka besar: total saldo. Fokus tunggal layar ini. Di bawahnya jalur tipis per rekening yang bisa digeser.
2. **Perlu dicek (n)** hanya bila n lebih dari nol. Satu baris yang membuka antrean.
3. Hari ini: pemasukan, pengeluaran, dan tiga catatan terakhir dengan titik pemisah.
4. Tombol utama "Catat" (di dalam alur halaman, bukan melayang menutupi nominal).

**Catat (tangan).** Berurutan dan bisa kembali:
1. Ketik nominal di keypad (angka tabular, titik ribuan otomatis).
2. Pilih jenis: Keluar, Masuk, Pindah (kontrol tersegmentasi).
3. Pilih rekening (dan rekening tujuan bila Pindah), kategori (chip, terakhir dipakai di depan), judul opsional.
4. "Catat". Sheet menutup, baris muncul dengan animasi singkat.

Prediksi kategori dari judul (`predictCategory`, sudah ada) menyarankan, tidak memutuskan.

**Keadaan kosong:** Beranda tanpa catatan menulis "Belum ada catatan. Catat pengeluaran pertama Anda, atau aktifkan pembacaan notifikasi di Pengaturan." dengan dua tombol, bukan ilustrasi.

## Alur 3: notifikasi masuk

Hasil keputusan mesin, tiga jalur:

| Hasil | Yang terjadi | Yang dilihat pengguna |
|---|---|---|
| Yakin transaksi | Tercatat otomatis ke rekening yang cocok | Baris di Buku bertanda "Otomatis, dari BCA". Dapat diubah atau dihapus dengan Batalkan |
| Ragu | Masuk `pending_events` | Muncul di Perlu dicek |
| Bukan transaksi (promo, OTP, info saldo) | Diabaikan | Tidak muncul di laporan. Tersimpan 7 hari di Pengaturan, Notifikasi, Diabaikan, supaya salah buang bisa dipulihkan |

**Kartu Perlu dicek** (satu per notifikasi, tombol minimal 48dp, tanpa gestur geser sebagai satu-satunya cara):
- Teks asli notifikasi (dipotong), waktu, dan saran mesin: "Uang keluar Rp25.000 dari GoPay".
- Tombol: **Benar** (catat sesuai saran), **Ubah** (buka Catat terisi), **Bukan transaksi** (pindah ke Diabaikan).
- Setelah "Benar": kartu menutup, baris muncul, saldo menggulung sekali.

**Pemindahan dana.** Notifikasi uang keluar yang berbau transfer ke rekening sendiri menunggu pasangannya (jendela waktu pendek, dikalibrasi nanti dari data):
- Pasangan datang (ShopeePay keluar Rp500.000, BCA masuk Rp500.000): satu baris Transfer, bukan pengeluaran ditambah pemasukan. Selisih kecil dicatat sebagai biaya. Animasi "terpasang".
- Pasangan tidak datang: kartu Perlu dicek bertanya "Uang keluar Rp500.000 dari ShopeePay. Apakah ini belanja, atau dipindahkan ke rekening lain?" dengan tombol **Belanja**, **Pindah ke rekening lain** (pilih tujuan), **Bukan transaksi**.
- **Rekening dari notifikasi:** bila notifikasi datang dari aplikasi yang belum punya rekening (misalnya BCA), aplikasi membuat rekening itu otomatis lalu meminta konfirmasi lewat kartu Perlu dicek: "Notifikasi dari BCA terbaca. Buat rekening BCA dengan saldo awal Rp0?" dengan tombol **Buat rekening**, **Ubah saldo awal**, **Abaikan aplikasi ini**. Rekening yang belum dikonfirmasi tampil bertanda "Belum dikonfirmasi" di Dompet, dan catatannya tetap tersimpan. Sebelum dikonfirmasi, saldonya belum dihitung ke total.
- **Saldo negatif:** transfer atau pengeluaran yang melebihi saldo tidak ditolak, karena saldo di aplikasi bisa tertinggal dari saldo sebenarnya. Aplikasi memperingatkan di baris transaksi dan di kartu rekening: "Saldo rekening ini minus Rp50.000. Periksa saldo awal atau catatan yang belum masuk." Peringatan memakai teks dan merah cap, tidak hanya warna.

## Alur 4: Buku

- Dikelompokkan per hari, dengan total hari itu di kepala grup.
- Baris: uraian, deret titik, nominal rata kanan. Baris kedua redup: rekening, jam, sumber (Manual atau Otomatis). Transfer: `ShopeePay ····› BCA`, biaya di baris kedua.
- Saring: rekening, jenis, kategori. Cari: judul. Saringan aktif tampil sebagai chip yang bisa dilepas.
- Ketuk baris untuk mengubah. Hapus lewat tombol di rincian dengan Batalkan; geser-untuk-hapus boleh ada sebagai jalan pintas tambahan, bukan satu-satunya.
- Kosong: "Belum ada catatan di bulan ini" bila bulan berjalan kosong; "Tidak ada yang cocok dengan saringan" dengan tombol "Hapus saringan" bila hasil saringan kosong. Dua keadaan berbeda, dua teks berbeda.
- Memuat dan gagal: kerangka baris dengan teks "Memuat catatan"; kegagalan menyebut sebab dan memberi "Coba lagi".

## Alur 5: Rencana

- **Anggaran:** per kategori dan "Semua". Bilah kemajuan data (tanpa memantul). Merah cap muncul hanya saat lewat batas. Teks menyebut angka, bukan hanya warna: "Sisa Rp120.000 dari Rp500.000".
- **Target menabung:** setoran dan penarikan dicatat sebagai **transfer** ke rekening target, bukan pemasukan. (Memperbaiki masalah v2: check-in tantangan menambah pemasukan palsu.)
- **Tagihan rutin:** pengingat lokal, tombol "Sudah bayar" membuat pengeluaran ke rekening yang dipilih.
- Tantangan dan lencana v2 tidak dibawa ke 3.0 (keputusan pemilik). Data lama tetap aman: check-in tantangan yang pernah tercatat sebagai pemasukan di v2 dibiarkan, dan tidak ada migrasi yang mengubahnya.

## Alur 6: Dompet

- Daftar rekening dengan saldo (rata kanan, tabular). Total di atas.
- Rekening: tambah, ganti nama, ubah saldo awal, arsipkan (Dompet bawaan tidak bisa diarsipkan).
- Rincian rekening: riwayat catatan dan transfer rekening itu saja.
- **Cocokkan saldo** (opsional): pengguna memasukkan saldo sebenarnya dari aplikasi bank, aplikasi menawarkan satu catatan penyesuaian bila selisih. Cara jujur menjaga saldo tetap benar tanpa membaca saldo dari notifikasi yang tidak selalu ada.

## Alur 7: laporan dan pengaturan

- **Laporan** dibuka dari Beranda dan Buku: bulan ini, perbandingan 4 bulan, kategori terbesar, perkiraan 7 hari (Holt) dengan keterangan bahwa itu perkiraan dari catatan Anda sendiri. Tiap grafik ditulis pertanyaan yang dijawabnya ("Pengeluaran per kategori, bulan ini"). Transfer tidak ikut dihitung.
- **Pengaturan:** Keamanan (PIN, sidik jari), Notifikasi (status akses, aplikasi yang dibaca, Diabaikan), Rekening, Bahasa dan mata uang, Cadangan (JSON, CSV, PDF, pulihkan), Tampilan (tema, warna dinamis), Tentang. Tanpa baris yang tidak berfungsi.

## Keadaan wajib di semua layar data (R-27)

| Layar | Kosong | Memuat | Gagal |
|---|---|---|---|
| Beranda | Ajakan catat atau aktifkan notifikasi | Angka kerangka | Pesan sebab dan Coba lagi |
| Buku | Dua versi (bulan kosong, saringan kosong) | Kerangka baris | Idem |
| Perlu dicek | "Semuanya sudah dicek." | Kerangka kartu | Idem |
| Rencana | Satu ajakan per bagian | Kerangka | Idem |
| Dompet | Hanya Dompet bawaan: ajakan menambah rekening | Kerangka | Idem |

## Urutan membangun (antislop selama proyek)

1. Sistem desain di Compose: token warna terang dan gelap, huruf, bentuk, pegas (`ui/theme`), komponen `LedgerRow` dengan titik pemisah, `AmountText` tabular, `AccountChip`.
2. Kerangka navigasi dan Beranda.
3. Catat dan Buku.
4. Dompet dan transfer manual.
5. Perlu dicek dan mesin deteksi (menunggu data notifikasi).
6. Rencana, laporan, pengaturan.
7. Pemeriksaan akhir: Delivery Gate antislop, uji klik tiap kontrol, kedua tema, lebar 360dp dan 600dp, TalkBack, Remove Animations.

## Keputusan pemilik

1. Aturan proyek ditulis ulang: `AGENTS.md`, `DESIGN.md`, `README.md`. Bento, kaca, dan sudut 32dp dari v2 tidak berlaku.
2. Ragam bahasa formal, sapaan "Anda".
3. Tantangan dan lencana dicoret dari 3.0.
4. Rekening dari notifikasi dibuat otomatis, lalu pengguna mengonfirmasi.
5. Saldo boleh negatif, dengan peringatan.

## Dampak ke model data

Keputusan 4 dan 3 menyentuh data yang sudah ada di cabang `v3` (versi 3 belum dirilis, jadi skema 3 masih boleh diubah tanpa migrasi tambahan):

- `Account` perlu kolom `isConfirmed` (default benar untuk rekening buatan pengguna, salah untuk rekening buatan notifikasi). `AccountBalances.total` hanya menjumlahkan rekening yang sudah dikonfirmasi dan tidak diarsipkan.
- Peringatan saldo minus dihitung dari `AccountBalances.compute`, tidak disimpan.
- Tabel dan kode tantangan menabung (`checkInChallenge`, lencana) dihapus dari 3.0. Baris `INCOME` lama dari check-in v2 tetap ada di data pengguna; aplikasi tidak mengubahnya diam-diam.
