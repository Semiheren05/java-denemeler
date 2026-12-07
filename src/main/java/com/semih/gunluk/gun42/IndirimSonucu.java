package com.semih.gunluk.gun42;

import java.math.BigDecimal;
import java.util.List;

public record IndirimSonucu(BigDecimal araToplam, List<Indirim> indirimler, BigDecimal odenecek) {

    public IndirimSonucu {
        indirimler = List.copyOf(indirimler);
    }

    public BigDecimal toplamIndirim() {
        return araToplam.subtract(odenecek);
    }
}
