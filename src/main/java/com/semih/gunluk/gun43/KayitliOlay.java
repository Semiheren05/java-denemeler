package com.semih.gunluk.gun43;

/**
 * Depoya yazılmış bir olay.
 *
 * @param siraNo bütün depoda artan numara (bütün gönderilerin olayları tek bir sırada)
 * @param surum  bu gönderinin kaçıncı olayı (1, 2, 3...); iyimser kilit bununla yapılıyor
 */
public record KayitliOlay(long siraNo, int surum, KargoOlayi olay) {
}
