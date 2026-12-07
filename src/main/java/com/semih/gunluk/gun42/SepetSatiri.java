package com.semih.gunluk.gun42;

import java.math.BigDecimal;

public record SepetSatiri(Urun urun, int adet) {

    public SepetSatiri {
        if (adet < 1) {
            throw new IllegalArgumentException("Adet en az 1 olmalı: " + urun.kod());
        }
    }

    public BigDecimal tutar() {
        return urun.fiyat().multiply(BigDecimal.valueOf(adet));
    }
}
