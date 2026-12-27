# Kebijakan Privasi â€” SlabYard

**Tanggal Efektif:** 2026-04-01  
**Pengembang:** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**Alamat Terdaftar:** 89 Queens Head Road, Birmingham, UK

SlabYard (`com.northfield.slabyard`) dirancang sebagai kalkulator volume beton, jadwal tulangan, dan penawaran penuangan yang mengutamakan offline. Kami meminimalkan pengumpulan data dan tidak menyertakan SDK iklan pihak ketiga atau pelacak analitik.

## 1. Penyimpanan Lokal di Perangkat
- Lokasi kerja, perhitungan pelat/pondasi, preset ready-mix pemasok, dan pengaturan kop surat penawaran perusahaan disimpan secara lokal di perangkat Anda menggunakan Android Room dan Jetpack DataStore.
- Kalkulator inti, grid tulangan, ekspor CSV/JSON/PDF, widget layar beranda Glance, dan notifikasi Timer Penuangan berfungsi dengan koneksi internet nol dan tanpa pembuatan akun wajib.

## 2. Sinkronisasi Awan Opsional & Autentikasi
- Jika Anda secara eksplisit memilih **Masuk dengan Google** di *Sink & Pro*, SlabYard menggunakan Android Credential Manager dan Firebase Authentication (`fleet-02-maani`, tenant `slab-yard-te4h5`) semata-mata untuk mengautentikasi akun kontraktor Anda.
- Saat Anda mengetuk **Push Backup** atau **Pull Backup**, buku besar proyek dan preset pemasok Anda disinkronkan ke database Cloud Firestore bernama (`slab-yard`) yang dicakup ke ID pengguna yang diautentikasi (`users/{uid}/projects`).

## 3. Takeoff Foto-ke-Penuangan AI Opsional
- Ketika pengguna Pro memanggil **Scan Sketch Photo** melalui Android Photo Picker, gambar yang dipilih dikirim melalui Firebase AI Logic (`gemini-2.5-flash`) secara eksklusif untuk mengekstrak dimensi beton, jarak tulangan, dan harga ready-mix ke papan klip lapangan yang dapat diedit.
- SlabYard meminta izin foto latar belakang nol (`READ_MEDIA_IMAGES` tidak diminta; hanya akses URI Pemilih Foto sistem untuk satu foto yang Anda pilih).

## 4. Penagihan Google Play
- Peningkatan Pro opsional (`slabyard_pro_monthly`, `slabyard_pro_yearly`, `slabyard_pro_lifetime`) diproses secara eksklusif oleh Google Play Billing Library. Northfield Software LTD tidak pernah menerima atau menyimpan detail kartu pembayaran Anda.

## 5. Pemberitahuan
- Izin pemberitahuan (`POST_NOTIFICATIONS`) diminta hanya ketika Anda memulai Timer Jadwal Penuangan opsional untuk memperingatkan Anda selama pengiriman beton dan jendela waktu pengerasan.

## 6. Penghapusan Data & Kontak
- Anda dapat keluar atau menghapus entri pekerjaan di dalam aplikasi kapan saja. Untuk meminta penghapusan catatan proyek yang disinkronkan di awan opsional, email `maanindersinghsidhu@gmail.com` dengan email akun Anda.
