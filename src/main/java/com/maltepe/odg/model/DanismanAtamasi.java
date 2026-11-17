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

/** Öğrenciye dönem bazında danışman ataması (FR-15, BR-01). */
@Entity
@Table(name = "danisman_atamasi")
public class DanismanAtamasi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ogrenci_id", nullable = false)
    private Kullanici ogrenci;

    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "danisman_id", nullable = false)
    private Kullanici danisman;

    @Column(name = "donem", nullable = false, length = 12)
    private String donem;

    @Column(name = "aktif", nullable = false)
    private Boolean aktif = true;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Kullanici getOgrenci() { return ogrenci; }
    public void setOgrenci(Kullanici ogrenci) { this.ogrenci = ogrenci; }
    public Kullanici getDanisman() { return danisman; }
    public void setDanisman(Kullanici danisman) { this.danisman = danisman; }
    public String getDonem() { return donem; }
    public void setDonem(String donem) { this.donem = donem; }
    public Boolean getAktif() { return aktif; }
    public void setAktif(Boolean aktif) { this.aktif = aktif; }
}
