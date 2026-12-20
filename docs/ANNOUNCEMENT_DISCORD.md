# Announcement dan Notifikasi Discord - Spesifikasi Final

## 1. Pengumuman in-game

Perintah utama dan alias:

```
/corthoncore admin announcement <title> | <subtitle>
/announcement <title> | <subtitle>              (alias, sama seperti di atas)
```

- Title dan subtitle ditampilkan sebagai title layar penuh ke semua pemain online. Kode warna `&` didukung.
- Subtitle boleh kosong. Teks juga dicetak ke chat.
- Pengumuman selalu dikirim ke channel Discord `announcements`.
- Durasi dan suara diatur di `config.yml` (`announcement.*`).
- Permission: `corthoncore.admin`. Setiap pengumuman dicatat di log server beserta nama pengirim.

Alias `/announcement` adalah perintah terpisah di `plugin.yml` dengan permission yang sama. Perintah ini tidak muncul di `/corthoncore`.

## 2. Channel Discord

Satu webhook per kategori. Kolom yang kosong berarti kategori itu dimatikan.

| Channel | Event |
|---|---|
| `server-status` | Server nyala, server mati |
| `player-activity` | Pemain masuk, pemain keluar, pemain mati |
| `achievements` | Advancement |
| `announcements` | Pengumuman (selalu) |

- Pengiriman asinkron lewat satu antrean dengan jeda kecil supaya tidak kena rate limit (HTTP 429).
- Setiap pesan memakai `allowed_mentions: { parse: [] }`, jadi teks pemain atau admin tidak bisa memicu `@everyone` atau mention role.
- Saat server mati, pesan dikirim sinkron dengan batas sekitar 3 detik.
- `/corthoncore admin discord test <channel>` mengirim pesan uji ke satu channel dan melaporkan hasilnya.

## 3. Event

| Event | Channel | Isi |
|---|---|---|
| Server nyala | `server-status` | Teks saja |
| Server mati | `server-status` | Teks saja |
| Pemain masuk | `player-activity` | Teks saja, setiap kali |
| Pemain keluar | `player-activity` | Teks saja, setiap kali |
| Pemain mati | `player-activity` | Pesan kematian vanilla |
| Advancement | `achievements` | Semua frame (task, goal, challenge) dengan `display`. Resep dilewati. |

Setiap event bisa dinyalakan atau dimatikan di config.

## 4. Config

```yaml
discord:
  enabled: false
  username: "CorthonCore"
  webhooks:
    server-status: ""
    player-activity: ""
    achievements: ""
    announcements: ""
  events:
    server-start: true
    server-stop: true
    join: true
    quit: true
    death: true
    advancement: true

announcement:
  fade-in: 10
  stay: 70
  fade-out: 20
  sound: ENTITY_PLAYER_LEVELUP
```

## 5. Keamanan

- URL webhook adalah rahasia. Jangan ditampilkan di chat atau log, dan jangan commit `config.yml` yang berisi URL ini ke repo publik.
- Pesan Discord memakai batas panjang 2000 karakter. Teks yang lebih panjang dipotong.
- Format Markdown dari nama pemain atau teks pengumuman di-escape supaya tidak merusak tampilan di Discord.
