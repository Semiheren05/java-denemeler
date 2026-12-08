package com.semih.gunluk.gun43;

import java.util.List;

/**
 * Bir olayı kaydetmenin standart yolu: oku → güncel hâli hesapla → olayı ekle. Arada başka biri
 * yazdıysa ({@link SurumCakismasi}) baştan okuyup tekrar dener. Tekrar denemede kurallar yeni hâle
 * göre yeniden kontrol edilir: gönderi arada teslim edildiyse ikinci deneme {@link GecersizOlay} alır.
 */
public class GonderiServisi {

    static final int EN_FAZLA_TEKRAR = 20;

    private final OlayDeposu depo;

    public GonderiServisi(OlayDeposu depo) {
        this.depo = depo;
    }

    public Gonderi kaydet(KargoOlayi olay) {
        for (int deneme = 1; ; deneme++) {
            int surum = depo.surum(olay.takipNo());
            try {
                depo.ekle(olay.takipNo(), surum, List.of(olay));
                return Gonderi.olaylardan(depo.oku(olay.takipNo()));
            } catch (SurumCakismasi e) {
                if (deneme == EN_FAZLA_TEKRAR) {
                    throw e;
                }
            }
        }
    }
}
