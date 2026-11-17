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

/** Tamamlanan görüşmeye ait danışman notu (FR-08). */
@Entity
@Table(name = "gorusme_notu")
public class GorusmeNotu {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "randevu_id", nullable = false, unique = true)
    private Randevu randevu;

    @Column(name = "metin", nullable = false, columnDefinition = "text")
    private String metin;

    @CreationTimestamp
    @Column(name = "olusturma", nullable = false, updatable = false)
    private OffsetDateTime olusturma;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Randevu getRandevu() { return randevu; }
    public void setRandevu(Randevu randevu) { this.randevu = randevu; }
    public String getMetin() { return metin; }
    public void setMetin(String metin) { this.metin = metin; }
    public OffsetDateTime getOlusturma() { return olusturma; }
    public void setOlusturma(OffsetDateTime olusturma) { this.olusturma = olusturma; }
}
