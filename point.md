# CorthonCore - Ringkasan Pekerjaan

Dokumen ini mencatat apa saja yang sudah dikerjakan di folder plugin `CorthonCore`, apa yang belum, dan hal yang perlu dicek.

Terakhir diperbarui: 2026-12-20. Versi saat ini: **26.2.1**. Lisensi: **MIT**.

---

## 1. Setup Proyek

- Proyek Maven dengan `pom.xml`, target **Paper 26.4.1** dan **Java 25**.
- Dependency `paper-api` dikunci ke `26.4.1.build.74-alpha` (sesuai launcher `paper-26_4_1-74.jar`).
- Dependency `sqlite-jdbc` ikut di-shade ke dalam JAR.
- Build dijalankan dengan `mvn clean package` dan menghasilkan `target/CorthonCore-<versi>.jar`.
- Masalah yang sudah diselesaikan saat build:
  - Maven awalnya memakai JDK 21, sehingga `release 25` ditolak. Solusinya memakai Temurin JDK 25 dan mengatur `JAVA_HOME`.
  - `AdvancementDisplay` yang dipakai ternyata versi Bukkit yang deprecated. Diganti ke `io.papermc.paper.advancement.AdvancementDisplay`.

## 2. Versi Plugin

| Versi | Keterangan |
|---|---|
| 1.0.0 | Rilis awal: hub, Server Warps, Player Warps, teleport, mode PROXY |
| 1.1.0 | Lokasi spawn dan hub, `lang.yml`, migrasi database, progress tracker, reward engine, pengumuman, notifikasi Discord |
| 26.1.0 | Penomoran diganti ke format `MINECRAFT.FITUR.PERBAIKAN` (angka depan mengikuti versi Minecraft) |
| 26.2.0 | Status admin, maintenance mode, tips terjadwal, hitung mundur restart, live status Discord, `/stats`, pesan join |
| 26.2.1 | `/corthoncore admin disable|enable spawn|hub|selector` |

Aturan versi yang disepakati:
- Angka depan: versi Minecraft (`26`).
- Angka tengah: naik untuk update besar dan fitur baru.
- Angka belakang: naik untuk perbaikan bug dan penambahan kecil.
- Setiap perubahan, `pom.xml`, `CHANGELOG.md`, dan nama JAR di `README.md` ikut diperbarui.

## 3. Fitur yang Sudah Dibuat

### Hub dan menu
- `/hub`: teleport ke hub dunia tempat pemain berada. Kalau belum ada hub di dunia itu, menu GUI terbuka.
- `/menu`: selalu membuka menu GUI.
- Kompas Hub diberikan saat join (slot bisa diatur) dan dibuka dengan klik kanan.
- Tombol dunia dan server diatur di `config.yml`, lengkap dengan ikon, slot, dan lore. Jumlah pemain online per dunia ditampilkan.

### Spawn dan lokasi admin
- `/spawn`: teleport ke spawn. Setiap pemain dikirim ke spawn saat join.
- `/corthoncore admin set spawn` dan `set hub` menyimpan lokasi. Hub disimpan per dunia.
- `/corthoncore admin remove spawn|hub` dan `info`.

### Server Warps dan Player Warps
- `/warps`: menu warp resmi buatan admin, dari `config.yml`.
- `/pwarp`: daftar Player Warps semua pemain, dengan halaman (Previous dan Next).
- `/pwarp set <nama>` dan `/pwarp delete <nama>`. Nama 3-16 karakter (huruf, angka, `_`).
- Batas warp per pemain dari `default-max-player-warps`. Dunia tertentu bisa diblokir dari pembuatan warp.

### Teleport
- Hitung mundur (default 3 detik) dan dibatalkan kalau pemain bergerak.
- Cek lokasi aman: tidak boleh di dalam blok padat atau di atas lava. Kalau tidak aman, dicari posisi sampai 3 blok ke atas.
- Mode `MULTIVERSE` (antar dunia) dan `PROXY` (antar server lewat BungeeCord).

### Pengumuman
- `/corthoncore admin announcement <title> | <subtitle>` dan alias `/announcement <title> | <subtitle>`.
- Title layar penuh, suara, dan pesan chat ke semua pemain online. Selalu dikirim ke Discord.

### Notifikasi Discord
- Empat channel, masing-masing webhook sendiri: `server-status`, `player-activity`, `achievements`, `announcements`.
- Event: server nyala dan mati, pemain masuk dan keluar, pemain mati, advancement.
- Pengiriman lewat antrean, dengan `allowed_mentions` kosong supaya tidak ada `@everyone`.
- `/corthoncore admin discord test <channel>` untuk menguji webhook.

### Maintenance, jadwal, dan status (26.2.0)
- `/corthoncore admin maintenance on|off`. Pemain yang tidak ada di whitelist ditolak saat login. MOTD khusus tampil di daftar server.
- `/corthoncore admin maintenance whitelist add|remove|list <player>`.
- Tips bergilir di chat (`scheduled.tips` di config).
- `/corthoncore admin restart <menit>|cancel`: hitung mundur dengan title, chat, dan Discord pada 10, 5, 4, 3, 2, 1 menit, dan pesan "now". Plugin tidak mematikan server.
- `/corthoncore admin status`: TPS, jumlah pemain, ukuran database, antrean Discord, dan progress yang belum tersimpan.
- Live status Discord: satu pesan di `server-status` yang di-edit setiap 5 menit dengan jumlah pemain per dunia.

### Statistik dan pesan join (26.2.0)
- `/stats`: waktu bermain, jumlah Player Warp, stempel (selalu 0), bintang (selalu 0), dan jumlah kematian.
- Pesan join: sambutan untuk pemain baru, dan ringkasan untuk pemain lama (waktu bermain dan jumlah warp).

### Nonaktifkan fitur (26.2.1)
- `/corthoncore admin disable|enable spawn|hub|selector`.
  - `spawn`: mematikan `/spawn` dan pengiriman pemain ke spawn saat join.
  - `hub`: mematikan `/hub`.
  - `selector`: menyembunyikan tombol dunia dan server di menu Hub.
- Status disimpan di tabel `settings`, jadi tetap berlaku setelah restart.

### Keamanan GUI dan lokalisasi
- Item di GUI tidak bisa diambil, dipindah, atau di-drag. Ada cooldown klik (default 500 ms).
- Semua teks plugin ada di `lang.yml` dalam bahasa Inggris. Kunci yang hilang otomatis diisi dari default di JAR.

### Infrastruktur
- **Migrasi skema** dengan tabel `schema_version`. Migrasi 1: tabel awal. Migrasi 2: `player_progress`. Migrasi 3: `settings` dan `maintenance_whitelist`.
- **Progress tracker**: data pemain dimuat saat join, disimpan berkala dan saat keluar, lewat satu thread background.
- **Reward engine**: hadiah tipe `item`, `command`, dan `effect`. Belum dipakai fitur mana pun.
- **Zona waktu** `timezone` (default `Asia/Jakarta`). Belum dipakai fitur mana pun.
- **Klik kiri dan kanan** di GUI sudah dibedakan.

## 4. Fitur yang Belum Dibuat

Dari `docs/SPEC.md`:
- Batas Player Warp per rank (`corthoncore.pwarp.max.<n>`).
- Moderasi Player Warp (`admin pwarp list` dan `delete`).
- Kunci dunia sementara (`admin lock` dan `unlock`).
- Bintang Warp.
- Paspor Dunia (`/passport`).
- Tantangan Harian (`/dailyquest`).
- Kotak Harian (`/dailyreward`).
- Teleport sinematik (partikel, suara, blindness; tanpa kamera).
- Papan Juara di spawn (TextDisplay).
- PlaceholderAPI.

Ide yang sudah diusulkan tapi belum dipilih:
- Riwayat teleport (`/history`), tempat favorit, ulang tahun join.
- Log aksi admin, ban sementara untuk Player Warp, pengecekan lokasi aman massal.
- Ringkasan harian Discord, peringatan TPS rendah, pembersihan Player Warp yang tidak aktif.

## 5. Dokumen dan Aset

| File | Isi | Status |
|---|---|---|
| `README.md` | Deskripsi plugin, fitur, permission, perintah, instalasi, konfigurasi, dan build (bahasa Inggris) | Sudah dibuat ulang sesuai 26.2.1 |
| `CHANGELOG.md` | Riwayat perubahan (bahasa Inggris) | Sudah sampai 26.2.1 |
| `LICENSE` | Lisensi MIT, hak cipta "Corthon" 2026 | Sudah dibuat |
| `docs/SPEC.md` | Spesifikasi fitur 1-11 dan urutan pengerjaan | Infrastruktur selesai. Fitur 1-11 belum dibuat, kecuali yang sudah masuk versi 26.2.x |
| `docs/ANNOUNCEMENT_DISCORD.md` | Spesifikasi pengumuman dan notifikasi Discord | Sudah dibuat |
| `docs/SPEC-26.2.0.md` | Spesifikasi versi 26.2.0 | Masih tertulis "belum dikerjakan" padahal sudah dibuat. Perlu diperbarui |
| `point.md` | Dokumen ini | Diperbarui |
| Ikon (`CorthonCore-icon.png` dan `.svg`) | Ikon 512×512 untuk Modrinth | Dibuat di folder output. Belum disalin ke folder proyek |

## 6. Struktur Kode

```
src/main/java/com/corthon/core/
├── CorthonCore.java
├── commands/     AnnouncementCommand, CorthonCoreCommand, HubCommand, MenuCommand,
│                 PlayerWarpCommand, SpawnCommand, StatsCommand, WarpsCommand
├── database/     Database, Migrations, SettingsDao, WhitelistDao, LocationDao,
│                 PlayerWarpDao, ProgressDao
├── discord/      DiscordNotifier
├── gui/          CorthonGui, ClickAction, HubGui, ServerWarpGui, PlayerWarpGui
├── lang/         Lang
├── listeners/    DiscordListener, GuiListener, MaintenanceListener, PlayerListener
├── managers/     AnnouncementManager, ConfigManager, CooldownManager,
│                 DiscordStatusManager, FeatureManager, LocationManager,
│                 MaintenanceManager, PlayerWarpManager, ProgressTracker,
│                 RewardManager, ScheduleManager, TeleportManager
├── model/        HubItem, PlayerWarp, Reward, SavedLocation, ServerWarp
└── utils/        ItemBuilder, MapValues, MessageUtil, SafeTeleportUtil, TimeFormat
```

Resource:
- `src/main/resources/plugin.yml`: perintah dan permission.
- `src/main/resources/config.yml`: pengaturan plugin.
- `src/main/resources/lang.yml`: semua teks plugin.

## 7. Tabel Database

| Tabel | Dibuat di | Isi |
|---|---|---|
| `schema_version` | Migrasi | Versi skema saat ini |
| `player_warps` | Migrasi 1 | Player Warps |
| `saved_locations` | Migrasi 1 | Spawn dan hub per dunia |
| `player_progress` | Migrasi 2 | Waktu bermain, kematian, dan stat lain per pemain |
| `settings` | Migrasi 3 | Status maintenance, ID pesan status Discord, dan status fitur nonaktif |
| `maintenance_whitelist` | Migrasi 3 | Daftar pemain yang boleh masuk saat maintenance |

## 8. Hal yang Perlu Dicek

- **Kode 26.2.0 dan 26.2.1 belum di-compile.** Build terakhir yang berhasil adalah 26.1.0. Kode maintenance, scheduler, status Discord, `/stats`, pesan join, dan disable/enable perlu dibuild dan diuji.
- **Ikon belum ada di folder proyek.** Salin `CorthonCore-icon.png` ke folder `CorthonCore` secara manual sebelum upload ke Modrinth.
- **Upload ke Modrinth** perlu diisi manual: summary, lisensi (MIT), dan ikon.
- **Warning deprecation di `RewardManager.java`.** `new PotionEffect(type, duration, amplifier)` deprecated. Tidak menghentikan build.
- **File kosong `.placeholder-check`** di folder `CorthonCore` tidak sengaja dibuat. Aman dihapus manual.
- **`docs/SPEC-26.2.0.md`** perlu diberi status "selesai".
- **Keputusan yang berbeda dari spesifikasi**:
  - Permission `corthoncore.maintenance.bypass` dihapus. Maintenance hanya memakai whitelist.
  - Pesan "restarting now" ditambahkan di akhir hitung mundur.
  - Stempel dan bintang di `/stats` selalu 0.
  - Perintah `disable|enable` ada di bawah `/corthoncore admin`, bukan `/corthoncore` langsung.
- **Pengujian yang belum dilakukan**: semua fitur belum diuji di server Paper 26.4.1 yang sebenarnya.

## 9. Keputusan yang Sudah Diambil

- Semua teks plugin dalam bahasa Inggris. Percakapan dengan Anda tetap bahasa Indonesia.
- Perintah admin ada di bawah `/corthoncore admin`. Pengecualian: `/announcement` sebagai alias.
- Hub dibuat per dunia. Spawn global.
- Pengumuman selalu dikirim ke Discord.
- Notifikasi Discord memakai empat channel terpisah.
- Pesan Discord memakai `allowed_mentions` kosong.
- Restart tidak mematikan server dari dalam plugin.
- Tip terjadwal hanya dikirim ke chat, tidak ke Discord.
- Lisensi plugin: **MIT**.
- Versi mengikuti aturan di bagian 2.
