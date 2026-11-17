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

/** Proje ekibindeki öğrenci; ekip en fazla 2 kişi (BR-06). */
@Entity
@Table(name = "proje_uyesi")
@IdClass(ProjeUyesiId.class)
public class ProjeUyesi {

    @Id
    @Column(name = "proje_id", nullable = false)
    private Integer projeId;

    @Id
    @Column(name = "ogrenci_id", nullable = false)
    private Integer ogrenciId;

    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proje_id", nullable = false, insertable = false, updatable = false)
    private Proje proje;

    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ogrenci_id", nullable = false, insertable = false, updatable = false)
    private Kullanici ogrenci;

    public Integer getProjeId() { return projeId; }
    public void setProjeId(Integer projeId) { this.projeId = projeId; }
    public Integer getOgrenciId() { return ogrenciId; }
    public void setOgrenciId(Integer ogrenciId) { this.ogrenciId = ogrenciId; }
    public Proje getProje() { return proje; }
    public void setProje(Proje proje) { this.proje = proje; }
    public Kullanici getOgrenci() { return ogrenci; }
    public void setOgrenci(Kullanici ogrenci) { this.ogrenci = ogrenci; }
}
