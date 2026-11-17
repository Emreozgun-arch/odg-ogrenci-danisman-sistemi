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

/** Bir aşamaya yüklenen dosya ve danışman kararı (FR-12, FR-13, BR-07). */
@Entity
@Table(name = "teslim")
public class Teslim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asama_id", nullable = false)
    private Asama asama;

    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "yukleyen_id", nullable = false)
    private Kullanici yukleyen;

    @Column(name = "dosya_adi", nullable = false, length = 255)
    private String dosyaAdi;

    @Column(name = "dosya_boyut", nullable = false)
    private Integer dosyaBoyut;

    @Column(name = "teslim_tarihi", nullable = false)
    private OffsetDateTime teslimTarihi;

    @Column(name = "gec", nullable = false)
    private Boolean gec = false;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "karar", columnDefinition = "teslim_karar", nullable = false)
    private TeslimKarar karar = TeslimKarar.INCELENIYOR;

    @Column(name = "geri_bildirim", columnDefinition = "text")
    private String geriBildirim;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Asama getAsama() { return asama; }
    public void setAsama(Asama asama) { this.asama = asama; }
    public Kullanici getYukleyen() { return yukleyen; }
    public void setYukleyen(Kullanici yukleyen) { this.yukleyen = yukleyen; }
    public String getDosyaAdi() { return dosyaAdi; }
    public void setDosyaAdi(String dosyaAdi) { this.dosyaAdi = dosyaAdi; }
    public Integer getDosyaBoyut() { return dosyaBoyut; }
    public void setDosyaBoyut(Integer dosyaBoyut) { this.dosyaBoyut = dosyaBoyut; }
    public OffsetDateTime getTeslimTarihi() { return teslimTarihi; }
    public void setTeslimTarihi(OffsetDateTime teslimTarihi) { this.teslimTarihi = teslimTarihi; }
    public Boolean getGec() { return gec; }
    public void setGec(Boolean gec) { this.gec = gec; }
    public TeslimKarar getKarar() { return karar; }
    public void setKarar(TeslimKarar karar) { this.karar = karar; }
    public String getGeriBildirim() { return geriBildirim; }
    public void setGeriBildirim(String geriBildirim) { this.geriBildirim = geriBildirim; }
}
