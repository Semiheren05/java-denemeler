package com.semih.gunluk.gun42;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Sepete kampanyaları uygular. Kurallar:
 * <ol>
 *   <li>Önce ürün kampanyaları, sonra sepet kampanyaları (listede hangi sırada verildiğinden bağımsız).</li>
 *   <li>Her kampanya, öncekilerden sonra <b>kalan</b> tutarı görür.</li>
 *   <li>İndirim, kalan tutardan fazla olamaz: ödenecek tutar hiçbir zaman eksiye düşmez.</li>
 *   <li>Birleştirilemeyen bir kampanya tek başına denenir; birleşebilenlerin hepsi birlikte denenir.
 *       Müşteriye en çok indirimi veren seçenek uygulanır.</li>
 * </ol>
 */
public class IndirimMotoru {

    private final List<Kampanya> kampanyalar;

    public IndirimMotoru(List<Kampanya> kampanyalar) {
        this.kampanyalar = List.copyOf(kampanyalar);
    }

    public IndirimSonucu uygula(Sepet sepet) {
        List<List<Kampanya>> secenekler = new ArrayList<>();
        secenekler.add(kampanyalar.stream().filter(Kampanya::birlesebilir).toList());
        kampanyalar.stream().filter(k -> !k.birlesebilir()).forEach(k -> secenekler.add(List.of(k)));

        return secenekler.stream()
                .map(secenek -> hesapla(sepet, secenek))
                // daha az ödenecek olan kazanır; eşitlikte ilk seçenek (birleşebilenler) kalır
                .reduce((enIyi, aday) -> aday.odenecek().compareTo(enIyi.odenecek()) < 0 ? aday : enIyi)
                .orElseThrow();
    }

    private static IndirimSonucu hesapla(Sepet sepet, List<Kampanya> secenek) {
        BigDecimal araToplam = sepet.araToplam();
        BigDecimal kalan = araToplam;
        List<Indirim> indirimler = new ArrayList<>();
        List<Kampanya> sirali = secenek.stream().sorted(Comparator.comparing(Kampanya::kapsam)).toList();
        for (Kampanya kampanya : sirali) {
            BigDecimal tutar = kampanya.hesapla(sepet, kalan).min(kalan);
            if (tutar.signum() > 0) {
                indirimler.add(new Indirim(kampanya.ad(), tutar));
                kalan = kalan.subtract(tutar);
            }
        }
        return new IndirimSonucu(araToplam, indirimler, kalan);
    }
}
