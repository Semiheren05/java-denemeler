package com.semih.gunluk.gun43;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GonderiTest {

    private static final String NO = "TR123";

    private static Instant saat(String hhmm) {
        return Instant.parse("2026-12-08T" + hhmm + ":00Z");
    }

    private static final KargoOlayi VERILDI = new KargoOlayi.KargoyaVerildi(NO, saat("09:00"), "Ayşe Yılmaz", "Kadıköy Şube");
    private static final KargoOlayi TRANSFER = new KargoOlayi.TransferMerkezinde(NO, saat("13:00"), "Tuzla Aktarma");
    private static final KargoOlayi DAGITIM = new KargoOlayi.DagitimaCikti(NO, saat("15:00"), "Mehmet");
    private static final KargoOlayi TESLIM = new KargoOlayi.TeslimEdildi(NO, saat("16:30"), "Ayşe Yılmaz");

    @Test
    void olaylarKatlanincaSonDurumCikar() {
        Gonderi gonderi = Gonderi.olaylardan(List.of(VERILDI, TRANSFER, DAGITIM, TESLIM));

        assertEquals(GonderiDurumu.TESLIM_EDILDI, gonderi.durum());
        assertEquals(saat("16:30"), gonderi.teslimZamani());
        assertEquals(1, gonderi.denemeSayisi());
        assertEquals("Ayşe Yılmaz", gonderi.alici());
    }

    @Test
    void ayniOlaylarlaGecmistekiHaliGorulur() {
        List<KargoOlayi> olaylar = List.of(VERILDI, TRANSFER, DAGITIM, TESLIM);

        Gonderi ogleden = Gonderi.anindaki(olaylar, saat("14:00"));

        assertEquals(GonderiDurumu.TRANSFERDE, ogleden.durum());
        assertEquals("Tuzla Aktarma", ogleden.sonKonum());
        assertTrue(ogleden.teslimZamaniVarsa().isEmpty());
    }

    @Test
    void ilkOlayKargoyaVerildiOlmali() {
        assertThrows(GecersizOlay.class, () -> Gonderi.olaylardan(List.of(TRANSFER)));
        assertThrows(GecersizOlay.class, () -> Gonderi.olaylardan(List.of()));
        assertThrows(GecersizOlay.class, () -> Gonderi.olaylardan(List.of(VERILDI, VERILDI)));
    }

    @Test
    void teslimdenSonraOlayKabulEdilmez() {
        KargoOlayi gecTransfer = new KargoOlayi.TransferMerkezinde(NO, saat("18:00"), "Ankara Aktarma");

        GecersizOlay hata = assertThrows(GecersizOlay.class,
                () -> Gonderi.olaylardan(List.of(VERILDI, DAGITIM, TESLIM, gecTransfer)));

        assertEquals("TR123 teslim edildi; yeni olay kabul edilmez", hata.getMessage());
    }

    @Test
    void dagitimaCikmadanTeslimOlmaz() {
        assertThrows(GecersizOlay.class, () -> Gonderi.olaylardan(List.of(VERILDI, TRANSFER, TESLIM)));
    }

    @Test
    void teslimEdilemeyenGonderiTekrarDagitimaCikar() {
        KargoOlayi evdeYok = new KargoOlayi.TeslimEdilemedi(NO, saat("15:40"), "Alıcı adreste yok");
        KargoOlayi ikinciDagitim = new KargoOlayi.DagitimaCikti(NO, saat("17:00"), "Mehmet");

        Gonderi gonderi = Gonderi.olaylardan(List.of(VERILDI, DAGITIM, evdeYok, ikinciDagitim));

        assertEquals(GonderiDurumu.DAGITIMDA, gonderi.durum());
        assertEquals(2, gonderi.denemeSayisi());
    }

    @Test
    void ucBasarisizDenemedenSonraDordunculeReddedilir() {
        List<KargoOlayi> olaylar = new ArrayList<>(List.of(VERILDI));
        for (int i = 0; i < Gonderi.EN_FAZLA_DENEME; i++) {
            olaylar.add(new KargoOlayi.DagitimaCikti(NO, saat("1" + i + ":00"), "Mehmet"));
            olaylar.add(new KargoOlayi.TeslimEdilemedi(NO, saat("1" + i + ":30"), "Alıcı adreste yok"));
        }
        assertEquals(GonderiDurumu.TESLIM_EDILEMEDI, Gonderi.olaylardan(olaylar).durum());

        olaylar.add(new KargoOlayi.DagitimaCikti(NO, saat("14:00"), "Mehmet"));

        assertThrows(GecersizOlay.class, () -> Gonderi.olaylardan(olaylar));
    }

    @Test
    void baskaGonderininOlayiUygulanmaz() {
        KargoOlayi baskasi = new KargoOlayi.TransferMerkezinde("TR999", saat("13:00"), "Tuzla Aktarma");

        assertThrows(GecersizOlay.class, () -> Gonderi.olaylardan(List.of(VERILDI, baskasi)));
    }
}
