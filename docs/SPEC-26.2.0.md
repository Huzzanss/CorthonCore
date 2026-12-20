# CorthonCore 26.2.0 - Spesifikasi

Status: rancangan, belum dikerjakan. Versi target: **26.2.0** (update besar, angka tengah naik).

## Keputusan versi

Fitur ini termasuk update besar karena menambah sistem baru (mode maintenance, jadwal pengumuman, pesan status Discord yang di-edit, dan statistik pemain). Setelah semua fitur selesai, `pom.xml` dinaikkan ke `26.2.0`, lalu `CHANGELOG.md` dan nama JAR di `README.md` ikut diperbarui.

## Urutan pengerjaan

Urutan ini mengikuti dependensi antarfitur:

1. Migrasi 3: tabel `settings` (key, value) dan `maintenance_whitelist` (uuid, name).
2. Counter dasar: playtime dan deaths di progress tracker, serta jumlah pesan Discord yang masih antre.
3. `/stats` dan pesan join (memakai counter dari langkah 2).
4. Status admin (`/corthoncore admin status`).
5. Mode maintenance.
6. Pengumuman terjadwal.
7. Live status Discord (paling akhir, karena butuh pesan yang di-edit).

## 1. Status admin

`/corthoncore admin status` menampilkan:
- TPS 1 menit, 5 menit, dan 15 menit (`Bukkit.getTPS()`).
- Jumlah pemain online dan jumlah maksimal.
- Ukuran `database.db` (termasuk file WAL bila ada).
- Jumlah pesan Discord yang masih antre. Counter diambil dari `DiscordNotifier` (naik saat dikirim, turun saat selesai), karena `ExecutorService` tidak menyediakan ukuran antrean.
- Jumlah stat progress yang belum disimpan, dari `ProgressTracker`.

## 2. Mode maintenance

- Diaktifkan dan dinonaktifkan lewat `/corthoncore admin maintenance on|off [reason]`.
- Status disimpan di tabel `settings`, jadi tetap aktif setelah restart.
- Whitelist dikelola lewat `/corthoncore admin maintenance whitelist add|remove|list <player>`, disimpan di `maintenance_whitelist`.
- Pemain dengan permission `corthoncore.maintenance.bypass` (default op) selalu boleh masuk.
- MOTD khusus saat maintenance diatur di `config.yml` (`maintenance.motd`) dan dipasang lewat `ServerListPingEvent`.
- Pemain yang tidak masuk whitelist ditolak saat login (`AsyncPlayerPreLoginEvent`) dengan pesan dari `lang.yml`.

## 3. Pengumuman terjadwal

- **Tip bergilir**: daftar tip di `config.yml` (`scheduled.tips`), ditampilkan bergantian setiap `scheduled.tip-interval-minutes`. Tip dikirim ke chat, bukan title, supaya tidak mengganggu.
- **Peringatan restart**: `/corthoncore admin restart <menit>` memulai hitung mundur. Peringatan dikirim pada 10, 5, 4, 3, 2, dan 1 menit sebelumnya, lewat title, chat, dan channel `announcements` di Discord.
- Plugin tidak mematikan server. Restart tetap dilakukan admin atau script di luar plugin.

## 4. Live status Discord

- Satu pesan di channel `server-status` diperbarui setiap 5 menit. Isinya jumlah pemain online per dunia yang sedang dimuat.
- Saat pertama kali jalan, plugin mengirim pesan dengan `POST <webhook>?wait=true`, lalu menyimpan ID pesan dari respons di tabel `settings`.
- Pembaruan berikutnya memakai `PATCH <webhook>/messages/<id>`.
- Jika pesan sudah dihapus (HTTP 404), plugin mengirim pesan baru dan menyimpan ID-nya.
- Tidak perlu bot, karena webhook bisa mengedit pesannya sendiri.

## 5. `/stats`

Menampilkan:
- **Waktu bermain**: counter `playtime` di progress tracker, bertambah 1 menit setiap menit untuk pemain online. Akurasinya sekitar ±1 menit.
- **Jumlah Player Warp**: dihitung dari `player_warps` lewat query asinkron.
- **Jumlah kematian**: counter `deaths`, bertambah dari `PlayerDeathEvent`.
- **Jumlah stempel** dan **bintang yang diterima**: **belum bisa diisi**. Kedua fitur itu (Paspor Dunia dan Bintang Warp) belum dibuat. Di versi ini ditampilkan `0`, dan nilainya baru akurat setelah fitur itu dibuat.

## 6. Pesan join berbeda

- **Pemain baru** (`!player.hasPlayedBefore()`): pesan sambutan dari `lang.yml`.
- **Pemain lama**: pesan kembali yang menampilkan ringkasan singkat, yaitu waktu bermain dan jumlah Player Warp.
- Tantangan yang belum selesai dan bintang yang diterima **belum bisa ditampilkan** sampai fitur Tantangan Harian dan Bintang Warp dibuat.

## Keputusan yang perlu diambil

1. **Maintenance**: saat diaktifkan, apakah pemain online yang tidak ada di whitelist langsung di-kick? Default saya: tidak, hanya pemain baru yang ditolak.
2. **Tip**: cukup chat, atau juga title? Default saya: chat saja, dan tidak dikirim ke Discord.
3. **Live status Discord**: teks biasa, atau embed? Default saya: teks biasa.
4. **Live status Discord**: menampilkan semua dunia yang dimuat, atau hanya dunia dari `hub-items`? Default saya: semua dunia yang dimuat.
5. **Pesan join**: default di atas sudah cukup, atau ada format tertentu?
