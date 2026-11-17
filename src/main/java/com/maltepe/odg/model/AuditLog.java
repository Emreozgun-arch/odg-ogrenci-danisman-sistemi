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

/** Denetim kaydı (NFR-03). */
@Entity
@Table(name = "audit_log")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "kullanici_id")
    private Kullanici kullanici;

    @Column(name = "islem", nullable = false, length = 40)
    private String islem;

    @Column(name = "tablo", nullable = false, length = 40)
    private String tablo;

    @Column(name = "kayit_id")
    private Integer kayitId;

    @CreationTimestamp
    @Column(name = "zaman", nullable = false, updatable = false)
    private OffsetDateTime zaman;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Kullanici getKullanici() { return kullanici; }
    public void setKullanici(Kullanici kullanici) { this.kullanici = kullanici; }
    public String getIslem() { return islem; }
    public void setIslem(String islem) { this.islem = islem; }
    public String getTablo() { return tablo; }
    public void setTablo(String tablo) { this.tablo = tablo; }
    public Integer getKayitId() { return kayitId; }
    public void setKayitId(Integer kayitId) { this.kayitId = kayitId; }
    public OffsetDateTime getZaman() { return zaman; }
    public void setZaman(OffsetDateTime zaman) { this.zaman = zaman; }
}
