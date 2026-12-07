package com.semih.gunluk.gun42;

import java.math.BigDecimal;
import java.util.List;

public record Sepet(List<SepetSatiri> satirlar) {

    public Sepet {
        satirlar = List.copyOf(satirlar);
    }

    public static Sepet of(SepetSatiri... satirlar) {
        return new Sepet(List.of(satirlar));
    }

    public BigDecimal araToplam() {
        return satirlar.stream().map(SepetSatiri::tutar).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
