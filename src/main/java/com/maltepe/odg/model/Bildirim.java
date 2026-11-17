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

/** Kullanıcıya giden sistem bildirimi (FR-14). */
@Entity
@Table(name = "bildirim")
public class Bildirim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "kullanici_id", nullable = false)
    private Kullanici kullanici;

    @Column(name = "tur", nullable = false, length = 30)
    private String tur;

    @Column(name = "mesaj", nullable = false, columnDefinition = "text")
    private String mesaj;

    @Column(name = "okundu", nullable = false)
    private Boolean okundu = false;

    @CreationTimestamp
    @Column(name = "olusturma", nullable = false, updatable = false)
    private OffsetDateTime olusturma;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Kullanici getKullanici() { return kullanici; }
    public void setKullanici(Kullanici kullanici) { this.kullanici = kullanici; }
    public String getTur() { return tur; }
    public void setTur(String tur) { this.tur = tur; }
    public String getMesaj() { return mesaj; }
    public void setMesaj(String mesaj) { this.mesaj = mesaj; }
    public Boolean getOkundu() { return okundu; }
    public void setOkundu(Boolean okundu) { this.okundu = okundu; }
    public OffsetDateTime getOlusturma() { return olusturma; }
    public void setOlusturma(OffsetDateTime olusturma) { this.olusturma = olusturma; }
}
