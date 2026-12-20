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

/** Projenin teslim aşaması (FR-11). */
@Entity
@Table(name = "asama")
public class Asama {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proje_id", nullable = false)
    private Proje proje;

    @Column(name = "sira", nullable = false)
    private Short sira;

    @Column(name = "baslik", nullable = false, length = 120)
    private String baslik;

    @Column(name = "aciklama", length = 1000)
    private String aciklama;

    @Column(name = "son_tarih", nullable = false)
    private OffsetDateTime sonTarih;

    @Column(name = "tamamlandi", nullable = false)
    private Boolean tamamlandi = false;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Proje getProje() { return proje; }
    public void setProje(Proje proje) { this.proje = proje; }
    public Short getSira() { return sira; }
    public void setSira(Short sira) { this.sira = sira; }
    public String getBaslik() { return baslik; }
    public void setBaslik(String baslik) { this.baslik = baslik; }
    public OffsetDateTime getSonTarih() { return sonTarih; }
    public void setSonTarih(OffsetDateTime sonTarih) { this.sonTarih = sonTarih; }
    public Boolean getTamamlandi() { return tamamlandi; }
    public void setTamamlandi(Boolean tamamlandi) { this.tamamlandi = tamamlandi; }
    public String getAciklama() { return aciklama; }
    public void setAciklama(String aciklama) { this.aciklama = aciklama; }
}
