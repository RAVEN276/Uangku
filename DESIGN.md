# Uangku 3.0: arah desain

Berkas ini adalah arah visual dan nada bahasa untuk rombak total v3. Alur pemakaian ada di `docs/v3-alur.md`.

## Design Read

Reading this as: aplikasi keuangan pribadi offline untuk orang Indonesia sehari-hari (mahasiswa, karyawan, pelaku usaha kecil), dengan bahasa visual buku kas cetak, dial **ENERGY 2 / RHYTHM 2 / MOTION 2**.

Alasan dial, satu baris tiap dial:
- ENERGY 2: aplikasi uang harus tenang dan bisa dipercaya, tapi tidak datar. Karakternya muncul dari satu motif dan satu aksen, bukan dari dekorasi.
- RHYTHM 2: daftar transaksi sengaja seragam supaya cepat dipindai. Komposisi antar-layar berbeda (Beranda berfokus ke satu angka, Buku padat, Rencana bervariasi).
- MOTION 2: gerak hanya di momen sebab-akibat (konfirmasi, transfer terpasang, tutup bulan). Tidak ada loop, tidak ada denyut.

## Konsep: buku kas

"Uangku" artinya uang milikku. Orang Indonesia mencatat uang di buku kas, buku tabungan, dan struk dengan titik-titik pemisah antara uraian dan nominal. Aplikasi ini meminjam bahasa itu, bukan tampilan fintech generik.

**Motif identitas: titik pemisah.** Tiap baris catatan menghubungkan uraian ke nominal dengan deret titik tipis, dan nominal rupiah memakai titik ribuan (`25.000`). Titik itu juga jadi bahasa transfer: dua rekening dihubungkan deret titik (`ShopeePay ····› BCA`).

Alasan: titik pemisah fungsional (mata mengikuti baris ke nominalnya), khas buku kas Indonesia, dan tidak bisa dipasang ke produk lain tanpa terasa asing. Tes ganti logo: kalau logo dicopot, deret titik di setiap baris dan transfer tetap membuat layar ini milik Uangku.

## Warna

Dua inti plus satu aksen, ditambah netral. Semua rasio dihitung dengan rumus WCAG 2.x.

| Peran | Terang | Gelap | Alasan satu baris |
|---|---|---|---|
| Kertas (latar) | `#F4F0E6` | `#101613` | Putih kekuningan seperti kertas buku kas; mode gelap hijau-hitam tinta, bukan abu biru generik |
| Kartu | `#FBF8F1` | `#18201C` | Satu tingkat di atas latar tanpa bayangan besar |
| Tinta (teks utama) | `#1B2420` | `#ECE8DC` | Teks dan pengeluaran; pengeluaran adalah hal biasa, bukan alarm |
| Tinta redup | `#505B54` | `#A5AEA7` | Keterangan, jam, akun |
| Hijau rupiah (inti) | `#156A46` | `#56C292` | Dipertahankan dari v2 dan selaras dengan uang kertas Rp20.000; dipakai untuk pemasukan dan tindakan utama |
| Merah cap (aksen) | `#B3392C` | `#F0907E` | Hanya untuk peringatan: lewat anggaran, hapus, gagal. Karena jarang muncul, ia menarik mata |
| Titik pemisah | `#7A857E` | `#6F7A73` | Cukup terlihat sebagai pemandu mata tanpa bersaing dengan nominal |

Kontras terukur (lolos AA):

| Pasangan | Terang | Gelap |
|---|---|---|
| Tinta di atas kertas | 13,98 | 14,96 |
| Tinta redup di atas kertas | 6,22 | 8,04 |
| Hijau di atas kertas | 5,80 | 8,31 |
| Merah di atas kertas | 5,22 | 7,85 |
| Teks di atas tombol hijau | 6,60 (putih) | 7,80 (`#0B1F16`) |
| Teks di atas tombol merah | 5,93 (putih) | 7,36 (`#0B1F16`) |
| Titik pemisah di atas kertas (non-teks, minimum 3) | 3,37 | 4,11 |

Aturan pakai:
- Pemasukan: hijau dengan tanda `+`. Pengeluaran: tinta dengan tanda `−`. Transfer: tinta redup dengan simbol penghubung. Tanda dan posisi kolom membawa arti, bukan warna saja.
- Tanpa gradien, tanpa glow, tanpa blur kaca di navigasi atau kartu. Kaca (blur) hanya boleh untuk satu elemen, yaitu lembar konfirmasi, dan hanya bila dibutuhkan.
- Mode terang dan gelap sama-sama dikirim, keduanya diperiksa. Tema mengikuti sistem, bisa diganti di Pengaturan. Alasan: pemakaian malam hari (catat sebelum tidur) dan siang di luar ruangan sama sering.

## Huruf

- **Plus Jakarta Sans** untuk judul dan label. Alasan: dirancang untuk Jakarta, hangat dan terbaca, sudah ada di `res/font`, tidak menambah ukuran aplikasi.
- **Inter dengan angka tabular** untuk semua nominal. Alasan: nominal harus sejajar rata kanan seperti kolom buku kas, dan angka tabular mencegah lebar baris bergeser saat nilai berubah.
- Tanpa teks kapital berspasi lebar, tanpa huruf monospace sebagai gaya.

## Bentuk dan permukaan

- Baris Buku: tanpa sudut membulat, dipisah garis tipis, supaya terbaca sebagai halaman kas.
- Kartu ringkasan: sudut 16dp. Lembar bawah (bottom sheet): 28dp di atas. Kolom isian: 12dp. Tombol utama: 16dp. Chip: 8dp.
- Alasan variasi: radius adalah alat hierarki (R-11). Yang bisa disentuh dan melayang lebih bulat; yang berupa catatan lebih tegas.
- Bayangan hanya untuk elemen yang memang terangkat (lembar bawah, menu). Selebihnya datar.
- Tanpa strip warna di tepi kiri kartu, tanpa lencana kapsul, tanpa grid latar.

## Gerak

Diterjemahkan dari preset pegas `/d3motion-pro` ke pegas Compose (`spring(dampingRatio, stiffness)`, dengan rasio redaman = c / (2 akar k)):

| Preset | k, c | dampingRatio | Dipakai untuk |
|---|---|---|---|
| follow | 900, 50 | 0,83 | Elemen yang mengikuti jari |
| settle | 280, 22 | 0,66 | Menempel ke posisi akhir (transfer terpasang) |
| soft | 260, 24 | 0,74 | Lembar dan panel besar |
| lead + trail | 620, 36 + 190, 19 | 0,72 + 0,69 | Indikator tab |
| pop | 520, 16 | 0,35 | Hanya penanda selesai yang kecil |
| data | n/a | 1,0 | Semua angka dan grafik: tidak boleh memantul |

Momen bergerak, masing-masing dengan tujuannya:
1. **Konfirmasi catatan.** Kartu "Perlu dicek" menutup (soft), baris muncul di Buku, saldo menggulung sekali (data, tanpa memantul). Tujuan: menunjukkan sebab dan akibat, bahwa satu ketukan mengubah saldo.
2. **Transfer terpasang.** Dua notifikasi yang ternyata satu pemindahan bergeser bertemu, deret titik tergambar dari rekening asal ke tujuan (settle). Tujuan: menjelaskan kenapa dua notifikasi jadi satu baris. Sekali per kejadian.
3. **Tutup bulan.** Satu momen kecil bergembira saat ringkasan bulan terbuka. Satu-satunya tempat pop dipakai.
4. **Tombol ditekan.** Skala 0,97 (follow).
5. Pindah tab: silang pudar, tanpa geser arah (sesuai `MOTION.md`).

Tidak digerakkan: baris Buku, angka saat menggulir, keypad (hanya respons tekan), apa pun yang berputar tanpa henti. Dengan Remove Animations aktif semuanya langsung ke keadaan akhir tanpa kehilangan informasi.

Ekspor `window.d3Motion` (HTML ke MP4) tidak masuk aplikasi. Itu disimpan untuk video promosi Play Store nanti.

## Bahasa

- Ragam formal, sapaan **Anda**. Alasan: aplikasi ini memegang data keuangan, dan nada formal yang sopan lebih meyakinkan daripada akrab. Formal tidak berarti kaku: kalimat tetap pendek dan pelaku tetap disebut. Hindari "kamu", "-mu", "yuk", dan bahasa gaul.
- Tulis "Uang keluar Rp500.000 dari ShopeePay. Apakah ini belanja atau pemindahan ke rekening lain?", bukan "Transaksi terdeteksi".
- Tanpa kosakata kosong ("seamless", "cerdas", "revolusioner"), tanpa tanda seru bertumpuk, tanpa emoji di judul dan tombol, tanpa tanda pisah em.
- Tombol memakai kata kerja spesifik: "Catat", "Benar, ini pengeluaran", "Bukan transaksi", "Pindahkan dana". Bukan "Mulai" atau "Lanjut".
- Klaim hanya yang benar. Jangan tulis "terenkripsi" atau "aman 100%" selama database tidak dienkripsi. Tulis apa yang terjadi: "Aplikasi ini tidak mengirim data Anda ke server."
- Tanpa angka karangan. Layar kosong tidak diisi data contoh. Keadaan kosong menjelaskan sebab dan satu langkah berikutnya.

## Yang sengaja tidak dipakai

- Bento grid, kartu seragam berderet, kaca di mana-mana, dan sudut 32dp di semua elemen. Aturan v2 itu dicabut oleh pemilik pada rombak 3.0; `AGENTS.md` sudah ditulis ulang.
- Tantangan menabung dan lencana v2 (dicoret dari 3.0), serta emoji gamifikasi.
- Ikon "AI", kilau, bintang untuk fitur deteksi. Deteksi notifikasi ditulis apa adanya: "Dari notifikasi BCA".

## Keputusan pemilik (dicatat sesuai R-37)

1. `AGENTS.md`, `DESIGN.md`, dan `README.md` ditulis ulang untuk 3.0. Poin v2 tentang bento, kaca, dan sudut 32dp tidak berlaku lagi.
2. Sapaan formal ("Anda").
3. Tantangan dan lencana dicoret dari 3.0.
4. Rekening yang muncul dari notifikasi dibuat otomatis, lalu pengguna diminta mengonfirmasi.
5. Saldo boleh negatif setelah transfer yang melebihi saldo, dengan peringatan.
