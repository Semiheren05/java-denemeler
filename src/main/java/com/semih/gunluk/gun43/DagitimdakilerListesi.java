package com.semih.gunluk.gun43;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * "Şu an hangi gönderi hangi kuryede?" Her seferinde bütün olayları katlamak yerine olaylar
 * geldikçe güncellenen küçük bir tablo.
 */
public class DagitimdakilerListesi implements OkumaModeli {

    private final Map<String, String> kuryesi = new LinkedHashMap<>();

    @Override
    public void isle(KayitliOlay kayit) {
        switch (kayit.olay()) {
            case KargoOlayi.DagitimaCikti d -> kuryesi.put(d.takipNo(), d.kurye());
            case KargoOlayi.TeslimEdildi t -> kuryesi.remove(t.takipNo());
            case KargoOlayi.TeslimEdilemedi t -> kuryesi.remove(t.takipNo());
            case KargoOlayi.KargoyaVerildi k -> { }
            case KargoOlayi.TransferMerkezinde t -> { }
        }
    }

    public List<String> takipNolari() {
        return List.copyOf(kuryesi.keySet());
    }

    public List<String> kuryeninGonderileri(String kurye) {
        return kuryesi.entrySet().stream().filter(e -> e.getValue().equals(kurye)).map(Map.Entry::getKey).toList();
    }
}
