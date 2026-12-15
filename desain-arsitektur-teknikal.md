# Desain Arsitektur & Blueprint Teknikal
## Working title: "SmartSave Contacts" (ganti sesuai selera — ini cuma placeholder)

Berdasarkan: [riset-analisa-autosave-contacts.md](riset-analisa-autosave-contacts.md)
Tanggal: 21 Juli 2026

---

## Status Implementasi (update 21 Juli 2026)

**Phase 0 sudah dibangun dan diverifikasi jalan nyata di emulator Android** (bukan cuma desain di atas kertas). Kode ada di folder [`SmartSaveContacts/`](SmartSaveContacts) — project Gradle multi-modul (Kotlin, Jetpack Compose, Hilt, Room, ML Kit, libphonenumber) yang bisa langsung dibuka di Android Studio.

Yang sudah terverifikasi jalan (via `./gradlew assembleDebug` + install & klik langsung di emulator, bukan cuma compile):
- Paste teks → deteksi nomor otomatis (libphonenumber, bukan regex naif) → masuk antrian review
- Review screen reaktif (Room + Flow), pilih kontak, lihat status dedup
- **Simpan Langsung ke Kontak** — runtime permission flow lengkap, dan kontaknya benar-benar tertulis ke Contacts Provider Android (diverifikasi via query langsung)
- **Export VCF** — FileProvider + share sheet Android native, terbukti jalan
- 16 unit test lolos (algoritma deteksi nomor, dedup, generator VCF)

**Update kedua (21 Juli 2026, sesi lanjutan) — Phase 1 + fitur diferensiasi juga sudah dibangun & diuji langsung:**

- **Scan Log Panggilan** (Phase 1) — terverifikasi jalan, termasuk permission flow. Ditemukan & diperbaiki 1 bug nyata: query `CallLog.Calls` dengan klausa `LIMIT` di parameter `sortOrder` ditolak provider ("Invalid token LIMIT") — Android memvalidasi sortOrder sebagai kolom saja, bukan SQL bebas. Diperbaiki dengan membatasi jumlah hasil di kode Kotlin, bukan di query.
- **Notification Capture** (Phase 1) — layar disclosure, deteksi status AKTIF/BELUM AKTIF, dan integrasi Settings Android semua terverifikasi jalan (service muncul di sistem, bisa di-toggle, ter-bind tanpa crash). **Catatan jujur**: penangkapan notifikasi WhatsApp yang sesungguhnya TIDAK bisa diverifikasi end-to-end karena WhatsApp tidak terpasang di emulator uji coba — tapi pipeline ekstraksinya sama persis dengan yang sudah terbukti jalan di OCR/Paste/CallLog.
- **QR Code kartu kontak** — terverifikasi jalan, ZXing generate QR valid dari vCard.
- **AI auto-tagging** — terverifikasi jalan dengan rule-based classifier (LEAD/CUSTOMER/PERSONAL/UNKNOWN berdasarkan kata kunci). **Catatan desain**: sengaja BUKAN pakai Gemini Nano/ML Kit GenAI karena API itu masih beta dan butuh hardware AICore yang tidak bisa diverifikasi di emulator — lebih jujur ship heuristik yang benar-benar teruji daripada "AI" yang tidak bisa dicek jalan atau tidak. Arsitektur sudah disiapkan supaya gampang diganti ke Gemini Nano nanti.
- **Sync Google Sheets** — kode lengkap (AuthorizationClient + REST API langsung, bukan library berat), UI terverifikasi tidak crash, dan proses otorisasi terbukti memicu alur Sign-In Google asli dengan benar. **Belum bisa diverifikasi end-to-end** karena butuh OAuth Client asli di Google Cloud Console (setup manual, tidak bisa diotomatisasi) — ini satu-satunya fitur yang statusnya "kode siap, tapi belum ada bukti jalan penuh".

**Total bug nyata yang ditemukan & diperbaiki selama semua sesi testing: 2** (permission check hilang di dedup, dan LIMIT di sortOrder). Keduanya lolos dari unit test karena letak bug-nya di titik sambungan antar komponen atau interaksi dengan sistem Android nyata — baru ketahuan saat diklik beneran di emulator.

**Update ketiga (21 Juli 2026) — Phase 2 "Live Chat-List Scan" (fitur andalan sesungguhnya) sudah dibangun & diuji:**

User mengklarifikasi bahwa kebutuhan intinya BUKAN capture satu-per-satu (Phase 0/1), melainkan persis perilaku kompetitor: scroll daftar chat WhatsApp → semua nomor belum tersimpan langsung ke-capture, bisa ratusan sekaligus. Ini butuh `AccessibilityService` (Phase 2), bukan cuma perluasan Phase 0/1.

Yang dibangun:
- `WhatsAppAccessibilityService` — filter paket `com.whatsapp`/`com.whatsapp.w4b`, baca seluruh teks node yang tampil (termasuk judul chat = nomor mentah kalau belum tersimpan), dengan debounce 700ms + diff-cache hash (persis algoritma di bagian 3.3 di bawah) supaya tidak boros baterai/CPU.
- Layar disclosure wajib (`AccessibilityCaptureScreen`) sebelum redirect ke Settings — jelaskan apa yang dibaca, status AKTIF/BELUM AKTIF, tombol kill-switch.
- Notifikasi transparansi permanen selama service aktif ("SmartSave sedang memindai WhatsApp").
- Confidence scoring: nomor yang muncul sebagai judul chat WhatsApp dapat boost skor yang sama seperti judul notifikasi (sinyal kuat "belum tersimpan").

**Terverifikasi jalan di emulator** (mekanisme, karena WhatsApp tidak terpasang di emulator uji coba):
- Manifest + `accessibility_service_config.xml` dikenali Android dengan benar (muncul di Settings > Accessibility, deskripsi custom tampil)
- Service bisa diaktifkan/dimatikan lewat Settings, status AKTIF/BELUM AKTIF terdeteksi benar di app
- Tidak crash saat service connect
- Notifikasi transparansi terbukti tampil di notification shade (setelah 1 bug diperbaiki, lihat di bawah)

**1 bug lagi ditemukan & diperbaiki**: kode awal meminta izin `POST_NOTIFICATIONS` (Android 13+) DAN langsung membuka Settings di baris berikutnya secara bersamaan — akibatnya Activity Settings yang baru terbuka langsung menutup paksa dialog izin sebelum sempat dijawab, jadi izinnya nggak pernah benar-benar ke-grant meski terlihat seperti berhasil. Diperbaiki dengan menunggu hasil dialog izin dulu (via callback), baru pindah ke Settings setelah itu. **Total bug nyata sepanjang seluruh proyek: 3.**

**Belum bisa diverifikasi end-to-end**: pembacaan chat list WhatsApp yang sesungguhnya (nomor mentah sebagai judul chat) — perlu WhatsApp asli + benar-benar scroll chat list. Ini butuh HP fisik dengan WhatsApp terpasang (device fisik user terdeteksi tapi terkunci saat pengujian ini berlangsung).

Belum dikerjakan: Phase 3 (Chrome extension) — masih di tahap desain di dokumen ini.

## 0. Filosofi Desain

Semua kompetitor gagal di 3 hal yang sama (lihat riset sebelumnya): **auto-capture yang tidak reliable, model bisnis yang predatory (trial 2 hari), dan lupa compliance** (kena kebijakan Accessibility Play terbaru). Filosofi desain ini dibangun buat balik 3 kelemahan itu jadi keunggulan:

1. **Local-first & privacy-first** — semua parsing/deteksi jalan di perangkat (on-device), tidak ada server wajib.
2. **Progressive permission** — app tetap berguna penuh di level fitur dasar TANPA permission sensitif sama sekali. Makin banyak izin yang user kasih, makin canggih otomatisasinya. Ini beda total dari kompetitor yang langsung minta AccessibilityService di awal.
3. **Compliance-first, bukan compliance-later** — didesain dari hari pertama sesuai kebijakan Google Play Accessibility yang berlaku efektif 28 Jan 2026, supaya tidak kena suspend seperti yang kemungkinan sedang dialami kompetitor sekarang.
4. **Algoritma yang benar secara teknis** — pakai `libphonenumber` (library resmi Google), bukan regex naif. Ini kemungkinan besar alasan teknis kenapa kompetitor sering false-positive/false-negative di ulasan ("gabisa auto save").

---

## 1. Peta Fitur & Roadmap Bertahap

Didesain berlapis berdasarkan **tingkat risiko izin**, bukan cuma "fitur A dulu baru B" — supaya app bisa langsung rilis & dipakai di Phase 0 sambil Phase 2 (fitur paling sensitif) disiapkan compliance-nya dengan matang.

### 🟢 Phase 0 — "Zero-Permission Core" (MVP, rilis pertama)
Tidak butuh izin sensitif sama sekali → approval Play Store cepat, resiko ditolak/suspend nyaris nol.

| Fitur | Deskripsi |
|---|---|
| **Text-to-Contact** | Paste teks bebas (dari SMS/spreadsheet/chat) → sistem deteksi semua nomor valid → preview → simpan/export |
| **Share-in handler** | User share teks/gambar dari WhatsApp/app manapun via tombol "Share" Android → langsung diproses |
| **OCR dari galeri** | User pilih screenshot/gambar manual → ML Kit baca teks → deteksi nomor |
| **Kontak-ku (Share Card)** | Generate halaman/kartu kontak diri sendiri buat dibagikan biar orang lain gampang simpan nomor kita (fitur ini ada di kompetitor & disukai) |
| **Export VCF/CSV** | Standar, kompatibel Android & iOS |
| **Backup/restore lokal** | Simpan/pulihkan database kontak kandidat |

### 🟡 Phase 1 — "Opt-in Capture" (izin ringan, dipicu user)
| Fitur | Izin | Catatan |
|---|---|---|
| **Scan Log Panggilan** | `READ_CALL_LOG` | Time-boxed, hanya saat user tekan tombol "Scan Sekarang" |
| **Notification Capture** | `NotificationListenerService` | Baca notifikasi WA masuk (nama/nomor pengirim + preview) — lebih ringan dari Accessibility, dan sebenarnya **lebih akurat** untuk kasus spesifik ini karena WhatsApp menampilkan nomor mentah sebagai judul notifikasi kalau pengirim belum tersimpan |

### 🔴 Phase 2 — "Live Auto-Capture" (fitur andalan, risiko compliance tertinggi)
| Fitur | Izin | Catatan |
|---|---|---|
| **Live scan saat buka chat WA** | `AccessibilityService` | Fitur paling powerful — real-time deteksi begitu chat dibuka. **Wajib** full compliance flow (bagian 4) |
| **Smart overlay suggestion** | (turunan di atas) | Bubble kecil: "Nomor baru: 0812xxxx — Simpan?" |
| **Ekstraksi grup sekali ketuk** | (turunan di atas) | Scan semua member grup yang belum tersimpan |

### 🔵 Phase 3 — "Power User & Desktop"
| Fitur | Catatan |
|---|---|
| **Ekstensi Chrome (WhatsApp Web)** | Companion desktop, DOM-read di web.whatsapp.com — market minta ini (lihat riset), tapi tetap perlu disclaimer ToS WhatsApp |
| **Cloud sync opsional (E2E encrypted)** | Multi-device, betul-betul opt-in, default OFF |
| **CRM-lite: tag/label/reminder follow-up** | Diferensiasi dari sekadar "contact saver" tanpa jadi seberat EazyBe (yang notabene beda kelas pasar — B2B mahal) |

### Kenapa urutan ini menang lawan kompetitor
- Semua kompetitor riset kita langsung all-in ke AccessibilityService dari hari pertama → itu yang bikin mereka rapuh terhadap kebijakan baru Play. Kita menunda fitur itu ke Phase 2 dan membangunnya dengan compliance matang, sambil Phase 0-1 sudah menghasilkan user base & revenue duluan.
- Fitur "Kontak-ku (Share Card)" dan Text-to-Contact adalah fitur favorit di ulasan kompetitor tapi jarang jadi fokus utama — kita jadikan hero feature di MVP karena risikonya nol.

---

## 2. Arsitektur Sistem

```mermaid
flowchart TB
    subgraph Sumber["Sumber Capture (Capture Sources)"]
        A1["Text Paste / Share-in"]
        A2["OCR Gambar (ML Kit)"]
        A3["Call Log (opt-in)"]
        A4["NotificationListenerService"]
        A5["AccessibilityService (Phase 2)"]
        A6["Chrome Extension (Phase 3)"]
    end

    subgraph Core["Core Engine (on-device)"]
        B1["Candidate Extractor\n(regex net + context)"]
        B2["Number Normalizer\n(libphonenumber → E.164)"]
        B3["Dedup & Match Engine\n(vs Contacts Provider & local DB)"]
        B4["Confidence Scorer"]
    end

    subgraph Data["Data Layer"]
        C1[("Room DB\nContactCandidate")]
        C2[("DataStore\nSettings/Prefs")]
    end

    subgraph Output["Output"]
        D1["Review UI (Compose)"]
        D2["VCF/CSV Exporter"]
        D3["Direct-save ke\nAndroid Contacts Provider"]
    end

    A1 & A2 & A3 & A4 & A5 & A6 --> B1 --> B2 --> B3 --> B4 --> C1
    C1 --> D1 --> D2
    D1 --> D3
    C2 -.config.-> B1 & B3
```

### Tech Stack

| Layer | Pilihan | Alasan |
|---|---|---|
| Bahasa | Kotlin | Standar modern Android |
| UI | Jetpack Compose | Standar 2026, reactive, lebih cepat iterasi |
| Arsitektur | Clean Architecture + MVVM (ViewModel + StateFlow + sealed UiState) | Testable, scalable, standar industri saat ini |
| DI | Hilt | Integrasi resmi dengan WorkManager (`HiltWorkFactory`) |
| Local DB | Room | Offline-first, reactive via Flow |
| Preferences | DataStore | Ganti SharedPreferences lama |
| Background task | WorkManager (constraint-based: WiFi/charging utk sync opsional) | Hemat baterai |
| OCR | **ML Kit Text Recognition v2** (`play-services-mlkit-text-recognition`) | On-device, gratis, offline, sudah dipakai kompetitor — proven |
| Parsing nomor telepon | **`libphonenumber`** (port Android: `MichaelRocks/libphonenumber-android`) | Library resmi Google, dipakai Android framework sejak ICS. Jauh lebih akurat dari regex naif — validasi + normalisasi + deteksi tipe nomor per negara |
| Billing | **Google Play Billing Library 9.0+ dengan KTX/coroutines** | Wajib minimal v8 per 31 Agu 2026 — desain langsung pakai v9 biar tidak migrasi ulang |
| Kamera (opsional) | CameraX | Kalau mau fitur scan langsung dari kamera, bukan cuma galeri |

### Struktur Modul (disarankan, Gradle multi-module)
```
:app                              → entry point, navigation graph
:core:data                        → Room, DataStore, Repository impl
:core:domain                      → UseCases, model, interfaces (pure Kotlin)
:core:ui                          → Compose design system bersama
:core:number-engine                → wrapper libphonenumber + candidate extractor (reusable, unit-testable berat)
:feature:capture-manual           → Phase 0 (paste/share/OCR)
:feature:capture-notification     → Phase 1
:feature:capture-accessibility    → Phase 2 (diisolasi modul sendiri — gampang di-strip kalau kena masalah policy tanpa bongkar app)
:feature:export                   → VCF/CSV/direct-save
:feature:billing                  → Play Billing wrapper
```
Alasan `:feature:capture-accessibility` dipisah modul sendiri: **kalau suatu saat Google mengetatkan lagi kebijakan atau app kena flag**, kita bisa cabut/nonaktifkan modul ini lewat feature flag tanpa merusak Phase 0-1 yang jadi fondasi (jadi build lain tanpa Accessibility bisa dirilis darurat).

---

## 3. Algoritma Inti

### 3.1 Deteksi & Normalisasi Nomor Telepon
Ini jantung dari seluruh app — kualitas algoritma ini yang membedakan "auto-save beneran jalan" vs keluhan #1 kompetitor ("gabisa buat save otomatis aneh").

```
FUNGSI extractPhoneNumbers(teksMentah: String, negaraDefault: String): List<ContactCandidate>

  1. CARI kandidat kasar dengan regex lebar (jaring lebar, sengaja over-inclusive):
     pola = /[\+]?[\d][\d\-\s\(\)\.]{6,17}[\d]/
     → tangkap semua "kelihatan seperti nomor", termasuk yang nanti ternyata bukan

  2. UNTUK SETIAP kandidat:
     a. bersihkan whitespace berlebih
     b. coba PhoneNumberUtil.parse(kandidat, negaraDefault)
        - negaraDefault diambil dari TelephonyManager.getSimCountryIso(),
          fallback ke "ID" (Indonesia) kalau tidak terdeteksi
     c. JIKA parse gagal (NumberParseException) → buang kandidat, lanjut
     d. JIKA parse berhasil:
        - isValid = PhoneNumberUtil.isValidNumber(parsed)
        - isPossible = PhoneNumberUtil.isPossibleNumber(parsed)
        - tipe = PhoneNumberUtil.getNumberType(parsed)  // MOBILE, FIXED_LINE, dll
        - e164 = PhoneNumberUtil.format(parsed, E164)

  3. SKOR KEPERCAYAAN (confidence score, 0-100):
     - isValid=true             → +60
     - isPossible tapi !isValid → +25 (tetap ditampilkan tapi ditandai "periksa dulu")
     - tipe == MOBILE            → +20 (lebih relevan utk WA/lead)
     - konteks sumber == WhatsApp notification title → +20
       (WA taruh nomor mentah sbg judul notif HANYA kalau kontak belum tersimpan
       → sinyal kuat ini memang "nomor belum tersimpan" yang dicari user)
     - muncul berulang di >1 sumber dalam sesi sama → +10

  4. FILTER hasil dengan confidence < ambang (default 50), sisanya masuk antrian review

  RETURN daftar ContactCandidate { rawText, e164, tipe, confidence, sumber, konteksNamaTerdekat }
```

**Kenapa ini lebih baik dari kompetitor**: regex naif kompetitor kemungkinan salah tangkap nomor invoice, kode OTP, tanggal (`12-08-2026`), atau harga sebagai "nomor telepon" — dan sebaliknya, gagal menangkap nomor dengan format penulisan tidak umum (`+62 812-3456-7890` vs `0812.3456.7890` vs `62812xxxxxxx`). `libphonenumber` menangani SEMUA varian format itu karena dia parse berdasarkan metadata resmi per-negara, bukan pattern matching buta.

### 3.2 Deduplikasi & Matching
```
FUNGSI dedupeAndMatch(kandidat: ContactCandidate, kontakExisting: List<Contact>): MatchResult

  1. normalisasi kandidat.e164 (sudah E.164 dari langkah 3.1)
  2. UNTUK SETIAP kontak existing:
       normalisasi juga ke E.164 (kontak lama mungkin tersimpan format berantakan)
       JIKA sama persis → MatchResult.EXACT_DUPLICATE (skip, atau tawarkan update nama)
  3. JIKA tidak ada exact match:
       cek fuzzy: bandingkan 8-9 digit terakhir (national significant number)
       → tangani kasus nomor lama tersimpan tanpa kode negara
       JIKA cocok → MatchResult.LIKELY_DUPLICATE (tampilkan ke user utk konfirmasi, jangan auto-skip)
  4. JIKA tidak ada match sama sekali → MatchResult.NEW

  RETURN MatchResult
```

### 3.3 Live-Scan via AccessibilityService (dengan throttling — kunci hemat baterai)
Ini bagian paling rawan kalau salah desain — baterai boros & lag adalah keluhan umum app kategori ini.

```
KONFIGURASI AccessibilityServiceInfo:
  packageNames = ["com.whatsapp", "com.whatsapp.w4b"]   // filter di level OS, jangan proses app lain sama sekali
  eventTypes = TYPE_WINDOW_CONTENT_CHANGED | TYPE_WINDOW_STATE_CHANGED
  notificationTimeout = 400ms   // OS-level debounce bawaan

ON accessibilityEvent(event):
  1. debounce tambahan di app-level (coroutine, 600-800ms after last burst)
     → skip semua event yang masuk beruntun, proses cuma yang terakhir setelah "hening"
  2. root = getRootInActiveWindow()
  3. JIKA root null ATAU package bukan target → return

  4. traversal (BFS terbatas depth, skip subtree keyboard/suggestion bar by viewId):
       teksGabungan = kumpulkan getText() dari node yang relevan
       (batasi jumlah node per traversal, mis. max 500 node, utk cegah ANR di grup besar)

  5. hitung hash(teksGabungan)
     JIKA hash == hashScreenSebelumnya (utk conversation/window id yang sama)
       → SKIP proses (layar tidak berubah secara substansial — scroll kecil/kursor kedip dll)
     LAINNYA → lanjut proses & simpan hash baru

  6. jalankan extractPhoneNumbers() (algoritma 3.1) atas teksGabungan
  7. ambil nama kontak dari node judul chat (top app bar) sbg suggestedName
  8. kirim hasil ke dedupeAndMatch() (algoritma 3.2)
  9. JIKA ada kandidat baru → tampilkan overlay/notifikasi ringan (bukan popup mengganggu)

  10. WAJIB: recycle() node info yang tidak dipakai lagi (cegah memory leak)
```

**Diff-cache di langkah 5 ini yang paling sering dilewatkan kompetitor** — tanpa itu, service akan re-parse seluruh tree berkali-kali per detik saat user scroll, ini penyebab utama app "berat"/boros baterai dan kemungkinan alasan teknis di balik keluhan "auto-save aneh" (event storm bikin proses race/kacau).

### 3.4 Pipeline OCR (Gambar/Screenshot)
```
FUNGSI processImage(gambar: Bitmap): List<ContactCandidate>
  1. JIKA sisi terpanjang gambar > 2000px → downscale (jaga rasio) — cukup utk akurasi ML Kit, lebih cepat
  2. InputImage.fromBitmap(gambar) → TextRecognizer.process()
  3. UNTUK SETIAP TextBlock hasil:
       jalankan extractPhoneNumbers() atas block.text (algoritma 3.1)
       cari TextBlock/Line TERDEKAT secara posisi (bounding box) yang BUKAN angka
         → jadikan suggestedName (heuristik: teks di baris tepat sebelum/sesudah nomor)
  4. RETURN gabungan semua kandidat dari seluruh block
```

### 3.5 Notification Listener Parsing
```
ON onNotificationPosted(sbn):
  1. JIKA sbn.packageName tidak termasuk target → return
  2. judul = extras[EXTRA_TITLE]
  3. isiPesan = extras[EXTRA_TEXT] ?: extras[EXTRA_BIG_TEXT]

  4. kandidatDariJudul = extractPhoneNumbers(judul, negaraDefault)
     // WA taruh NOMOR MENTAH sbg judul kalau kontak belum tersimpan → sinyal paling kuat
     JIKA ada hasil → tandai confidence +20 tambahan (lihat 3.1 poin 3)

  5. kandidatDariIsi = extractPhoneNumbers(isiPesan, negaraDefault)
     // jaga-jaga ada nomor lain disebut di dalam isi pesan (mis. orang share nomor org lain)

  6. cek dedup terhadap numberSudahDiproses (session cache) → cegah notifikasi berulang
     utk chat yang sama dalam window waktu pendek

  7. gabungkan & kirim ke dedupeAndMatch()
```

### 3.6 Ekspor & Simpan Kontak
```
FUNGSI exportContacts(daftar: List<ContactCandidate>, mode: ExportMode):
  JIKA mode == VCF:
     generate vCard 3.0 per kontak (kompatibel Android & iOS)
     nama = suggestedName ?: (prefix custom, mis. "Lead-" + 4 digit terakhir nomor)
  JIKA mode == CSV:
     generate baris CSV (kompatibel Excel/Google Sheets)
  JIKA mode == DIRECT_SAVE:
     // fitur pembeda vs kompetitor: kompetitor cuma bikin file yang HARUS diimpor manual
     // kita bisa langsung tulis ke Contacts Provider on-device
     batch ContentProviderOperation ke ContactsContract.RawContacts + Data table
     → satu tap, tanpa perlu proses "export lalu import" 2 langkah
```

---

## 4. Desain Compliance-First (mengacu kebijakan Play Accessibility 2026)

Ini yang paling sering diremehkan kompetitor dan sekarang jadi risiko eksistensial mereka.

1. **In-app disclosure screen WAJIB** sebelum redirect ke Settings > Accessibility — jelaskan dalam bahasa awam: fitur apa yang aktif, data apa yang dibaca, kenapa dibutuhkan, dan bahwa itu bisa dimatikan kapan saja. Screen ini muncul SEBELUM dialog sistem, bukan sesudah.
2. **Affirmative consent** — bukan cuma "OK" pasif, tapi checkbox/toggle eksplisit "Saya paham dan setuju".
3. **Play Console declaration** — isi form Accessibility Usage dengan use case spesifik ("mendeteksi nomor telepon di layar aplikasi pesan, atas permintaan aktif pengguna").
4. **Indikator transparansi saat aktif** — persistent notification kecil "SmartSave sedang memindai WhatsApp — Ketuk utk matikan" selama service aktif. Ini bukan cuma buat compliance, tapi juga membangun trust (kompetitor tidak ada yang transparan begini).
5. **Kill switch mudah dijangkau** — satu tap dari notifikasi atau widget, tidak perlu masuk Settings Android yang berbelit.
6. **Modul terisolasi** (lihat struktur modul di bagian 2) — supaya kalau kebijakan berubah lagi, fitur ini bisa dicabut cepat tanpa app mati total.
7. **Konsistensi Data Safety label ↔ Privacy Policy** — masalah yang saya temukan di app kompetitor (labelnya bilang "no data collected" tapi privacy policy bilang sebaliknya). Pastikan dua dokumen ini selalu sinkron.

---

## 5. Skema Data (Room Entities, ringkas)

```kotlin
@Entity
data class ContactCandidate(
    @PrimaryKey val id: String,          // UUID
    val rawText: String,
    val e164: String,
    val nationalNumber: String,
    val numberType: String,              // MOBILE / FIXED_LINE / dst
    val suggestedName: String?,
    val source: CaptureSource,           // MANUAL, OCR, CALL_LOG, NOTIFICATION, ACCESSIBILITY, CHROME_EXT
    val confidenceScore: Int,
    val matchStatus: MatchStatus,        // NEW, LIKELY_DUPLICATE, EXACT_DUPLICATE
    val capturedAt: Long,
    val status: CandidateStatus          // PENDING, SAVED, DISMISSED, EXPORTED
)

enum class CaptureSource { MANUAL, SHARE_INTENT, OCR, CALL_LOG, NOTIFICATION, ACCESSIBILITY, CHROME_EXT }
```

Preferences (DataStore) menyimpan: status masing-masing capture source (on/off), negara default, prefix nama custom, ambang confidence minimum, kuota pemakaian bulan berjalan.

---

## 6. Desain Monetisasi

Berdasarkan pelajaran langsung dari riset (trial 2 hari = pembunuh reputasi #1):

| Tingkat | Yang didapat |
|---|---|
| **Gratis** | Semua fitur Phase 0 (unlimited) + kuota wajar utk Phase 1-2 (mis. 30 kontak/bulan), bisa nambah kuota dengan nonton rewarded ad (opsional, seperti model kompetitor yang ratingnya lebih sehat) |
| **Premium (bulanan/tahunan)** | Kuota unlimited semua source, direct-save ke Contacts, cloud sync (Phase 3), CRM-lite |

- **Pakai Google Play Billing Library 9 + KTX resmi** — bukan "transfer manual via WhatsApp" seperti kompetitor (itu berisiko kena kebijakan Play soal digital goods & bikin app terlihat kurang kredibel).
- Tanpa lifetime one-time-purchase dulu di versi awal (beban maintenance jangka panjang tanpa recurring revenue) — bisa dievaluasi ulang setelah traksi jelas.

---

## 7. Roadmap Ringkas & Estimasi Effort

| Phase | Fokus | Estimasi (1 dev, part-time) |
|---|---|---|
| 0 | MVP zero-permission (text/share/OCR/export) | 3-5 minggu |
| 1 | Call log + Notification listener | 2-3 minggu |
| 2 | AccessibilityService + compliance flow lengkap | 4-6 minggu (termasuk testing lintas UI WA/WA Business/dark mode) |
| 3 | Chrome extension + cloud sync opsional | 4+ minggu |

---

## 8. Risk Register

| Risiko | Dampak | Mitigasi |
|---|---|---|
| Kebijakan Play Accessibility berubah lagi | App/fitur di-takedown | Modul terisolasi (bag. 2), Phase 0-1 tetap jalan tanpa Accessibility |
| WhatsApp update UI (accessibility tree berubah) | Live-scan berhenti akurat | Diff-cache + versioning selector, monitoring crash/anomaly report |
| Baterai boros → uninstall | Rating jelek (seperti kompetitor) | Throttle + diff-cache wajib (algoritma 3.3), bukan opsional |
| False positive nomor (OTP, invoice, dsb) | User tidak percaya fitur | Confidence scoring + review UI sebelum simpan (bukan auto-save tanpa konfirmasi di awal) |
| ToS WhatsApp soal automation | Risiko akun WA user (bukan app kita) kena flag WhatsApp jika terlalu agresif | Batasi ke "membaca", bukan mengirim/automasi pesan (beda dari BulkSendly-style app yang lebih berisiko) |

---

## Langkah Selanjutnya (opsional)
Dokumen ini adalah blueprint — belum ada kode. Kalau mau lanjut, opsi berikutnya biasanya:
1. Scaffold project Android (struktur modul + dependency di atas)
2. Bangun Phase 0 dulu sebagai working prototype
3. Desain UI/UX (wireframe) buat review flow & disclosure screen
