package com.maltepe.odg.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcType;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.dialect.PostgreSQLEnumJdbcType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/** Öğrencinin bir slot için randevu talebi (FR-05..07, BR-02, BR-04, BR-05). */
@Entity
@Table(name = "randevu")
public class Randevu {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "slot_id", nullable = false)
    private MusaitlikSlotu slot;

    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ogrenci_id", nullable = false)
    private Kullanici ogrenci;

    @Column(name = "konu", nullable = false, length = 150)
    private String konu;

    @Column(name = "aciklama", columnDefinition = "text")
    private String aciklama;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "durum", columnDefinition = "randevu_durum", nullable = false)
    private RandevuDurum durum = RandevuDurum.BEKLEMEDE;

    @Column(name = "red_gerekcesi", columnDefinition = "text")
    private String redGerekcesi;

    @Column(name = "iptal_gerekcesi", columnDefinition = "text")
    private String iptalGerekcesi;

    @CreationTimestamp
    @Column(name = "olusturma", nullable = false, updatable = false)
    private OffsetDateTime olusturma;

    @UpdateTimestamp
    @Column(name = "guncelleme", nullable = false)
    private OffsetDateTime guncelleme;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public MusaitlikSlotu getSlot() { return slot; }
    public void setSlot(MusaitlikSlotu slot) { this.slot = slot; }
    public Kullanici getOgrenci() { return ogrenci; }
    public void setOgrenci(Kullanici ogrenci) { this.ogrenci = ogrenci; }
    public String getKonu() { return konu; }
    public void setKonu(String konu) { this.konu = konu; }
    public String getAciklama() { return aciklama; }
    public void setAciklama(String aciklama) { this.aciklama = aciklama; }
    public RandevuDurum getDurum() { return durum; }
    public void setDurum(RandevuDurum durum) { this.durum = durum; }
    public String getRedGerekcesi() { return redGerekcesi; }
    public void setRedGerekcesi(String redGerekcesi) { this.redGerekcesi = redGerekcesi; }
    public String getIptalGerekcesi() { return iptalGerekcesi; }
    public void setIptalGerekcesi(String iptalGerekcesi) { this.iptalGerekcesi = iptalGerekcesi; }
    public OffsetDateTime getOlusturma() { return olusturma; }
    public void setOlusturma(OffsetDateTime olusturma) { this.olusturma = olusturma; }
    public OffsetDateTime getGuncelleme() { return guncelleme; }
    public void setGuncelleme(OffsetDateTime guncelleme) { this.guncelleme = guncelleme; }
}
