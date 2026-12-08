package com.semih.gunluk.gun43;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Müşteriye gidecek SMS metinlerini üretir (gönderme işi başka bir parçanın; burada liste).
 * Alıcının adı ve deneme sayısı olaylardan öğreniliyor, gönderi tablosuna bakılmıyor.
 */
public class BildirimDinleyici implements OkumaModeli {

    private final Map<String, String> alicilar = new HashMap<>();
    private final Map<String, Integer> denemeler = new HashMap<>();
    private final List<String> mesajlar = new ArrayList<>();

    @Override
    public void isle(KayitliOlay kayit) {
        KargoOlayi olay = kayit.olay();
        String no = olay.takipNo();
        switch (olay) {
            case KargoOlayi.KargoyaVerildi k -> {
                alicilar.put(no, k.alici());
                mesajlar.add(no + " | Sayın " + k.alici() + ", gönderiniz kargoya verildi.");
            }
            case KargoOlayi.DagitimaCikti d -> {
                denemeler.merge(no, 1, Integer::sum);
                mesajlar.add(no + " | Gönderiniz bugün dağıtımda. Kurye: " + d.kurye());
            }
            case KargoOlayi.TeslimEdildi t -> mesajlar.add(no + " | Gönderiniz teslim edildi. Teslim alan: " + t.teslimAlan());
            case KargoOlayi.TeslimEdilemedi t -> mesajlar.add(no + " | Gönderiniz teslim edilemedi (" + t.sebep() + "). "
                    + (denemeler.getOrDefault(no, 0) < Gonderi.EN_FAZLA_DENEME
                    ? "Yarın tekrar denenecek."
                    : "Şubeden teslim alabilirsiniz."));
            case KargoOlayi.TransferMerkezinde t -> { }   // ara aktarmalar için SMS atılmıyor
        }
    }

    public List<String> mesajlar() {
        return List.copyOf(mesajlar);
    }
}
