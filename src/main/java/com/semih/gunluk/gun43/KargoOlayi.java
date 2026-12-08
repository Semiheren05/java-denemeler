package com.semih.gunluk.gun43;

import java.time.Instant;

/**
 * Bir gönderinin başına gelen her şey bir olay. Olaylar geçmiş zamanda adlandırılır ("teslim
 * edildi") ve değişmez: olmuş bir şey geri alınamaz, sadece yeni bir olayla düzeltilir.
 * Gönderinin şu anki durumu saklanmaz, bu olaylardan hesaplanır ({@link Gonderi#olaylardan}).
 */
public sealed interface KargoOlayi permits KargoOlayi.KargoyaVerildi, KargoOlayi.TransferMerkezinde,
        KargoOlayi.DagitimaCikti, KargoOlayi.TeslimEdildi, KargoOlayi.TeslimEdilemedi {

    String takipNo();

    Instant zaman();

    record KargoyaVerildi(String takipNo, Instant zaman, String alici, String cikisSubesi) implements KargoOlayi {
    }

    record TransferMerkezinde(String takipNo, Instant zaman, String merkez) implements KargoOlayi {
    }

    record DagitimaCikti(String takipNo, Instant zaman, String kurye) implements KargoOlayi {
    }

    record TeslimEdildi(String takipNo, Instant zaman, String teslimAlan) implements KargoOlayi {
    }

    record TeslimEdilemedi(String takipNo, Instant zaman, String sebep) implements KargoOlayi {
    }
}
