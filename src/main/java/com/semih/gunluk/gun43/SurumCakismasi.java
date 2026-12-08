package com.semih.gunluk.gun43;

/** Okuduğun sürümden sonra başkası aynı gönderiye olay yazmış: yeniden oku, yeniden karar ver. */
public class SurumCakismasi extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public SurumCakismasi(String takipNo, int beklenen, int gercek) {
        super(takipNo + ": beklenen sürüm " + beklenen + ", güncel sürüm " + gercek);
    }
}
