package com.semih.gunluk.gun42;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Kampanya türleri kapalı bir küme ({@code sealed}): motor ve açıklama metni bütün türleri
 * bildiği için {@code switch} her türü ele almak zorunda; yeni bir tür eklenince derleyici
 * eksik yeri gösteriyor.
 *
 * <p>{@code birlesebilir = false} olan kampanya başka kampanyayla birlikte kullanılamaz
 * ("diğer kampanyalarla birleştirilemez"); motor müşteri için hangisi daha iyiyse onu seçer.
 */
public sealed interface Kampanya permits Kampanya.YuzdeIndirim, Kampanya.XAlYOde, Kampanya.SepetTutarIndirimi {

    String ad();

    boolean birlesebilir();

    Kapsam kapsam();

    /**
     * @param kalan önceki kampanyalardan sonra kalan sepet tutarı
     * @return bu kampanyanın indirimi (uygulanmıyorsa 0), kuruşa yuvarlanmış
     */
    BigDecimal hesapla(Sepet sepet, BigDecimal kalan);

    /** Bir kategoride yüzde indirim: "Kitapta %15". */
    record YuzdeIndirim(String ad, String kategori, int yuzde, boolean birlesebilir) implements Kampanya {

        public YuzdeIndirim {
            if (yuzde < 1 || yuzde > 100) {
                throw new IllegalArgumentException("Yüzde 1-100 arasında olmalı: " + yuzde);
            }
        }

        @Override
        public Kapsam kapsam() {
            return Kapsam.URUN;
        }

        @Override
        public BigDecimal hesapla(Sepet sepet, BigDecimal kalan) {
            BigDecimal kategoriToplami = sepet.satirlar().stream()
                    .filter(s -> s.urun().kategori().equals(kategori))
                    .map(SepetSatiri::tutar)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            return kurus(kategoriToplami.multiply(BigDecimal.valueOf(yuzde)).movePointLeft(2));
        }
    }

    /** "3 al 2 öde": her {@code al} adette {@code al - ode} tanesi bedava. */
    record XAlYOde(String ad, String urunKodu, int al, int ode, boolean birlesebilir) implements Kampanya {

        public XAlYOde {
            if (ode < 1 || al <= ode) {
                throw new IllegalArgumentException("Geçersiz kampanya: " + al + " al " + ode + " öde");
            }
        }

        @Override
        public Kapsam kapsam() {
            return Kapsam.URUN;
        }

        @Override
        public BigDecimal hesapla(Sepet sepet, BigDecimal kalan) {
            return sepet.satirlar().stream()
                    .filter(s -> s.urun().kod().equals(urunKodu))
                    .map(s -> s.urun().fiyat().multiply(BigDecimal.valueOf((long) (s.adet() / al) * (al - ode))))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        }
    }

    /**
     * "500 TL ve üzeri alışverişte 50 TL indirim". Sınır, ürün indirimleri <b>düşüldükten sonra</b>
     * kalan tutara bakılarak kontrol ediliyor: indirimli fiyatla sınır aşılmıyorsa kampanya yok.
     */
    record SepetTutarIndirimi(String ad, BigDecimal altSinir, BigDecimal tutar, boolean birlesebilir) implements Kampanya {

        @Override
        public Kapsam kapsam() {
            return Kapsam.SEPET;
        }

        @Override
        public BigDecimal hesapla(Sepet sepet, BigDecimal kalan) {
            return kalan.compareTo(altSinir) >= 0 ? tutar : BigDecimal.ZERO;
        }
    }

    /** Müşteriye gösterilen metin. Yeni bir kampanya türü eklenirse burası derlenmez. */
    static String aciklama(Kampanya kampanya) {
        return switch (kampanya) {
            case YuzdeIndirim y -> y.kategori() + " ürünlerinde %" + y.yuzde() + " indirim";
            case XAlYOde x -> x.al() + " al " + x.ode() + " öde";
            case SepetTutarIndirimi s -> s.altSinir().toPlainString() + " TL ve üzeri alışverişte "
                    + s.tutar().toPlainString() + " TL indirim";
        };
    }

    private static BigDecimal kurus(BigDecimal tutar) {
        return tutar.setScale(2, RoundingMode.HALF_UP);
    }
}
