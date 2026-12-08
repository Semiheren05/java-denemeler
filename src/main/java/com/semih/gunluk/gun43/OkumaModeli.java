package com.semih.gunluk.gun43;

/**
 * Olaylardan beslenen, sorguya hazır bir görünüm ("şu an dağıtımda olanlar" gibi). Yazma tarafı
 * (olay deposu) ile okuma tarafı ayrı: her okuma modeli sadece kendi sorusunu hızlı cevaplar.
 */
public interface OkumaModeli {

    void isle(KayitliOlay kayit);
}
