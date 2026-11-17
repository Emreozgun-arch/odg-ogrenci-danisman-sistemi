package com.maltepe.odg;

import com.maltepe.odg.model.*;
import com.maltepe.odg.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Seed verisi (db/seed.sql) yüklenmiş odg_db üzerinde çalışır.
 * Her test kendi transaction'ında çalışır ve sonunda geri alınır (veritabanı değişmez).
 */
@SpringBootTest
@Transactional
class RepositoryTests {

    @Autowired KullaniciRepository kullanicilar;
    @Autowired RandevuRepository randevular;
    @Autowired ProjeUyesiRepository uyeler;
    @Autowired ProjeIlerlemeRepository ilerleme;
    @Autowired TeslimRepository teslimler;

    @Test
    void danismanEmailIleBulunur() {
        Kullanici k = kullanicilar.findByEmail("emreolca@maltepe.edu.tr").orElseThrow();
        assertThat(k.getRol()).isEqualTo(KullaniciRol.DANISMAN);
    }

    @Test
    void ogrencilerRolIleListelenir() {
        List<Kullanici> ogrenciler = kullanicilar.findByRol(KullaniciRol.OGRENCI);
        assertThat(ogrenciler).hasSizeGreaterThanOrEqualTo(3)
                .allSatisfy(o -> assertThat(o.getOgrenciNo()).isNotBlank());
    }

    @Test
    void ayniSlottaOnaylananDisindakilerOtomatikReddedilir_BR04() {
        assertThat(randevular.findById(1).orElseThrow().getDurum()).isEqualTo(RandevuDurum.ONAYLANDI);
        assertThat(randevular.findById(2).orElseThrow().getDurum()).isEqualTo(RandevuDurum.REDDEDILDI);
    }

    @Test
    void maltepeDisiEmailReddedilir_FR01() {
        Kullanici k = new Kullanici();
        k.setEmail("biri@gmail.com");
        k.setSifreHash("x");
        k.setAdSoyad("Dış Kullanıcı");
        k.setRol(KullaniciRol.DANISMAN);
        assertThatThrownBy(() -> kullanicilar.saveAndFlush(k)).hasStackTraceContaining("kullanici_email_check");
    }

    @Test
    void projeEkibiEnFazlaIkiKisi_BR06() {
        assertThat(uyeler.countByProjeId(1)).isEqualTo(2);
        ProjeUyesi ucuncu = new ProjeUyesi();
        ucuncu.setProjeId(1);
        ucuncu.setOgrenciId(5);
        assertThatThrownBy(() -> uyeler.saveAndFlush(ucuncu)).hasStackTraceContaining("BR-06");
    }

    @Test
    void gecTeslimIsaretlenir_BR07() {
        assertThat(teslimler.findById(2).orElseThrow().getGec()).isTrue();
        assertThat(teslimler.findById(1).orElseThrow().getGec()).isFalse();
    }

    @Test
    void projeIlerlemeGorunumuOkunur() {
        ProjeIlerleme p = ilerleme.findById(1).orElseThrow();
        assertThat(p.getAsamaSayisi()).isEqualTo(4);
        assertThat(p.getIlerlemeYuzde().intValue()).isEqualTo(50);
    }
}
