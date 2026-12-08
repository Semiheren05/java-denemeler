package com.semih.gunluk.gun43;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Olayların yazıldığı yer. Sadece sona ekleme var: güncelleme ve silme metodu bilerek yok.
 * Bellekte tutuluyor; gerçekte bu bir veritabanı tablosu olurdu
 * ({@code (takip_no, surum)} üzerinde UNIQUE kısıtı iyimser kilidi sağlar).
 *
 * <p>{@code synchronized}: "güncel sürümü kontrol et, kuralları doğrula, ekle" tek bir adım
 * gibi çalışmalı; arasına başka bir ekleme girerse iki istek de aynı sürümü yazabilirdi.
 */
public class OlayDeposu {

    private final Map<String, List<KayitliOlay>> akislar = new HashMap<>();
    private final List<KayitliOlay> hepsi = new ArrayList<>();

    /** Gönderinin olayları, eklenme sırasıyla. Gönderi yoksa boş liste. Dönen liste değiştirilemez. */
    public synchronized List<KargoOlayi> oku(String takipNo) {
        return akislar.getOrDefault(takipNo, List.of()).stream().map(KayitliOlay::olay).toList();
    }

    public synchronized int surum(String takipNo) {
        return akislar.getOrDefault(takipNo, List.of()).size();
    }

    /**
     * Yeni olayları ekler; ya hepsi ya hiçbiri.
     *
     * @param beklenenSurum çağıranın okuduğu sürüm (yeni gönderi için 0)
     * @return eklemeden sonraki sürüm
     * @throws SurumCakismasi arada başka biri yazmışsa
     * @throws GecersizOlay   olaylar gönderinin kurallarına uymuyorsa
     */
    public synchronized int ekle(String takipNo, int beklenenSurum, List<KargoOlayi> yeniOlaylar) {
        List<KayitliOlay> akis = akislar.getOrDefault(takipNo, List.of());
        if (akis.size() != beklenenSurum) {
            throw new SurumCakismasi(takipNo, beklenenSurum, akis.size());
        }
        List<KargoOlayi> hepsiBirlikte = new ArrayList<>(akis.stream().map(KayitliOlay::olay).toList());
        hepsiBirlikte.addAll(yeniOlaylar);
        Gonderi.olaylardan(hepsiBirlikte);   // kurala aykırıysa GecersizOlay; henüz hiçbir şey yazılmadı

        List<KayitliOlay> yeniAkis = new ArrayList<>(akis);
        for (KargoOlayi olay : yeniOlaylar) {
            KayitliOlay kayit = new KayitliOlay(hepsi.size() + 1L, yeniAkis.size() + 1, olay);
            yeniAkis.add(kayit);
            hepsi.add(kayit);
        }
        akislar.put(takipNo, yeniAkis);
        return yeniAkis.size();
    }

    /** {@code siraNo}'dan sonraki bütün olaylar; okuma modelleri (3. adım) kaldıkları yerden devam eder. */
    public synchronized List<KayitliOlay> sonrakiler(long siraNo) {
        return List.copyOf(hepsi.subList((int) Math.min(siraNo, hepsi.size()), hepsi.size()));
    }
}
