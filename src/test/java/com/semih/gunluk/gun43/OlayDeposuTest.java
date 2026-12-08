package com.semih.gunluk.gun43;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OlayDeposuTest {

    private static final Instant T = Instant.parse("2026-12-08T09:00:00Z");

    private static KargoOlayi verildi(String no) {
        return new KargoOlayi.KargoyaVerildi(no, T, "Ayşe Yılmaz", "Kadıköy Şube");
    }

    private static KargoOlayi transfer(String no, String merkez) {
        return new KargoOlayi.TransferMerkezinde(no, T.plusSeconds(3600), merkez);
    }

    @Test
    void olaylarSiraylaEklenirOkunanListeDegistirilemez() {
        OlayDeposu depo = new OlayDeposu();

        assertEquals(1, depo.ekle("TR1", 0, List.of(verildi("TR1"))));
        assertEquals(2, depo.ekle("TR1", 1, List.of(transfer("TR1", "Tuzla"))));

        List<KargoOlayi> olaylar = depo.oku("TR1");
        assertEquals(2, olaylar.size());
        assertThrows(UnsupportedOperationException.class, () -> olaylar.add(transfer("TR1", "Ankara")));
        assertTrue(depo.oku("YOK").isEmpty());
    }

    @Test
    void eskiSurumleYazanReddedilirHicbirSeyEklenmez() {
        OlayDeposu depo = new OlayDeposu();
        depo.ekle("TR1", 0, List.of(verildi("TR1")));
        depo.ekle("TR1", 1, List.of(transfer("TR1", "Tuzla")));

        SurumCakismasi hata = assertThrows(SurumCakismasi.class,
                () -> depo.ekle("TR1", 1, List.of(transfer("TR1", "Ankara"))));

        assertEquals("TR1: beklenen sürüm 1, güncel sürüm 2", hata.getMessage());
        assertEquals(2, depo.surum("TR1"));
    }

    @Test
    void kuralaAykiriOlayVarsaTopluEklemeninHicbiriYazilmaz() {
        OlayDeposu depo = new OlayDeposu();
        KargoOlayi teslim = new KargoOlayi.TeslimEdildi("TR1", T.plusSeconds(7200), "Ayşe Yılmaz");

        // transfer geçerli ama dağıtıma çıkmadan teslim olmaz: ikisi birden reddedilir
        assertThrows(GecersizOlay.class, () -> depo.ekle("TR1", 0, List.of(verildi("TR1"), transfer("TR1", "Tuzla"), teslim)));

        assertEquals(0, depo.surum("TR1"));
        assertTrue(depo.sonrakiler(0).isEmpty());
    }

    @Test
    void ayniSurumuOkuyanIkiIstektenSadeceBiriYazar() {
        OlayDeposu depo = new OlayDeposu();
        depo.ekle("TR1", 0, List.of(verildi("TR1"), new KargoOlayi.DagitimaCikti("TR1", T, "Mehmet")));
        int okunan = depo.surum("TR1");   // iki ekran da sürüm 2'yi gördü

        depo.ekle("TR1", okunan, List.of(new KargoOlayi.TeslimEdildi("TR1", T, "Ayşe Yılmaz")));

        assertThrows(SurumCakismasi.class, () -> depo.ekle("TR1", okunan,
                List.of(new KargoOlayi.TeslimEdilemedi("TR1", T, "Alıcı adreste yok"))));
        assertEquals(GonderiDurumu.TESLIM_EDILDI, Gonderi.olaylardan(depo.oku("TR1")).durum());
    }

    @Test
    void servisCakismadaTekrarDener_yeniHaleGoreKararVerir() {
        OlayDeposu depo = new OlayDeposu();
        GonderiServisi servis = new GonderiServisi(depo);
        servis.kaydet(verildi("TR1"));
        servis.kaydet(new KargoOlayi.DagitimaCikti("TR1", T, "Mehmet"));
        servis.kaydet(new KargoOlayi.TeslimEdildi("TR1", T, "Ayşe Yılmaz"));

        // geç kalan kurye ekranı: gönderi çoktan teslim edilmiş
        assertThrows(GecersizOlay.class,
                () -> servis.kaydet(new KargoOlayi.TeslimEdilemedi("TR1", T, "Alıcı adreste yok")));
        assertEquals(3, depo.surum("TR1"));
    }

    @Test
    void eszamanliYazmalardaSurumlerAtlamasizVeKayipsiz() throws Exception {
        OlayDeposu depo = new OlayDeposu();
        GonderiServisi servis = new GonderiServisi(depo);
        servis.kaydet(verildi("TR1"));

        try (ExecutorService havuz = Executors.newFixedThreadPool(8)) {
            for (int t = 0; t < 8; t++) {
                int thread = t;
                havuz.submit(() -> IntStream.range(0, 25)
                        .forEach(i -> servis.kaydet(transfer("TR1", "Merkez-" + thread + "-" + i))));
            }
        }

        List<KayitliOlay> kayitlar = depo.sonrakiler(0);
        assertEquals(1 + 8 * 25, depo.surum("TR1"));
        assertEquals(IntStream.rangeClosed(1, 201).boxed().toList(), kayitlar.stream().map(KayitliOlay::surum).toList());
    }

    @Test
    void siraNumarasiButunGonderilerdeArtar_kaldigiYerdenOkunur() {
        OlayDeposu depo = new OlayDeposu();
        depo.ekle("TR1", 0, List.of(verildi("TR1")));
        depo.ekle("TR2", 0, List.of(verildi("TR2")));
        depo.ekle("TR1", 1, List.of(transfer("TR1", "Tuzla")));

        assertEquals(List.of(1L, 2L, 3L), depo.sonrakiler(0).stream().map(KayitliOlay::siraNo).toList());
        assertEquals(List.of(3L), depo.sonrakiler(2).stream().map(KayitliOlay::siraNo).toList());
        assertEquals(List.of(1, 1, 2), depo.sonrakiler(0).stream().map(KayitliOlay::surum).toList());
    }
}
