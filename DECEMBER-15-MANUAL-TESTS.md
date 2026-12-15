# 15 Aralık 2026 — Manuel Test Listesi (2–3 saatlik oturum)

Kapsam: 15 Aralık 2026'da `main`'e giren **tüm** değişiklikler. Bu liste, daha önce
ayrı ayrı hazırladığınız A–E testlerinin **tamamını** ve bu sohbette eklenen
canlı-diyalog / process-death resume testlerini tek bir akışta birleştirir;
ayrıca o günün listede olmayan üç değişikliğini de ekler (özel yazı tipi
düzeltmeleri, viewer placeholder düzeltmesi, kasa parola yapıştırma + incognito IME).
Bölüm numaraları test sırasını değil, konu gruplamasını gösterir; süre bütçesi
için aşağıdaki tabloya bakın.

> Bu dosyadaki bölümler 1–6 = sizin A–E testleriniz (isimleri korundu).
> Bölüm 7–8 = bu sohbedeki değişiklikler (canlı re-attach + resume).
> Bölüm 9–11 = 15 Aralık'ta giren ama listenizde olmayan değişiklikler.

| Bölüm | Konu | Süre |
|---|---|---|
| 0 | Hazırlık + hızlı smoke | 15 dk |
| 1 | Boş klasör temizliği (Test A) | 15 dk |
| 2 | Kasa şifreleme/çözme + boş şifreli albüm (Test B) | 15 dk |
| 3 | Çakışmada üzerine yazma + cross-volume (Test C) | 20 dk |
| 4 | Editör "wt" truncate + dışa aktarma (Test D) | 15 dk |
| 5 | CLI bridge / harici sync bütünlüğü (Test E) | 15 dk |
| 6 | Canlı ilerleme diyaloğu re-attach | 25 dk |
| 7 | Process-death sonrası resume (COPY/MOVE/DELETE) | 25 dk |
| 8 | Kasa parolası yapıştırma + incognito IME | 10 dk |
| 9 | Viewer placeholder düzeltmesi | 10 dk |
| 10 | Özel yazı tipi düzeltmeleri | 10 dk |
| 11 | Genel regresyon smoke | 10 dk |
| | **Toplam** | **≈3 saat** |

Zamanınız kısıtlıysa önce **0 + 1 + 6 + 7** bölümlerini yapın; bunlar veri
kaybı riski taşıyan değişikliklerdir.

---

## 0. Hazırlık ve hızlı smoke (15 dk)

### Hazırlık

- [ ] Test APK'sının 15 Aralık commit'lerini içerdiğini doğrulayın
      (`d48ae430f` ve sonrası; Ayarlar → Uygulama hakkında sürüm bilgisi).
- [ ] Bir kez kullanılacak test klasörlerini oluşturun (dosya yöneticisiyle):
  `Pictures/TestKarisik`, `Pictures/TestSadeceMedya`, `Pictures/AlbümA`,
  `Pictures/AlbümB`. Büyük dosyalar için en az bir adet 50–100 MB'lık video
  kopyası ayırın (Bölüm 6–7 hızı için).
- [ ] Kasada `TestKasaAlbümü` adında özel albüm oluşturun.
- [ ] Varsa SD kart / USB disk bağlayın (Bölüm 3 ve 5 için; yoksa o adımları atlayın).
- [ ] Bilgisayarda `adb` hazırsa force-stop komutu:
  `adb shell am force-stop com.calypso.gallery`
  (Alternatif: Ayarlar → Uygulamalar → Calypso Gallery → Zorla durdur.)

### Hızlı smoke (her değişiklikten sonra 3 dakika)

- [ ] Uygulama normal açılıyor, galeri yükleniyor, fotoğraf/video görüntüleniyor.
- [ ] Geçen oturumdan kalma hayalet ilerleme diyaloğu / resume promptu yok.
- [ ] Döndürme (rotation) sorunsuz; ana ekran ve albüm ekranı gezilebiliyor.

---

## 1. Test A — "Boş klasörleri sil" ayarı ve karışık içerik koruması (15 dk)

Kaynak: `f80819d80`, `70ce940ec` (folder cleanup sertleştirmesi)

### 1.1 Karışık içerikli klasör korunmalı

- [ ] `Pictures/TestKarisik` içine şunlari koyun:
  - `1.jpg` (bir görsel)
  - `notlar.pdf` veya `belge.txt` (medya dışı dosya)
  - `AltKlasor/alt.txt` (alt klasör)
  - İsteğe bağlı: `.nomedia/koru.txt` alt klasörü
- [ ] Ayarlar → Dosya işlemleri → **Boş klasörleri sil = AÇIK** yapın.
- [ ] Uygulamada `TestKarisik` albümünden önce `1.jpg`'yi **Silin**
      (ayrıca bir turda Taşı / Kasaya Şifrele varyasyonlarını da deneyin).
- [ ] **Beklenen**: Albüm galeriden kalkmalı (medya kalmadı), fakat dosya
      yöneticisinde `TestKarisik` klasörü, `notlar.pdf`, `AltKlasor/alt.txt`
      ve `.nomedia/koru.txt` **eksiksiz yerinde durmalı**.

### 1.2 Sadece medya içeren klasör: ayar KAPALI

- [ ] `Pictures/TestSadeceMedya` içine yalnızca `2.jpg` koyun.
- [ ] **Boş klasörleri sil = KAPALI** yapın → ana ekranda albümü basılı tutup
      **Taşı** ile başka albüme taşıyın (veya Albümü Şifrele onayında kutuyu kapalı bırakın).
- [ ] **Beklenen**: `2.jpg` taşınmalı/şifrelenmeli, boş kalan `TestSadeceMedya`
      klasörü dosya yöneticisinde **silinmeden kalmalı**.

### 1.3 Sadece medya içeren klasör: ayar AÇIK

- [ ] Aynı testi **Boş klasörleri sil = AÇIK** ile tekrarlayın.
- [ ] **Beklenen**: `TestSadeceMedya` klasörü otomatik silinmeli.

### 1.4 Kök klasör koruması

- [ ] `Pictures` (ve `DCIM`) kökünün doğrudan içine tek bir görsel koyup silin.
- [ ] **Beklenen**: Boş klasörleri sil = AÇIK olsa bile `Pictures` / `DCIM`
      kök klasörü **asla silinmemeli**.

---

## 2. Test B — Kasa şifreleme / şifre çözme ve boş şifreli albüm temizliği (15 dk)

Kaynak: `70ce940ec` (folder crypto/decrypt temizliği)

- [ ] `TestKasaAlbümü` kasada oluşturulmuş olsun.
- [ ] 2 fotoğrafı kasaya şifreleyin (albüm oluşturma akışıyla).
- [ ] Albümün içine girip 2 fotoğrafı da seçerek **Şifresini Çöz (Decrypt)** yapın.
- [ ] **Beklenen**: Fotoğraflar hedef klasöre sağlam çözülmeli ve içi tamamen
      boşalan `TestKasaAlbümü` kasadan **otomatik kalkmalı**.
- [ ] Buna karşılık **varsayılan gizli albüm (Varsayılan / Default)** boşalsa
      bile kasada kalmaya devam etmeli — varsayılan albüme bir fotoğraf
      şifreleyip çözerek ayrıca doğrulayın.
- [ ] Ek kontrol: Albümü şifrelerken "boş kaynak klasörü sil" onay kutusunu
      **kapalı** bırakıp bir albüm şifreleyin → kaynak klasör kalmalı;
      **açık** bırakıp tekrarlayın → boş kaynak klasör silinmeli
      (1.2/1.3 ile tutarlı olmalı).

---

## 3. Test C — Çakışma üzerine yazma (CONFLICT_OVERWRITE) + cross-volume (20 dk)

Kaynak: `f80819d80`, `70ce940ec` (atomic staging + cross-volume)

### 3.1 Overwrite atomikliği

- [ ] `AlbümA/test.jpg` ve `AlbümB/test.jpg` olarak aynı isimli **iki farklı** fotoğraf hazırlayın.
- [ ] Ayarlarda çakışma modunu **Sor** (Standart veya Akıllı Diyalog) yapın.
- [ ] `AlbümA/test.jpg`'yi `AlbümB`'ye **Taşı** (veya kasadaki aynı isimli bir
      fotoğrafı `AlbümB`'ye Çöz) ve çakışma ekranında **Üzerine Yaz** seçin.
- [ ] **Beklenen**: İşlem takılmadan tamamlanmalı, `AlbümB/test.jpg` yeni
      görseli göstermeli ve klasörde **`.stage_*.tmp` uzantılı hiçbir geçici
      dosya kalmamalı**.
- [ ] Aynı akışı bir kez **Keep both (İkisini de sakla)** ve bir kez **Skip**
      ile tekrarlayın; hiçbirinde stage artığı kalmadığını kontrol edin.
- [ ] Şifreleme yönünü de deneyin: düz fotoğrafı, kasadaki aynı isimli
      `.bin`'in üzerine yazarak şifreleyin; sonuçta tek `.bin` kalmalı ve
      geri çözünce yeni görsel gelmeli.

### 3.2 Cross-volume taşıma (SD/USB varsa)

- [ ] Dahili depolamadan SD/USB'ye büyük bir videoyu **Taşı** yapın; ardından
      ters yönde **Kopyala** yapın.
- [ ] **Beklenen**: Her iki yönde de içerik birebir sağlam, kaynak kuralları
      doğru (move → kaynak silinir, copy → kaynak kalır), ücretli sonuçta
      hedef volume üzerinde `.stage_*` artığı yok, galeride her iki klasör de
      güncel görünüyor.
- [ ] Kasa harici volume'deyse ayrıca: kasadaki bir albümü kısmen dahili
      hedefe çözün; yarım `.bin` veya artık staging dosyası kalmadığını
      dosya yöneticisinden doğrulayın.

---

## 4. Test D — Editör kırpma/kaydetme ve dışa aktarma ("wt" truncate modu) (15 dk)

Kaynak: `2f9c414f2`, `70ce940ec` (backup/keyfile yazıcıları)

### 4.1 Editör

- [ ] Büyük boyutlu (ör. 3–5 MB) bir fotoğrafı başka bir uygulama üzerinden
      (`content://` URI ile) Calypso Düzenleyici'de açın, küçük bir alana
      **Kırp (Crop)** yapıp kaydedin. (Uygulama içinden düzenleyip kaydetmeyi de deneyin.)
- [ ] **Beklenen**: Kaydedilen dosyanın boyutu küçülmeli (eski 3–5 MB
      boyutunda kalmamalı), görsel sorunsuz açılmalı.
- [ ] Sağlayıcı "wt" modunu reddederse uygulama sessizce bozuk yazmak yerine
      **Farklı Kaydet (Save As)** penceresini açmalı.

### 4.2 Dışa aktarma üzerine yazma

- [ ] Ayarlar → **Favorileri dışa aktar**: dosya seçicide, mevcut daha uzun
      bir dosyanın üzerine yazmayı seçin.
- [ ] **Beklenen**: Dosyanın sonunda eski içerikten kalıntı kalmadan geçerli
      JSON oluşmalı.
- [ ] Kasa → **Keyfile oluştur**: aynı şekilde daha uzun mevcut dosyanın
      üzerine yazın → geçerli `.keyx` oluşmalı ve **keyfile doğrulaması geçmeli**.

---

## 5. Test E — Harici disk olmadan CLI bridge / manifest kopma koruması (15 dk)

Kaynak: `70ce940ec` (external sync integrity)

### 5.1 Kopuk manifest koruması

- [ ] Kasayı açıp **Dışarıdan kasaya eşitle (Sync)** özelliğinin hazırladığı
      `Calypso Gallery/CLI/<bridge_id>/` klasörüne dosya yöneticisiyle gidin.
- [ ] Klasörde gerçekte olmayan bir satır içeren `pending_sync` metin dosyası
      oluşturun (ör. `OrnekAlbum/eksik1234.bin`).
- [ ] Uygulama içinden **Kasayı Eşitle** çalıştırın.
- [ ] **Beklenen**: Uygulama çökmemeli ve `pending_sync` dosyasını silmemeli;
      **1 başarısız** raporlamalı ve `pending_sync` içindeki
      `OrnekAlbum/eksik1234.bin` satırı korunmuş olmalı.
- [ ] Test bitince oluşturduğunuz `pending_sync` dosyasını silin.

### 5.2 Normal sync sağlaması (harici disk/USB varsa)

- [ ] Kasayı harici volume'a eşitleyin (normal akış).
- [ ] **Beklenen**: Sync sorunsuz bitsin; bridge klasöründe `.sync_tmp_*`
      artığı kalmasın; kasayı kilitleyip tekrar açınca albüm/içerik tam görünsün.

---

## 6. Canlı ilerleme diyaloğu re-attach (25 dk)

Kaynak: `0393bbd1e` — kapatılamaz ilerleme diyaloğu, Activity ölse de süreç
yaşarken her açılışta yeniden belirmeli. Her alt maddede işlem olarak,
mümkünse sırayla **Taşı (büyük batch), Şifrele, Çöz, Sil** kullanın.

### 6.1 Home ile arka plana atma

- [ ] Büyük bir taşıma/silme başlatın → Home'a basıp başka uygulamaya gidin → geri dönün.
- [ ] **Beklenen**: Diyalog aynen duruyor, ilerleme kaldığı yüzdeyle sürüyor; çift diyalog yok.

### 6.2 Recents'ten kaydırıp tekrar açma (asıl senaryo)

- [ ] İşlem sürerken uygulamayı Son Uygulamalar'dan yukarı kaydırın, hemen
      launcher ikonundan geri açın.
- [ ] **Beklenen**: Yeni `MainActivity` üzerinde kapatılamaz diyalog
      **kaldığı yerden** (sıfırdan değil) görünmeli; Back ile kapanmamalı;
      işlem bitince diyalog kendiliğinden kapanıp doğru sonuç toast'ı gelmeli.

### 6.3 Kısayolla açılış

- [ ] Ana ekrana sabitlediğiniz bir albüm/dosya kısayolunuz olsun.
- [ ] İşlem sürerken kısayola tıklayın.
- [ ] **Beklenen**: Kısayol ekranında da diyalog belirmeli (kısayol ayrı bir
      giriş noktası değildir); işlem bitene kadar o ekrandan ikinci bir
      işlem başlatılamamalı; bitince kısayol albümü güncel içerikle görünmeli.

### 6.4 Ekran yeniden oluşumu

- [ ] İşlem sürerken otomatik gece/gündüz (uiMode) geçişi veya split-screen
      deneyin (cihaz destekliyorsa).
- [ ] **Beklenen**: Diyalog kaybolmamalı; yeni Activity'de aynı ilerlemeyle görünmeli.

### 6.5 Kasa kilidiyle çakışma

- [ ] Şifreleme/çözme sürerken ekranı kapatın (veya uygulamayı arka plana atıp
      otomatik kilit süresini bekleyin) → uygulamaya dönün.
- [ ] **Beklenen**: Önce VaultLock gelmeli; ilerleme diyaloğu kilit ekranının
      üzerinde **belirmemeli** ve dosya/albüm adı sızdırmamalı. Parolayı girip
      unlock edince diyalog kaldığı yerden görünmeli.

### 6.6 Bitiş temizliği

- [ ] Her işlemin sonunda diyalog **kendiliğinden** kapanmalı; bir sonraki
      açılışta hayalet diyalog çıkmamalı.
- [ ] İşlem sürerken ikinci bir taşıma/silme başlatmaya çalışmayın; zaten
      diyalog blokluyor. Diyalog kapandıktan sonra hemen yeni işlem
      başlatılabildiğini doğrulayın (kilit takılı kalmamalı).

---

## 7. Process-death sonrası resume: COPY / MOVE / DELETE (25 dk)

Kaynak: `0393bbd1e` (COPY/MOVE), `d48ae430f` (DELETE)

Yöntem: Büyük bir batch başlatın, işlem ortasında süreci gerçekten öldürün:
`adb shell am force-stop com.calypso.gallery` (veya Ayarlar → Zorla durdur).
Küçük batch'ler kill'den önce biter — çok sayıda büyük video kullanın ve
başladıktan hemen sonra öldürün. Her senaryoyu "Evet" ve "Hayır" ile ayrı ayrı deneyin.

### 7.1 Düz MOVE (parola yok)

- [ ] 300+ dosyayı taşımaya başlayıp 7. yöntemiyle öldürün, uygulamayı açın.
- [ ] **Beklenen**: "Interrupted operations" promptunda **Move** ve kalan
      sayısı görünmeli. **Evet** → kasa parolası **istenmeden** ilerleme
      diyaloğu açılmalı; sadece kalan dosyalar taşınmalı, önceden taşınanlarda
      `(1)` kopyaları oluşmamalı. Sonuç: hepsi hedefte, kaynaklar silinmiş.
- [ ] Tekrarında **Hayır** → iptal mesajı gelmeli; tekrar açılışta prompt
      çıkmamalı; taşınmışlar hedefte, kalanlar kaynakta sağlam kalmalı.

### 7.2 Düz COPY (parola yok)

- [ ] 7.1'in aynısı ama **Kopyala** ile.
- [ ] **Beklenen**: "Evet" kalanları kopyalar, **kaynakların tamamı korunur**.

### 7.3 Düz DELETE (parola yok)

- [ ] Büyük bir silme başlatıp öldürün (bir kez geri dönüşüm kutusuna, bir kez kalıcı silme).
- [ ] **Beklenen**: Prompt **Delete** etiketiyle gelmeli; "Evet" kalanları
      siler (kutulu modda kutuya taşır), önceden silinmişler tekrar işlenmez;
      "Hayır" kalanları aynen bırakır.

### 7.4 Şifreli `.bin` MOVE/DELETE (parola ister)

- [ ] Kasa kilitliyken, kasada büyük bir `.bin` taşıma (veya toplu silme)
      başlatmak için önce unlock edip işlemi başlatın, yarıda force-stop edin,
      kasayı kilitli hâlde uygulamayı açın.
- [ ] **Beklenen**: Prompt aynen gelmeli; **Evet → önce parola istenmeli**.
      Yanlış parolada işlem başlamamalı ve prompt kaybolmamalı (tekrar
      denenebilmeli / sonraki açılışta yeniden sorulabilmeli).

### 7.5 Şifreleme devamı (mevcut davranışın regreşyonu)

- [ ] Albüm şifrelemeyi yarıda force-stop edin → açılışta (kasa kilitliyken) prompt gelmeli.
- [ ] **Evet** → parola istenmeli; şifreleme kalan dosyalardan sürmeli.
- [ ] Şifreleme sonrası kaynak secure-wipe aşamasındayken öldürülmüş bir
      senaryoyu ayrıca deneyin: unlock sonrası Phase-2 wipe **sessizce**
      tamamlanmalı, tekrar prompt çıkmamalı, kaynak plaintext kalmamalı.

### 7.6 Prompt disiplini

- [ ] Prompttaki "Hayır" sonrası aynı süreçte uygulama içinde gezinince
      prompt tekrar çıkmamalı (aynı açılışta tek prompt).
- [ ] Prompt cevapsız bırakılıp uygulama arka plana atılıp geri dönülürse
      süreç aynı kaldığı sürece prompt tekrar açılmamalı; uygulama process'i
      gerçekten ölürse yeni açılışta yine sorulmalı.

---

## 8. Kasa parolası yapıştırma + incognito IME (10 dk)

Kaynak: `38a84de0c`

- [ ] Parola yöneticisinden vault parolasını kopyalayın.
- [ ] Vault unlock ekranında alana **uzun basıp Yapıştır** deyin; ayrıca
      klavye pano şeridinden yapıştırmayı ve (donanım klavyesi varsa) Ctrl+V
      / Paste tuşunu deneyin.
- [ ] **Beklenen**: Parola yapıştırılabilmeli ve unlock çalışmalı.
- [ ] Alanda metin seçimi, **Kopyala/Kes/Paylaş** hâlâ olmamalı; seçme kulpları
      görünmemeli; sürükle-bırak ile metin eklenememeli.
- [ ] Parola görünürlük (göz) düğmesi, imleç gezdirme ve backspace normal çalışmalı.
- [ ] Kasa **açıkken** arama alanına yazın; kasayı **kilitleyip** aynı alana yazın.
- [ ] **Beklenen**: Açıkken klavye öğrenmesiz (incognito) modda, kilitliyken
      normal davranışta olmalı; autofill önerisi kasa açıkken çıkmamalı.

---

## 9. Viewer placeholder düzeltmesi (10 dk)

Kaynak: `35f8d9939` — önceki öğenin önizlemesi, sonraki öğeye placeholder
olarak **taşınmamalı**.

- [ ] Fotoraflar arasında hızlı hızlı kaydırın (swipe); video-foto karışık
      albümde ileri geri gidin; videolar arasında hızla geçiş yapın.
- [ ] **Beklenen**: Bir sonraki öğenin yüklenirken önceki fotoğrafın/videonun
      karesi **yanıp sönmemeli**; yanlış görsel anlık görünmemeli.
- [ ] Şifreli albümde de aynısını yapın (bellek önbelleği atlanan yol).
- [ ] Hızlı kaydırma sonrası son öğe doğru ve net görünmeli; takılma olmamalı.

---

## 10. Özel yazı tipi düzeltmeleri (10 dk)

Kaynak: `e75d7971e` (video süresi hizalama), `debd6683d` (vault çıkış çubuğu)

- [ ] Ayarlardan kasıtlı olarak büyük metrikli bir **özel yazı tipi** seçin.
- [ ] Izgara (grid) görünümünde video küçük resimlerindeki süre etiketinin
      konumunun sistem yazı tipindekiyle aynı hizada olduğunu kontrol edin.
- [ ] Liste görünümünde de sürelerin hizalı kaldığını kontrol edin.
- [ ] Kasaya girip **geri tuşuna bir kez** basın ("çıkmak için tekrar basın" çubuğu).
- [ ] **Beklenen**: Çubuk metni **normal ağırlıkta** (suni kalın değil)
      görünmeli ve çubuğun yüksekliği özel yazı tipiyle şişmemeli.
- [ ] Özel yazı tipini kaldırıp varsayılana dönün; süre etiketleri ve çıkış
      çubuğu eski hâline dönmeli.

---

## 11. Genel regresyon smoke (10 dk)

- [ ] Kesintisiz copy/move/encrypt/decrypt/delete akışlarının hepsi sorunsuz
      bitsin; diyaloglar kapansın, toast'lar doğru olsun, galeri güncel görünsün.
- [ ] Geri dönüşüm kutusu: sil → kutuda gör → geri yükle; kutuyu boşalt.
      (Boşaltma/restore sırasında da ilerleme diyaloğu görünmeli.)
- [ ] Favoriler ve sanal albümler: bir öğeyi ekleyip çıkarın, viewer'da
      favori durumunun doğru göründüğünü kontrol edin.
- [ ] Arama, döndürme, ayarlar arasında gezinme: çökme/takılma yok.
- [ ] Kasa kilitleme: kasadan çıkınca içerik gizlenmeli; tekrar girince
      parolayla açılmalı.

---

## Sorun bulursanız

Her bulgu için şunları not edin (kod düzeltmesi bu bilgiye göre yapılır):

- Bölüm/ adım numarası, işlem türü (copy/move/encrypt/decrypt/delete),
- Cihaz + Android sürümü, depolama türü (dahili / SD / USB),
- Kasa kilitli mi açıktı, uygulama parolası (app lock) açık mıydı,
- `adb logcat` çıktısı (`WindowLeaked` / `BadTokenException` özellikle
  Bölüm 6 için), mümkünse sorun anının ekran görüntüsü.

Veri kaybı şüphesi olan her durumda önce işlemi durdurup journal/sqlite
durumuna dokunmadan raporlayın; resume promptu ("Hayır") veri kaybı
yaratmaz — dosya durumunu olduğu gibi korur.
