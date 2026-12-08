package com.semih.gunluk.gun43;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OkumaModeliTest {

    private static final Instant T = Instant.parse("2026-12-08T09:00:00Z");

    private OlayDeposu depo;
    private GonderiServisi servis;

    @BeforeEach
    void hazirla() {
        depo = new OlayDeposu();
        servis = new GonderiServisi(depo);
        for (String no : List.of("TR1", "TR2", "TR3")) {
            servis.kaydet(new KargoOlayi.KargoyaVerildi(no, T, "Alıcı " + no, "Kadıköy Şube"));
        }
        servis.kaydet(new KargoOlayi.DagitimaCikti("TR1", T, "Mehmet"));
        servis.kaydet(new KargoOlayi.DagitimaCikti("TR2", T, "Mehmet"));
        servis.kaydet(new KargoOlayi.DagitimaCikti("TR3", T, "Zeynep"));
    }

    @Test
    void dagitimdakilerListesiOlaylarlaGuncellenir() {
        DagitimdakilerListesi liste = new DagitimdakilerListesi();
        Projeksiyoncu projeksiyoncu = new Projeksiyoncu(depo).ekle(liste);
        projeksiyoncu.guncelle();
        assertEquals(List.of("TR1", "TR2"), liste.kuryeninGonderileri("Mehmet"));

        servis.kaydet(new KargoOlayi.TeslimEdildi("TR1", T, "Alıcı TR1"));
        projeksiyoncu.guncelle();

        assertEquals(List.of("TR2", "TR3"), liste.takipNolari());
        assertEquals(List.of("TR2"), liste.kuryeninGonderileri("Mehmet"));
    }

    @Test
    void ikiKezGuncellemekOlaylariIkiKezIslemez() {
        BildirimDinleyici bildirim = new BildirimDinleyici();
        Projeksiyoncu projeksiyoncu = new Projeksiyoncu(depo).ekle(bildirim);

        projeksiyoncu.guncelle();
        projeksiyoncu.guncelle();

        assertEquals(6, bildirim.mesajlar().size());
        assertEquals(6, projeksiyoncu.sonIslenen(bildirim));
    }

    @Test
    void sonradanEklenenModelGecmisiIsleyerekYetisir() {
        DagitimdakilerListesi canli = new DagitimdakilerListesi();
        Projeksiyoncu projeksiyoncu = new Projeksiyoncu(depo).ekle(canli);
        projeksiyoncu.guncelle();
        servis.kaydet(new KargoOlayi.TeslimEdildi("TR3", T, "Alıcı TR3"));
        projeksiyoncu.guncelle();

        DagitimdakilerListesi sonradan = new DagitimdakilerListesi();
        projeksiyoncu.ekle(sonradan).guncelle();

        assertEquals(canli.takipNolari(), sonradan.takipNolari());
    }

    @Test
    void bildirimMetinleriDenemeSayisinaGoreDegisir() {
        BildirimDinleyici bildirim = new BildirimDinleyici();
        servis.kaydet(new KargoOlayi.TeslimEdilemedi("TR1", T, "Alıcı adreste yok"));
        for (int i = 0; i < 2; i++) {
            servis.kaydet(new KargoOlayi.DagitimaCikti("TR1", T, "Mehmet"));
            servis.kaydet(new KargoOlayi.TeslimEdilemedi("TR1", T, "Alıcı adreste yok"));
        }

        new Projeksiyoncu(depo).ekle(bildirim).guncelle();

        List<String> tr1 = bildirim.mesajlar().stream().filter(m -> m.startsWith("TR1")).toList();
        assertEquals("TR1 | Sayın Alıcı TR1, gönderiniz kargoya verildi.", tr1.get(0));
        assertEquals("TR1 | Gönderiniz teslim edilemedi (Alıcı adreste yok). Yarın tekrar denenecek.", tr1.get(2));
        assertEquals("TR1 | Gönderiniz teslim edilemedi (Alıcı adreste yok). Şubeden teslim alabilirsiniz.", tr1.getLast());
    }

    @Test
    void hataVerenModelDigerleriniDurdurmaz_kaldigiYerdenTekrarDener() {
        List<Long> islenen = new ArrayList<>();
        boolean[] arizali = {true};
        OkumaModeli kirilgan = kayit -> {
            if (arizali[0] && kayit.siraNo() == 4) {
                throw new IllegalStateException("SMS servisine ulaşılamadı");
            }
            islenen.add(kayit.siraNo());
        };
        DagitimdakilerListesi liste = new DagitimdakilerListesi();
        Projeksiyoncu projeksiyoncu = new Projeksiyoncu(depo).ekle(kirilgan).ekle(liste);

        projeksiyoncu.guncelle();

        assertTrue(projeksiyoncu.hataliMi(kirilgan));
        assertEquals(3, projeksiyoncu.sonIslenen(kirilgan));
        assertEquals(3, liste.takipNolari().size());   // diğer model etkilenmedi

        arizali[0] = false;
        projeksiyoncu.guncelle();

        assertFalse(projeksiyoncu.hataliMi(kirilgan));
        assertEquals(List.of(1L, 2L, 3L, 4L, 5L, 6L), islenen);   // 4. olay atlanmadan tekrar işlendi
    }
}
