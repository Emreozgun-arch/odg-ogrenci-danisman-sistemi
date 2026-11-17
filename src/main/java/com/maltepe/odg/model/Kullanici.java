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

/** Sistem kullanıcısı: öğrenci, danışman, koordinatör veya yönetici (FR-01, FR-02). */
@Entity
@Table(name = "kullanici")
public class Kullanici {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "email", nullable = false, length = 120, unique = true)
    private String email;

    @JsonIgnore
    @Column(name = "sifre_hash", nullable = false, length = 100)
    private String sifreHash;

    @Column(name = "ad_soyad", nullable = false, length = 100)
    private String adSoyad;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "rol", columnDefinition = "kullanici_rol", nullable = false)
    private KullaniciRol rol;

    @Column(name = "ogrenci_no", length = 20, unique = true)
    private String ogrenciNo;

    @Column(name = "bolum", length = 80)
    private String bolum;

    @Column(name = "hatali_giris", nullable = false)
    private Short hataliGiris = (short) 0;

    @Column(name = "kilit_bitis")
    private OffsetDateTime kilitBitis;

    @CreationTimestamp
    @Column(name = "olusturma", nullable = false, updatable = false)
    private OffsetDateTime olusturma;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getSifreHash() { return sifreHash; }
    public void setSifreHash(String sifreHash) { this.sifreHash = sifreHash; }
    public String getAdSoyad() { return adSoyad; }
    public void setAdSoyad(String adSoyad) { this.adSoyad = adSoyad; }
    public KullaniciRol getRol() { return rol; }
    public void setRol(KullaniciRol rol) { this.rol = rol; }
    public String getOgrenciNo() { return ogrenciNo; }
    public void setOgrenciNo(String ogrenciNo) { this.ogrenciNo = ogrenciNo; }
    public String getBolum() { return bolum; }
    public void setBolum(String bolum) { this.bolum = bolum; }
    public Short getHataliGiris() { return hataliGiris; }
    public void setHataliGiris(Short hataliGiris) { this.hataliGiris = hataliGiris; }
    public OffsetDateTime getKilitBitis() { return kilitBitis; }
    public void setKilitBitis(OffsetDateTime kilitBitis) { this.kilitBitis = kilitBitis; }
    public OffsetDateTime getOlusturma() { return olusturma; }
    public void setOlusturma(OffsetDateTime olusturma) { this.olusturma = olusturma; }
}
