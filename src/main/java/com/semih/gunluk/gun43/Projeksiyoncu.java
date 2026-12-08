package com.semih.gunluk.gun43;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Okuma modellerini olay deposundan besler. Her model için en son işlediği sıra numarası
 * tutuluyor; {@link #guncelle} sadece ondan sonraki olayları verir. Bu yüzden:
 * <ul>
 *   <li>İki kez çağırmak olayları iki kez işlemez.</li>
 *   <li>Sonradan eklenen bir model 0'dan başlar ve bütün geçmişi işleyerek yetişir.</li>
 *   <li>Hata veren bir model o olayda durur, diğerleri devam eder; bir sonraki çağrıda aynı
 *       olaydan tekrar dener (hiçbir olay atlanmaz).</li>
 * </ul>
 */
public class Projeksiyoncu {

    private final OlayDeposu depo;
    private final Map<OkumaModeli, Long> sonIslenen = new LinkedHashMap<>();
    private final Map<OkumaModeli, RuntimeException> sonHata = new HashMap<>();

    public Projeksiyoncu(OlayDeposu depo) {
        this.depo = depo;
    }

    public Projeksiyoncu ekle(OkumaModeli model) {
        sonIslenen.put(model, 0L);
        return this;
    }

    public void guncelle() {
        for (Map.Entry<OkumaModeli, Long> giris : sonIslenen.entrySet()) {
            OkumaModeli model = giris.getKey();
            long son = giris.getValue();
            sonHata.remove(model);
            for (KayitliOlay kayit : depo.sonrakiler(son)) {
                try {
                    model.isle(kayit);
                    son = kayit.siraNo();
                } catch (RuntimeException e) {
                    sonHata.put(model, e);
                    break;
                }
            }
            giris.setValue(son);
        }
    }

    public long sonIslenen(OkumaModeli model) {
        return sonIslenen.getOrDefault(model, 0L);
    }

    public boolean hataliMi(OkumaModeli model) {
        return sonHata.containsKey(model);
    }
}
