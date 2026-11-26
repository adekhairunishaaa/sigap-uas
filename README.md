# Sigap — Kesiapsiagaan Bencana

**Sigap: Aplikasi Kesiapsiagaan Bencana dengan Inventaris Tas Siaga, Pemantauan Gempa BMKG, dan SOS Berbasis Lokasi pada Platform Android**

Proyek UAS Mobile Programming (Kotlin, XML + Material 3, MVVM, Firebase).

## Fitur
| Fitur | Keterangan |
|---|---|
| Tas Siaga (CRUD) | Data perlengkapan: nama, kategori, jumlah, satuan, kedaluwarsa, lokasi simpan, catatan (7 atribut) |
| Skor Kesiapan | Persentase 5 kategori inti (air/makanan, obat, daya, dokumen, pakaian) yang sudah terpenuhi |
| Cari / Filter / Urut | SearchView + filter kategori + urut kedaluwarsa terdekat; ada pesan "tidak ditemukan" |
| Gempa BMKG | Retrofit ke data.bmkg.go.id (gempa dirasakan & M5.0+), pull-to-refresh, buka lokasi di peta |
| SOS | Kirim lokasi GPS ke kontak darurat (SMS / WhatsApp via share), nomor darurat 1 ketukan |
| Kontak darurat (CRUD) | Tambah/edit/hapus dengan validasi nomor |
| Sensor | Akselerometer: guncangan kuat memicu pertanyaan "Apakah Anda aman?" |
| Pengingat | WorkManager harian: kedaluwarsa <= 30 hari + cek tas siaga tiap 3 bulan |
| Mode gelap | Sistem / terang / gelap |

## Arsitektur
MVVM sederhana: `Fragment/Activity` -> `ViewModel` (LiveData + `UiState`) -> `Repository` -> Firebase / Retrofit.
Data Firestore: `users/{uid}/supplies/{id}` dan `users/{uid}/contacts/{id}`. Firestore menyimpan cache offline otomatis,
sehingga data tetap bisa dibaca dan ditulis saat tanpa internet.

```
app/src/main/java/com/sigap/app
├── MainActivity.kt          # NavHost + BottomNavigationView
├── SigapApp.kt              # tema + channel notifikasi
├── data/{model,remote,repo} # entitas, Retrofit BMKG, repository Firebase
├── ui/{auth,supply,quake,sos,profile}
└── util                     # UiState, validator, tanggal, ReminderWorker
```

## Setup (WAJIB, ±15 menit)
1. **Android Studio** (Koala atau lebih baru) -> *Open* folder ini -> tunggu Gradle sync.
   (Android Studio membuat `gradlew` otomatis. Jika diminta, setujui pembuatan Gradle wrapper.)
2. **Firebase**: buka <https://console.firebase.google.com> -> *Add project*.
   - *Add app* -> Android, package name **`com.sigap.app`** -> unduh `google-services.json` -> taruh di folder **`app/`**.
   - *Build -> Authentication -> Get started -> Email/Password -> Enable*.
   - *Build -> Firestore Database -> Create database* (mode production), lalu tab **Rules** -> tempel isi `firestore.rules` -> *Publish*.
   - Untuk APK rilis, tambahkan juga **SHA-1** tanda tangan Anda di *Project settings -> Your apps* (tidak wajib untuk Email/Password).
3. Jalankan di emulator/HP (minSdk 26 = Android 8.0).

> `google-services.json` dan keystore sudah di `.gitignore`. Jangan di-commit.

## Build APK bertanda tangan
```bash
keytool -genkey -v -keystore sigap-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias sigap
```
Buat `keystore.properties` di root proyek (tidak di-commit):
```
storeFile=sigap-release.jks
storePassword=...
keyAlias=sigap
keyPassword=...
```
Lalu **Build -> Generate Signed App Bundle / APK** (atau `./gradlew assembleRelease`).
Hasil: `app/build/outputs/apk/release/app-release.apk`. **Simpan keystore di tempat aman** (hilang = tidak bisa update di Play Store).

## Distribusi (link download)
**Opsi A: GitHub Releases otomatis** (workflow sudah disediakan di `.github/workflows/release.yml`)
1. Di repo GitHub: *Settings -> Secrets and variables -> Actions* tambahkan:
   `GOOGLE_SERVICES_JSON` (isi `base64 -w0 app/google-services.json`), `KEYSTORE_BASE64` (`base64 -w0 sigap-release.jks`),
   `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
2. `git tag v1.0.0 && git push origin v1.0.0` -> APK muncul di tab **Releases**.

**Opsi B: manual** -> GitHub -> *Releases -> Draft a new release* -> unggah `app-release.apk`.

## Catatan Play Store
- Wajib `targetSdk` terbaru yang disyaratkan Google saat Anda rilis (sekarang 35; naikkan jika diminta).
- Gunakan format **AAB** (`bundleRelease`) dan aktifkan Play App Signing.
- Siapkan kebijakan privasi (aplikasi memakai lokasi, email, notifikasi) dan ikon/screenshot.
- Data info gempa bersumber dari BMKG; cantumkan atribusi dan jangan klaim sebagai aplikasi resmi.
