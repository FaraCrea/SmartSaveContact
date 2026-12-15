# Riset & Analisa Mendalam: "Autosave Contacts" (Wealthmize) & Kategori Aplikasi Sejenis

Tanggal riset: 21 Juli 2026
Target: `com.growyourwealth.autosavewhatsappnumbers` (Play Store)

---

## 1. Ringkasan Eksekutif

**Aplikasi yang kamu maksud terkonfirmasi bernama "Autosave Contacts", dikembangkan oleh Wealthmize** (developer perorangan bernama Mohd Sufiyan Moazzam Ali Shah, berbasis di Mumbra, Maharashtra, India). Website resminya: **autosavecontacts.com**.

Temuan paling penting dari riset ini:

1. **Konsepnya valid, eksekusinya buruk.** App ini punya 50rb+ unduhan (bukti ada demand nyata) tapi rating cuma **1,9 dari 5 bintang (668-672 ulasan)** — salah satu rating terburuk yang saya lihat untuk app dengan install base sebesar itu. Ini sinyal kuat: ada peluang nyata untuk versi yang lebih baik.
2. **Mekanisme teknisnya BUKAN cuma "capture lalu jadi file"** seperti dugaan awal kamu — ada 5 teknik berbeda yang dipakai/dikombinasikan (dijelaskan di bagian 3).
3. **Ada perubahan kebijakan Google Play yang sangat relevan** (mulai berlaku 28 Januari 2026 — jadi sudah aktif sekarang) yang mengetatkan izin `AccessibilityService` yang jadi tulang punggung app ini. Ini kemungkinan besar penyebab beberapa bug/keluhan terbaru di ulasan.
4. Setidaknya ada **6 pesaing langsung/tidak langsung** dengan pola bisnis yang mirip-mirip, plus proyek open-source di GitHub yang gratis tapi terbatas.

---

## 2. Profil Aplikasi Target: Autosave Contacts

| Atribut | Detail |
|---|---|
| Nama | Autosave Contacts |
| Package ID | `com.growyourwealth.autosavewhatsappnumbers` |
| Developer | Wealthmize (Mohd Sufiyan Moazzam Ali Shah — Mumbra, Maharashtra, India) |
| Rating | **1,9 ★** dari 668-672 ulasan |
| Unduhan | 50.000+ |
| Update terakhir | 28 Feb 2026 |
| Kontak | autosavecontactsapp@gmail.com, WhatsApp +91 7400212304 |
| Website resmi | https://autosavecontacts.com |
| Produk sampingan | Ekstensi Chrome "Autosave Contacts – Bulk Whatsapp Contacts Saver" (baru, 486 user, rating 5,0 dari cuma 4 rating — sample terlalu kecil untuk berarti) |
| App lain dari dev sama | Auto Scroll Pro, BulkSendly WA Marketing Tool (bulk sender WA), Textpixzo |

### Fitur yang diklaim
- **Ekstrak nomor dari chat & grup WhatsApp** (otomatis, real-time)
- **Ekstraksi nomor grup** — ambil semua member grup sekali ketuk
- **Deteksi nomor dari gambar/screenshot** (OCR)
- **Text-to-Contact converter** — paste teks dari SMS/spreadsheet/catatan → jadi kontak
- **Simpan dari Log Panggilan**
- **Export ke VCF (vCard) & CSV**
- **Backup & restore satu ketukan**
- Update Feb 2026: dukungan ekstensi Chrome untuk desktop & pengguna iPhone

### Model bisnis — ini titik lemah terbesarnya
Free trial **cuma 2 hari**, setelah itu wajib beli paket **Bulanan / Tahunan / Lifetime**. Yang mencurigakan: pembayaran diarahkan **manual via WhatsApp** ("contact us on WhatsApp for guidance"), bukan lewat Google Play Billing standar. Ini pola umum di kalangan developer indie India/Asia Selatan untuk menghindari potongan 15-30% Play Store — tapi ini **melanggar kebijakan Play Store** soal pembayaran konten digital, dan jadi red flag kepercayaan bagi user (kesannya kurang transparan).

### Pola keluhan di ulasan (sample nyata dari Play Store)
- *"Bagus sih tapi cuma 2 kali pemakaian harus premium"* (trial terlalu pendek)
- *"apa ini gabisa buat save otomatis aneh"* (fitur andalan — auto save — dilaporkan tidak jalan)
- *"iya lagi ngga bisa daftar akun kocak"* (Juni 2026 — bug pendaftaran akun, kemungkinan terkait penyesuaian kebijakan Play terbaru)
- Respons developer ke ulasan negatif **selalu template defensif** yang sama: "Don't Spread Negativity Please contact us on Whatsapp..." — bukan perbaikan produk.

### Inkonsistensi privasi
Play Store "Data Safety" bilang **"Tidak ada data yang dikumpulkan/dibagikan"**, tapi Privacy Policy resmi mereka sendiri bilang app **"mengumpulkan nomor telepon dari gambar, teks & chat WhatsApp"** (disimpan lokal di HP). Secara teknis tidak salah — karena rubrik Play "data collected" berarti data yang dikirim keluar perangkat — tapi ini contoh disclosure yang membingungkan/kurang rapi.

---

## 3. Cara Kerja Teknis Sebenarnya (Bukan Cuma "Capture → File")

Ini bagian paling penting untuk kamu kalau mau bikin versi sendiri. Ada **5 teknik berbeda** yang dipakai app-app di kategori ini:

### A. `AccessibilityService` (mekanisme utama Autosave Contacts)
Android punya API aksesibilitas untuk membantu penyandang disabilitas membaca layar. App ini "menyalahgunakannya" (secara legal, dengan disclosure) untuk **membaca teks yang tampil di layar** (`AccessibilityNodeInfo.getText()`) saat kamu buka WhatsApp, lalu di-*regex-match* untuk pola nomor telepon secara real-time. Inilah yang bikin app bisa "otomatis" mendeteksi nomor begitu chat dibuka — bukan sihir, cuma baca layar terus-menerus saat servicenya aktif.

**Ini teknik paling powerful tapi paling berisiko dari sisi kebijakan** (lihat bagian 4).

### B. Google ML Kit — Text Recognition (OCR on-device)
Untuk fitur "deteksi nomor dari gambar/screenshot", mereka pakai **ML Kit Text Recognition** (`com.google.android.gms:play-services-mlkit-text-recognition`) — OCR gratis dari Google yang jalan sepenuhnya di perangkat (offline, privasi terjaga). Setelah teks terbaca, tinggal regex match nomor telepon.

### C. `READ_CALL_LOG` (untuk fitur "simpan dari log panggilan")
Permission ini dipakai hanya saat user aktif memilih fitur itu — dibatasi waktu dan tidak berjalan di background terus-menerus (kalau tidak, Play Store pasti reject).

### D. `NotificationListenerService` — teknik alternatif dari kompetitor
Menariknya, kompetitor **"WA Auto Contact Saver" (Cristaline Tech)** pakai pendekatan **berbeda**: baca isi **notifikasi WhatsApp** yang masuk (nama pengirim + preview pesan) alih-alih membaca layar penuh. Ini secara arsitektur lebih ringan, meski tetap butuh izin khusus ("Notification Access") yang juga diawasi Google.

### E. Chrome Extension — DOM scraping di WhatsApp Web
Untuk versi desktop, baik Wealthmize maupun banyak proyek open-source (lihat bagian 5) memakai **content script** yang membaca elemen DOM di web.whatsapp.com secara langsung di browser — tidak butuh permission Android sama sekali, tapi cuma jalan saat WhatsApp Web dibuka.

Semua teknik ujungnya sama: generate file **VCF (vCard)** — format standar yang bisa langsung diimpor ke Contacts app Android/iOS — atau CSV untuk Excel/Google Sheets.

---

## 4. Temuan Kritis: Perubahan Kebijakan Google Play (Sangat Relevan!)

Ini temuan paling penting untuk siapa pun yang mau bangun app di kategori ini **sekarang**:

Google Play **memperketat drastis kebijakan penggunaan `AccessibilityService`**, dengan enforcement penuh mulai **28 Januari 2026** — yang berarti **sudah berlaku aktif hari ini**. Poin-poinnya:

- App yang BUKAN accessibility tool asli (seperti kategori "autosave contacts" ini) **wajib** mendeklarasikan use case-nya secara eksplisit di Play Console.
- Wajib ada **in-app disclosure yang jelas** + **consent eksplisit dari user** sebelum mengaktifkan fitur.
- Penggunaan yang "deceptive" atau tidak dideklarasikan bisa berujung **app di-suspend, bahkan akun developer di-terminate**.

**Ini kemungkinan besar menjelaskan**: kenapa beberapa app di kategori ini baru saja update (Wealthmize 28 Feb 2026, kompetitor SMM Africa & Cristaline Tech update Juli 2026), dan kenapa ada laporan bug pendaftaran akun di ulasan Juni 2026 — mereka kemungkinan sedang scramble menyesuaikan diri dengan kebijakan baru.

**Fakta menarik lain**: hampir semua app di kategori ini (Wealthmize, SMM Africa, dll) memakai **bahasa disclosure yang nyaris identik kata-per-kata** ("is user-initiated", "can be turned off at any time in device Accessibility settings", dst). Ini indikasi kuat bahwa para developer indie ini mencontek dari **template/tutorial/kursus yang sama** yang beredar di komunitas developer (kemungkinan kursus Udemy/YouTube India atau template Codecanyon tentang "cara bikin app WhatsApp automation").

---

## 5. Peta Kompetitor

| App | Developer | Rating | Unduhan | Teknik Utama | Model Harga | Catatan |
|---|---|---|---|---|---|---|
| **Autosave Contacts** | Wealthmize (India) | 1,9★ (668) | 50rb+ | AccessibilityService + OCR + CallLog | Trial 2 hari → bayar manual via WA | Market leader tapi reputasi terburuk |
| AutoSave Contact | SMM Africa | belum cukup data | 1rb+ | AccessibilityService | In-app purchase | Data safety lebih buruk (koleksi lokasi + data pribadi) |
| AutoSave Contact | Om Net Solution | 1,9★ (415) | - | - | - | Keluhan: app suka force-close |
| **WA Auto Contact Saver** | Cristaline Tech | belum cukup data | 1rb+ | **NotificationListenerService** | Gratis 20 simpan → $2/bln atau $15/thn, + rewarded ads untuk slot tambahan | **Model harga jauh lebih masuk akal** — patut dicontoh |
| 6+ proyek open-source (GitHub) | Individu/hobiis | N/A | N/A | Chrome ext, DOM scraping WA Web | Gratis (MIT/GPL) | Hanya desktop, tanpa auto-capture di HP, proyek kecil (2-6 stars), jarang di-maintain |
| EazyBe | Startup (didanai) | - | - | Chrome ext + sync CRM + AI agent | Freemium → B2B subscription mahal | **Bukan pesaing langsung** — ini kelas "WhatsApp CRM" untuk tim sales, bukan simple contact saver |

### Proyek open-source yang saya temukan di GitHub (relevan sebagai referensi teknis, gratis):
- `AmitDas4321/TextSnap-Contacts-Extractor` — Chrome ext, ekspor CSV/Excel/JSON/vCard
- `dqureshiumar/whatsapp-bulk-contact-saver` — Chrome ext → .vcf, MIT license
- `odai-dev/whatsapp-contact-exporter` — CSV/XLSX/vCard
- `theamanjs/WhatsApp-Group-Exporter`
- `Mb-hunt/WhatsApp-Contact-Extractor` — cukup tempel script di console browser, tanpa install
- `zubairjammu786/wacontactsaver` — GPL-3.0, pendekatan manual mapping nomor→nama

Semuanya kecil skala (2-6 GitHub stars), dan secara eksplisit menyebut diri "tidak berafiliasi dengan WhatsApp/Meta" — area abu-abu terhadap Terms of Service WhatsApp (yang melarang scraping otomatis), meski untuk pemakaian personal skala kecil risikonya rendah.

---

## 6. Rekomendasi Kalau Kamu Mau Bikin Versi Lebih Baik

Tidak ada satupun kompetitor yang benar-benar unggul — semuanya punya pola sama: **skala developer kecil, model bisnis agresif, dan disclosure copy-paste**. Ini justru peluang nyata. Rekomendasi saya:

### Perbaiki titik sakit yang sudah terbukti dari ulasan nyata:
1. **Free tier yang wajar** — bukan "2 hari lalu wajib bayar". Model Cristaline Tech (20 simpan gratis + rewarded ads untuk tambahan) jauh lebih sehat dan terbukti tidak memicu amarah user.
2. **Google Play Billing resmi**, bukan "hubungi WA untuk panduan pembayaran manual" — ini pembunuh kepercayaan sekaligus risiko pelanggaran kebijakan Play.
3. **Auto-save yang benar-benar reliable** — keluhan #1 di ulasan adalah fitur andalan yang "katanya" otomatis tapi tidak jalan. Kemungkinan besar `AccessibilityService` mereka tidak menangani semua varian UI WhatsApp (dark mode, WhatsApp Business, tablet layout, dll) dengan baik.

### Strategi teknis — mulai dari yang risiko rendah dulu:
Daripada langsung pakai `AccessibilityService` (paling powerful tapi paling diawasi Google sekarang), saya sarankan MVP bertahap:
1. **Tahap 1 (risiko minim, approval Play Store mudah):** fitur **Share-intent** (user share chat/pesan ke app kamu → di-parse) + **Text-to-Contact converter** (paste teks → jadi VCF) + **scan dari screenshot pakai ML Kit OCR** (gratis, on-device, tidak butuh restricted permission). Ini semua tidak butuh izin sensitif sama sekali.
2. **Tahap 2 (opt-in, time-boxed):** scan dari Log Panggilan (`READ_CALL_LOG`), dipicu user, tidak berjalan di background.
3. **Tahap 3 (setelah ada traksi & siap urus compliance penuh):** baru pertimbangkan `AccessibilityService` untuk live-scanning otomatis — **wajib** ikuti kebijakan Play terbaru dari awal (deklarasi use case di Play Console, in-app disclosure jelas, consent eksplisit) supaya tidak kena suspend di kemudian hari. Alternatifnya, pertimbangkan `NotificationListenerService` (pendekatan Cristaline Tech) yang sedikit lebih ringan.
4. **Companion Chrome extension** untuk WhatsApp Web bisa jadi pembeda (banyak yang minta ini), tapi ingat ini area abu-abu terhadap ToS WhatsApp sendiri, bukan cuma kebijakan Play.

### Diferensiasi non-teknis:
- Support pelanggan yang benar-benar responsif, bukan template defensif ke ulasan negatif.
- Harga transparan di awal (bukan "hubungi kami dulu").
- Konsistensi antara Privacy Policy dan Data Safety label di Play Store.

---

## 7. Sumber

- [Autosave Contacts - Google Play](https://play.google.com/store/apps/details?id=com.growyourwealth.autosavewhatsappnumbers)
- [autosavecontacts.com](https://autosavecontacts.com/)
- [Autosave Contacts Privacy Policy](https://autosavecontacts.com/privacy-policy/)
- [AutoSave Contact by SMM - Google Play](https://play.google.com/store/apps/details?id=com.smm.autosave)
- [WA Auto Contact Saver - Google Play](https://play.google.com/store/apps/details?id=com.mafkingz.waleadsaver)
- [Autosave Contacts Chrome Extension](https://chromewebstore.google.com/detail/autosave-contacts-bulk-wh/bechkfacpndgedffahfcmglidacdgcek)
- [Google Play: Use of the AccessibilityService API](https://support.google.com/googleplay/android-developer/answer/10964491?hl=en)
- [Google Play Accessibility Services Policy Update 2026](https://myappmonitor.com/blog/google-play-accessibility-services-policy-update)
- [ML Kit Text Recognition - Google Developers](https://developers.google.com/ml-kit/vision/text-recognition/v2/android)
- [EazyBe](https://eazybe.com/)
- GitHub: TextSnap-Contacts-Extractor, whatsapp-bulk-contact-saver, whatsapp-contact-exporter, WhatsApp-Group-Exporter, WhatsApp-Contact-Extractor, wacontactsaver
