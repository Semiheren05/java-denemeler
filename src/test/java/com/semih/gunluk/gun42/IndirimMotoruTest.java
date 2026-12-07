package com.semih.gunluk.gun42;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IndirimMotoruTest {

    private static final Urun KITAP = new Urun("K1", "Temiz Kod", "Kitap", new BigDecimal("200.00"));
    private static final Urun KITAP2 = new Urun("K2", "Etkili Java", "Kitap", new BigDecimal("120.00"));
    private static final Urun KUPA = new Urun("E1", "Kupa", "Ev", new BigDecimal("100.00"));

    private static final Kampanya KITAPTA_YUZDE_10 = new Kampanya.YuzdeIndirim("Kitap haftası", "Kitap", 10, true);
    private static final Kampanya KUPA_3_AL_2_ODE = new Kampanya.XAlYOde("Kupa fırsatı", "E1", 3, 2, true);
    private static final Kampanya BES_YUZ_USTU_50 =
            new Kampanya.SepetTutarIndirimi("500 TL üzeri", new BigDecimal("500.00"), new BigDecimal("50.00"), true);

    /** BigDecimal'ı ölçekten bağımsız karşılaştırır: 50 ile 50.00 aynı para. */
    private static void assertTl(String beklenen, BigDecimal gercek) {
        assertEquals(0, new BigDecimal(beklenen).compareTo(gercek), "beklenen " + beklenen + " TL, gelen " + gercek);
    }

    @Test
    void kampanyaYoksaAraToplamOdenir() {
        IndirimSonucu sonuc = new IndirimMotoru(List.of()).uygula(Sepet.of(new SepetSatiri(KITAP, 2)));

        assertTl("400.00", sonuc.odenecek());
        assertTrue(sonuc.indirimler().isEmpty());
    }

    @Test
    void yuzdeIndirim_sadeceKendiKategorisine() {
        Sepet sepet = Sepet.of(new SepetSatiri(KITAP, 1), new SepetSatiri(KITAP2, 1), new SepetSatiri(KUPA, 1));

        IndirimSonucu sonuc = new IndirimMotoru(List.of(KITAPTA_YUZDE_10)).uygula(sepet);

        assertTl("32.00", sonuc.indirimler().get(0).tutar());   // (200 + 120) × %10; kupa hariç
        assertTl("388.00", sonuc.odenecek());
    }

    @ParameterizedTest
    @CsvSource({"1, 0", "2, 0", "3, 100", "5, 100", "6, 200", "7, 200"})
    void ucAlIkiOde_herUcAdetteBiriBedava(int adet, String indirim) {
        IndirimSonucu sonuc = new IndirimMotoru(List.of(KUPA_3_AL_2_ODE)).uygula(Sepet.of(new SepetSatiri(KUPA, adet)));

        assertTl(indirim, sonuc.toplamIndirim());
    }

    @Test
    void sepetIndirimi_urunIndirimlerindenSonrakiTutaraBakar() {
        Sepet sepet = Sepet.of(new SepetSatiri(KITAP, 2), new SepetSatiri(KITAP2, 1));   // 520 TL

        IndirimSonucu sadeceSepet = new IndirimMotoru(List.of(BES_YUZ_USTU_50)).uygula(sepet);
        IndirimSonucu ikisi = new IndirimMotoru(List.of(BES_YUZ_USTU_50, KITAPTA_YUZDE_10)).uygula(sepet);

        assertTl("470.00", sadeceSepet.odenecek());
        // %10 sonrası 468 TL kalıyor; 500 sınırının altında, sepet indirimi uygulanmaz
        assertTl("468.00", ikisi.odenecek());
        assertEquals(List.of("Kitap haftası"), ikisi.indirimler().stream().map(Indirim::kampanya).toList());
    }

    @Test
    void urunKampanyalariListedeSonraOlsaBileOnceUygulanir() {
        Sepet sepet = Sepet.of(new SepetSatiri(KITAP, 3), new SepetSatiri(KUPA, 3));   // 900 TL

        IndirimSonucu sonuc = new IndirimMotoru(List.of(BES_YUZ_USTU_50, KUPA_3_AL_2_ODE, KITAPTA_YUZDE_10)).uygula(sepet);

        assertEquals(List.of("Kupa fırsatı", "Kitap haftası", "500 TL üzeri"),
                sonuc.indirimler().stream().map(Indirim::kampanya).toList());
        assertTl("690.00", sonuc.odenecek());   // 900 − 100 − 60 − 50
    }

    @Test
    void birlestirilemeyenKampanya_dahaIyiyseTekBasinaSecilir() {
        Kampanya kitaptaYuzde40 = new Kampanya.YuzdeIndirim("Kitap fuarı", "Kitap", 40, false);
        Sepet sepet = Sepet.of(new SepetSatiri(KITAP, 3));   // 600 TL

        IndirimSonucu sonuc = new IndirimMotoru(List.of(KITAPTA_YUZDE_10, BES_YUZ_USTU_50, kitaptaYuzde40)).uygula(sepet);

        // birlikte: 60 + 50 = 110 TL; tek başına fuar: 240 TL → müşteri lehine olan
        assertEquals(List.of("Kitap fuarı"), sonuc.indirimler().stream().map(Indirim::kampanya).toList());
        assertTl("360.00", sonuc.odenecek());
    }

    @Test
    void birlestirilemeyenKampanya_dahaKotuyseBirlesenlerKalir() {
        Kampanya kitaptaYuzde15 = new Kampanya.YuzdeIndirim("Tek başına %15", "Kitap", 15, false);
        Sepet sepet = Sepet.of(new SepetSatiri(KITAP, 3));   // 600 TL

        IndirimSonucu sonuc = new IndirimMotoru(List.of(KITAPTA_YUZDE_10, BES_YUZ_USTU_50, kitaptaYuzde15)).uygula(sepet);

        assertTl("490.00", sonuc.odenecek());   // 110 TL indirim, %15'in 90 TL'sinden iyi
        assertEquals(2, sonuc.indirimler().size());
    }

    @Test
    void indirimSepetTutariniGecemez() {
        Kampanya buyukIndirim =
                new Kampanya.SepetTutarIndirimi("Hoş geldin", new BigDecimal("0"), new BigDecimal("150.00"), true);

        IndirimSonucu sonuc = new IndirimMotoru(List.of(buyukIndirim)).uygula(Sepet.of(new SepetSatiri(KUPA, 1)));

        assertTl("0.00", sonuc.odenecek());
        assertTl("100.00", sonuc.indirimler().get(0).tutar());   // 150 değil: kalan tutar kadar
    }

    @Test
    void yuzdeIndirimKurusaYuvarlanir() {
        Urun kalem = new Urun("K9", "Kalem", "Kırtasiye", new BigDecimal("19.99"));
        Kampanya yuzde15 = new Kampanya.YuzdeIndirim("Kırtasiye", "Kırtasiye", 15, true);

        IndirimSonucu sonuc = new IndirimMotoru(List.of(yuzde15)).uygula(Sepet.of(new SepetSatiri(kalem, 1)));

        assertEquals(new BigDecimal("3.00"), sonuc.indirimler().get(0).tutar());   // 2,9985 → 3,00
        assertTl("16.99", sonuc.odenecek());
    }

    @Test
    void gecersizKampanyalarVeAciklamalar() {
        assertThrows(IllegalArgumentException.class, () -> new Kampanya.YuzdeIndirim("x", "Kitap", 0, true));
        assertThrows(IllegalArgumentException.class, () -> new Kampanya.XAlYOde("x", "E1", 2, 2, true));
        assertThrows(IllegalArgumentException.class, () -> new SepetSatiri(KUPA, 0));

        assertEquals("Kitap ürünlerinde %10 indirim", Kampanya.aciklama(KITAPTA_YUZDE_10));
        assertEquals("3 al 2 öde", Kampanya.aciklama(KUPA_3_AL_2_ODE));
        assertEquals("500.00 TL ve üzeri alışverişte 50.00 TL indirim", Kampanya.aciklama(BES_YUZ_USTU_50));
    }
}
