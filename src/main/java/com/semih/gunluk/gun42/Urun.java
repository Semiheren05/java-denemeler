package com.semih.gunluk.gun42;

import java.math.BigDecimal;

public record Urun(String kod, String ad, String kategori, BigDecimal fiyat) {

    public Urun {
        if (fiyat.signum() < 0) {
            throw new IllegalArgumentException("Fiyat negatif olamaz: " + kod);
        }
    }
}
