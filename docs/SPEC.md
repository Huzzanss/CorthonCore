# CorthonCore - Spesifikasi Final

Target: Paper 26.4.1, Java 25.

## Aturan umum

- Semua teks yang dilihat pemain atau admin (pesan chat, judul GUI, nama item, lore, deskripsi perintah, pesan log) memakai bahasa Inggris.
- Semua teks disimpan di `lang.yml`. File default ada di dalam JAR. Kunci yang belum ada di file pengguna ditambahkan otomatis saat start.
- Komentar di `config.yml` juga bahasa Inggris.

## Nama perintah

| Fitur | Perintah |
|---|---|
| Lokasi (spawn, hub) | `/spawn`, `/hub`, `/menu` |
| Server Warps | `/warps` |
| Player Warps | `/pwarp` (alias `/pwarps`) |
| Kotak Harian | `/dailyreward` |
| Paspor Dunia | `/passport` |
| Tantangan Harian | `/dailyquest` |
| Admin (semua di bawah `/corthoncore admin`) | `set spawn`, `set hub`, `remove spawn\|hub`, `info`, `reload`, `pwarp list`, `pwarp delete`, `lock`, `unlock`, `board add`, `board remove` |

## Infrastruktur

1. Migrasi skema: tabel `schema_version`, migrasi berurutan.
2. `lang.yml`: semua pesan dengan placeholder `{nama}`.
3. Reward engine: `item`, `command` (dengan `%player%`), `effect`.
4. Progress tracker: mencatat kejadian di memori, ditulis ke database secara periodik.
5. Zona waktu: default `Asia/Jakarta` (WIB), bisa diubah di config.
6. Jenis klik GUI: klik kiri dan kanan dibedakan.

## Fitur

### 1. Batas Player Warp per rank
- Permission `corthoncore.pwarp.max.<angka>`, dipakai angka tertinggi yang dimiliki pemain.
- `corthoncore.pwarp.max.unlimited` berarti tanpa batas.
- Kalau tidak ada permission, dipakai `default-max-player-warps`.
- Pengecekan hanya saat `/pwarp set`. Warp lama tidak dihapus jika batas diturunkan.

### 2. Moderasi Player Warp
- `/corthoncore admin pwarp list <pemain>` (cari berdasarkan nama terakhir, dengan halaman).
- `/corthoncore admin pwarp delete <pemain> <nama> [reason]`.
- Jika nama pemain ambigu, tampilkan semua UUID dan minta admin memilih.
- Pemilik diberi pesan jika sedang online. Setiap penghapusan dicatat ke log server.

### 3. Kunci dunia
- `/corthoncore admin lock <world> [reason]`, `/corthoncore admin unlock <world>`, `/corthoncore admin lock` (tanpa argumen menampilkan daftar).
- Status disimpan di tabel `world_locks`.
- Teleport, `/spawn`, `/hub`, klik GUI, dan portal yang menuju dunia terkunci dibatalkan dengan pesan berisi alasan.
- Pemain yang sedang berada di dunia yang dikunci dipindah ke spawn.
- Permission `corthoncore.lock.bypass` (default op) tetap bisa masuk.

### 4. PlaceholderAPI (soft-dependency)
- `%corthon_online_<world>%`, `%corthon_online_total%`, `%corthon_pwarps%`, `%corthon_pwarps_total%`.
- Nilai di-cache di memori. Di mode PROXY, `online_<world>` untuk dunia server lain mengembalikan kosong.

### 5. Kotak Harian (`/dailyreward`)
- Pemain bisa klaim sekali per hari (reset 00:00 WIB, bisa diubah).
- Sistem streak: hari berturut-turut menaikkan tier hadiah. Melewatkan satu hari mengulang streak dari awal.
- Hadiah dipilih dari daftar berbobot di config, dicatat dulu di tabel `daily_claims`, lalu animasi roulette berjalan (sekitar 25 putaran dengan jeda makin lama).
- Klik selama animasi diabaikan. Jika pemain menutup GUI, hadiah tetap diberikan.
- Hadiah bisa berupa item, gelar lewat command (misal LuckPerms), atau efek.

### 6. Paspor Dunia (`/passport`)
- Stempel didapat saat pertama kali masuk ke dunia atau teleport ke warp tertentu.
- Sumber stempel didefinisikan di config. Default: setiap dunia di hub-items dan setiap server warp.
- Dicatat sekali per pemain per sumber (kunci UNIQUE), tidak pernah reset.
- Target jumlah stempel memberi hadiah sekali per target.
- GUI 3 baris: stempel yang sudah didapat berwarna, yang belum abu-abu dengan petunjuk.

### 7. Bintang Warp
- Pemain boleh memberi bintang ke beberapa Player Warp, tetapi hanya satu bintang per warp per pemain.
- Pemilik tidak bisa memberi bintang ke warp sendiri.
- Klik kiri teleport, klik kanan memberi atau mencabut bintang.
- Urutan GUI: bintang terbanyak dulu, lalu yang terbaru.
- Warp dengan bintang minimal (default 10) diberi label "Popular".
- Saat warp dihapus, bintangnya ikut dihapus. Kolom `stars` ditambahkan lewat migrasi.

### 8. Papan Juara di spawn
- `/corthoncore admin board add <playtime|warps|stamps>` dan `board remove` (menghapus papan terdekat).
- Memakai TextDisplay. Posisi disimpan di tabel `leaderboards`.
- Data diambil asinkron setiap 5 menit (bisa diatur), lalu teks diperbarui di main thread.
- Playtime dihitung dari selisih join dan quit, disimpan saat quit dan periodik.

### 9. Teleport sinematik
- Lapis yang bisa diaktifkan terpisah: partikel di asal dan tujuan, suara, dan efek blindness singkat (sekitar 0,5 detik).
- Tanpa kamera.
- Berjalan setelah teleport berhasil dan tidak menunda teleport. Dibatalkan jika pemain keluar.

### 10. Tantangan Harian (`/dailyquest`)
- Tiga misi per pemain per hari, dipilih acak per pemain (seed dari tanggal dan UUID) dari daftar di config.
- Contoh misi: kunjungi 3 Player Warp berbeda, pindah dunia 2 kali, beri 1 bintang, klaim Kotak Harian, dapatkan 2 stempel.
- Progres di tabel `mission_progress`. Misi "warp berbeda" menyimpan id tujuan yang sudah dihitung.
- Ketiga misi selesai memberi hadiah bonus.
- Reset 00:00 sesuai zona waktu. `/dailyquest` membuka GUI progres.

## Urutan pengerjaan

1. Infrastruktur: migrasi skema, `lang.yml` (dan translasi semua teks ke English), reward engine, progress tracker, zona waktu, jenis klik GUI.
2. Batas warp per rank dan moderasi Player Warp.
3. Kunci dunia.
4. Bintang Warp.
5. Paspor Dunia dan Tantangan Harian.
6. Kotak Harian.
7. Teleport sinematik.
8. Papan Juara.
9. PlaceholderAPI.
