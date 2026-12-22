# Uangku 3.0: arah desain (tema kobalt-kuning-tinta)

Berkas ini adalah arah visual dan nada bahasa untuk tema baru Uangku 3.0 (keputusan pemilik: mengganti tema buku kas hijau-krem). Acuan bahasa visual berasal dari proyek pemilik sendiri (warna, huruf, bentuk, susunan blok), tanpa mengambil isi, logo, ilustrasi tong, teks, sistem poin, atau sapaan "kamu". Alur layar ada di `docs/v3-alur.md`.

## Design Read

Reading this as: aplikasi keuangan pribadi offline untuk orang Indonesia sehari-hari, dengan bahasa visual papan cetak bertepi tinta tegas 2dp, blok pita biru kobalt, sorotan kuning, dan bayangan padat tanpa blur.

- **ENERGY 3**: kontras tinggi dan tegas seperti cetakan poster fungsional, namun tetap tertib karena warna punya arti tetap.
- **RHYTHM 2**: daftar transaksi tetap datar dan seragam agar cepat dipindai; komposisi antarlayar dibedakan oleh pita kepala dan papan kartu menempel.
- **MOTION 2**: gerak hanya untuk sebab-akibat (baris jatuh ke Buku, cap singkat saat konfirmasi, tombol turun 2dp). Tidak ada loop, tidak ada pantulan pada angka atau bilah.

## Motif identitas: titik pemisah

Deret titik tipis antara uraian dan nominal tetap dipertahankan sebagai ciri khas Uangku, beserta tanda `+` dan `−` serta angka tabular agar warna bukan satu-satunya penanda.

## Warna

Semua rasio dihitung dengan rumus WCAG 2.x dan diuji otomatis di `LedgerColorsTest`. Warna dinamis (Material You) mati secara bawaan.

### Terang

| Peran | Hex | Arti tetap / catatan |
|---|---|---|
| Latar (`paper`) | `#F5F4EF` | Kertas terang |
| Permukaan (`card`) | `#FFFFFF` | Badan kartu |
| Tinta (`ink`) | `#12182B` | Teks, garis tepi 2dp, bayangan padat, pita gelap, nominal keluar |
| Redup (`inkMuted`) | `#474E63` | Keterangan, jam, label sekunder |
| Biru kobalt (`cobalt`) | `#2438A6` | Utama: pita kepala, tombol utama, tab aktif (teks `#FFFFFF`) |
| Biru lembut (`cobaltSoft`) | `#E4E8F8` | Blok Pindah, kaki catatan normal |
| Kuning (`yellow`) | `#F4B81E` | Sorotan: "Perlu dicek", hampir lewat anggaran (selalu teks `#12182B`, jangan dipakai sebagai teks di latar terang) |
| Kuning lembut (`yellowSoft`) | `#FCEFC4` | Kaki catatan hampir lewat anggaran |
| Hijau (`green`) | `#166534` | Pemasukan |
| Hijau lembut (`greenSoft`) | `#DDF1E5` | Latar lunak pemasukan |
| Merah (`red`) | `#B42318` | Lewat batas, jatuh tempo, hapus, gagal |
| Merah lembut (`redSoft`) | `#FBDADA` | Kaki catatan lewat batas / peringatan |
| Garis hias tipis (`rule`) | `#D6D4CB` | Hanya dekoratif, bukan batas tombol atau kolom isian |
| Titik pemisah (`leader`) | `#747B8F` | Non-teks (>= 3:1) |

### Gelap (turunan dari palet di atas)

| Peran | Hex | Catatan |
|---|---|---|
| Latar (`paper`) | `#0F1424` | Latar malam |
| Permukaan (`card`) | `#181F33` | Badan kartu |
| Tinta (`ink`) | `#F3F2EC` | Teks dan garis tepi utama |
| Redup (`inkMuted`) | `#B4BACB` | Keterangan sekunder |
| Utama (`cobalt`) | `#9DADF5` | Tombol dan aksen aktif (teks `#0F1424`) |
| Pita kepala (`headerBg`) | `#2438A6` | Tetap biru kobalt (teks `#F3F2EC`) |
| Biru lembut (`cobaltSoft`) | `#1E2952` | Turunan gelap |
| Kuning (`yellow`) | `#F4B81E` | Sorotan (teks `#0F1424`) |
| Kuning lembut (`yellowSoft`) | `#3B2E0D` | Turunan gelap |
| Hijau (`green`) | `#6FD08C` | Pemasukan |
| Hijau lembut (`greenSoft`) | `#153423` | Turunan gelap |
| Merah (`red`) | `#FF9C94` | Lewat batas, jatuh tempo, hapus, gagal |
| Merah lembut (`redSoft`) | `#401C1D` | Turunan gelap |
| Garis hias tipis (`rule`) | `#2B3450` | Turunan dekoratif |
| Titik pemisah (`leader`) | `#767E9C` | Non-teks (>= 3:1) |

### Kontras terukur (WCAG 2.x)

| Pasangan | Terang | Gelap |
|---|---|---|
| Tinta di atas latar | 16,01 | 16,34 |
| Tinta di atas permukaan | 17,63 | 14,60 |
| Redup di atas latar / permukaan | 7,51 / 8,27 | 9,45 / 8,44 |
| Teks di atas utama | 9,58 (putih / `#2438A6`) | 8,49 (`#0F1424` / `#9DADF5`) |
| Teks di atas pita kepala | 9,58 (putih / `#2438A6`) | 8,54 (`#F3F2EC` / `#2438A6`) |
| Tinta di atas biru lembut | 14,44 | 12,53 |
| Utama di atas biru lembut | 7,85 | 6,51 |
| Tinta / gelap di atas kuning | 9,84 | 10,23 |
| Tinta di atas kuning lembut | 15,35 | 11,83 |
| Kuning di atas kuning lembut gelap | (tidak dipakai sebagai teks) | 7,41 |
| Hijau di atas latar / permukaan | 6,47 / 7,13 | 9,67 / 8,64 |
| Tinta / hijau di atas hijau lembut | 14,93 / 6,04 | 12,10 / 7,16 |
| Merah di atas latar / permukaan | 5,97 / 6,57 | 9,11 / 8,14 |
| Tinta / merah di atas merah lembut | 13,55 / 5,05 | 13,36 / 7,44 |
| Titik pemisah di atas latar / permukaan (min 3,0) | 3,83 / 4,22 | 4,57 / 4,08 |

Aturan pakai:
- Warna punya arti tetap: **biru** = aksi, **kuning** = butuh perhatian, **hijau** = masuk, **merah** = bahaya.
- Tanda `+` (masuk) dan `−` (keluar) serta posisi kolom tetap wajib.
- Tanpa gradien, glow, atau blur dekoratif.

## Huruf (offline, di `res/font`)

- **Big Shoulders** (tebal 800) untuk judul dan nominal besar, dengan jarak baris longgar agar tidak terpotong pada skala huruf 200%.
  - *Status Tahap 1*: pengunduh lokal `font-util` hanya menyediakan potongan `Big Shoulders Thin Regular` (bobot visual tipis 100), bukan ExtraBold 800. Berkas tipis tersebut tidak dipakai agar tidak merusak tampilan; `plus_jakarta_sans.ttf` dipertahankan sementara sebagai cadangan eksplisit sampai pemilik mengunggah `app/src/main/res/font/big_shoulders_extrabold.ttf` dan berkas lisensi OFL `docs/licenses/BigShoulders-OFL.txt`.
- **Atkinson Hyperlegible Next** untuk isi, label, dan tombol.
  - *Status Tahap 1*: `app/src/main/res/font/atkinson_hyperlegible_next.ttf` (v2.001, `Regular`) terpasang dan hasil pemeriksaan tabel OpenType menunjukkan **`tnum` tersedia di tabel `GSUB`**, sehingga angka tabular di daftar dapat memakai Atkinson Hyperlegible Next. Berkas lisensi OFL terpisah (`docs/licenses/AtkinsonHyperlegibleNext-OFL.txt`) perlu diunggah karena `font-util` hanya mengunduh berkas `.ttf`. Untuk bobot tebal asli (bukan tebal sintetis), pemilik juga dapat mengunggah `app/src/main/res/font/atkinson_hyperlegible_next_bold.ttf`.
- **Inter** (`inter.ttf`) sementara tetap berada di `res/font` hingga optimasi ukuran APK di tahap akhir.

## Bentuk dan bayangan

- Garis tepi tinta `2dp` pada kartu, kolom isian, dan tombol sekunder.
- Sudut: kartu `12dp`, tombol dan kolom `6dp`, chip `4dp`, lembar bawah `16dp` di atas. Baris Buku tetap datar (`0dp`).
- Bayangan padat tanpa blur: geser `4dp` ke kanan bawah dengan warna tinta, **hanya untuk satu elemen utama per layar**.
- Kartu yang berkelompok menempel dan dipisah garis `2dp`, seperti satu papan.
- Tanpa gradien, blur, atau glow.

## Penerapan per layar

- **Beranda**: pita kepala biru berisi "Total saldo" dengan angka besar; di bawahnya "Hari ini" sebagai tiga blok menempel: Masuk (hijau), Keluar (tinta), Pindah (biru lembut). "Perlu dicek" berupa blok kuning. Tombol "Catat" penuh selebar layar.
- **Buku**: kepala grup hari berupa pita tinta dengan teks terang; baris tetap datar dengan titik pemisah.
- **Rencana**: tiap anggaran, target, dan tagihan berupa kartu dengan kepala berwarna sesuai keadaan (biru normal, kuning hampir lewat, merah lewat), badan putih/permukaan, kaki warna lembut untuk catatan. Keadaan selalu ditulis dalam teks juga.
- **Dompet**: daftar rekening sebagai satu papan bergaris 2dp; total di pita biru.
- **Perlu dicek**: kartu dengan kepala kuning; tombol "Benar" utama, "Ubah" dan "Bukan transaksi" bergaris tepi 2dp.
- **Onboarding**: judul besar di pita biru, angka langkah besar.
- **Navigasi bawah**: empat segmen rata dengan garis atas 2dp; segmen aktif terisi biru dengan teks putih; label selalu terlihat. Layar lebar (`>= 600dp`) memakai rel dengan gaya sama.

## Gerak

Hanya untuk sebab-akibat, tanpa loop, dan selalu menghormati pengaturan sistem "Hapus animasi":
- Baris baru "jatuh" ke Buku.
- "Cap" singkat saat dikonfirmasi.
- Tombol utama tertekan turun `2dp` sehingga bayangannya mengecil.
- Angka dan bilah progres tidak memantul (`dampingRatio = 1.0`).

## Bahasa

- Ragam formal, sapaan **Anda**. Tanpa "kamu", "-mu", "yuk", dan bahasa gaul.
- Kalimat pendek dengan pelaku jelas, kata kerja tombol spesifik ("Catat", "Benar", "Bukan transaksi").
- Tanpa kosakata kosong, tanpa emoji dekoratif di judul/tombol/lencana, tanpa tanda pisah em.
- Jangan mengklaim enkripsi atau angka yang tidak diukur.
