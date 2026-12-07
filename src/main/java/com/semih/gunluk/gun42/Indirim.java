package com.semih.gunluk.gun42;

import java.math.BigDecimal;

/** Faturada görünen bir indirim satırı: hangi kampanya, ne kadar. */
public record Indirim(String kampanya, BigDecimal tutar) {
}
