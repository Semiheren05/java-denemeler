package com.semih.gunluk.gun43;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Bir gönderinin belli bir andaki hâli. Veritabanında bu tutulmuyor: olay listesinin baştan
 * sona "katlanmasıyla" (fold) hesaplanıyor. Aynı olaylar her zaman aynı hâli verir; ilk
 * {@code n} olayı katlamak gönderinin geçmişteki hâlini verir.
 *
 * @param denemeSayisi kaç kez dağıtıma çıktı (3'ten fazla olamaz)
 */
public record Gonderi(String takipNo, String alici, GonderiDurumu durum, String sonKonum,
                      int denemeSayisi, Instant teslimZamani) {

    public static final int EN_FAZLA_DENEME = 3;

    public Optional<Instant> teslimZamaniVarsa() {
        return Optional.ofNullable(teslimZamani);
    }

    /** Olaylar zaman sırasıyla verilir. İlk olay her zaman {@code KargoyaVerildi} olmalı. */
    public static Gonderi olaylardan(List<KargoOlayi> olaylar) {
        if (olaylar.isEmpty() || !(olaylar.getFirst() instanceof KargoOlayi.KargoyaVerildi ilk)) {
            throw new GecersizOlay("Bir gönderinin ilk olayı 'kargoya verildi' olmalı");
        }
        Gonderi gonderi = new Gonderi(ilk.takipNo(), ilk.alici(), GonderiDurumu.KARGODA, ilk.cikisSubesi(), 0, null);
        for (KargoOlayi olay : olaylar.subList(1, olaylar.size())) {
            gonderi = gonderi.uygula(olay);
        }
        return gonderi;
    }

    /** Gönderinin {@code an} anındaki hâli: o andan sonraki olaylar yokmuş gibi. */
    public static Gonderi anindaki(List<KargoOlayi> olaylar, Instant an) {
        return olaylardan(olaylar.stream().filter(o -> !o.zaman().isAfter(an)).toList());
    }

    /** Bir olayın hâli nasıl değiştirdiği. Kurala uymayan olay reddedilir, hâl değişmez. */
    Gonderi uygula(KargoOlayi olay) {
        if (!olay.takipNo().equals(takipNo)) {
            throw new GecersizOlay(olay.takipNo() + " olayı " + takipNo + " gönderisine uygulanamaz");
        }
        if (durum == GonderiDurumu.TESLIM_EDILDI) {
            throw new GecersizOlay(takipNo + " teslim edildi; yeni olay kabul edilmez");
        }
        return switch (olay) {
            case KargoOlayi.KargoyaVerildi k ->
                    throw new GecersizOlay(takipNo + " zaten kargoya verilmiş");
            case KargoOlayi.TransferMerkezinde t ->
                    new Gonderi(takipNo, alici, GonderiDurumu.TRANSFERDE, t.merkez(), denemeSayisi, null);
            case KargoOlayi.DagitimaCikti d -> {
                if (denemeSayisi >= EN_FAZLA_DENEME) {
                    throw new GecersizOlay(takipNo + " için " + EN_FAZLA_DENEME + " deneme yapıldı; gönderi şubede bekliyor");
                }
                yield new Gonderi(takipNo, alici, GonderiDurumu.DAGITIMDA, "Kurye: " + d.kurye(), denemeSayisi + 1, null);
            }
            case KargoOlayi.TeslimEdildi t -> {
                dagitimdaOlmali("teslim");
                yield new Gonderi(takipNo, alici, GonderiDurumu.TESLIM_EDILDI, "Alıcı", denemeSayisi, t.zaman());
            }
            case KargoOlayi.TeslimEdilemedi t -> {
                dagitimdaOlmali("teslim edilemedi bildirimi");
                yield new Gonderi(takipNo, alici, GonderiDurumu.TESLIM_EDILEMEDI, sonKonum, denemeSayisi, null);
            }
        };
    }

    private void dagitimdaOlmali(String islem) {
        if (durum != GonderiDurumu.DAGITIMDA) {
            throw new GecersizOlay(takipNo + " dağıtımda değil (" + durum + "); " + islem + " olamaz");
        }
    }
}
