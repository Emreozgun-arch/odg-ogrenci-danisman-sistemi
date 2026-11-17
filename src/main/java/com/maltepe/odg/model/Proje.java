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

/** Dönem projesi (FR-10). */
@Entity
@Table(name = "proje")
public class Proje {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "baslik", nullable = false, length = 200)
    private String baslik;

    @Column(name = "aciklama", columnDefinition = "text")
    private String aciklama;

    @Column(name = "donem", nullable = false, length = 12)
    private String donem;

    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "danisman_id", nullable = false)
    private Kullanici danisman;

    @Enumerated(EnumType.STRING)
    @Column(name = "durum", nullable = false, length = 20)
    private ProjeDurum durum = ProjeDurum.ONAY_BEKLIYOR;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getBaslik() { return baslik; }
    public void setBaslik(String baslik) { this.baslik = baslik; }
    public String getAciklama() { return aciklama; }
    public void setAciklama(String aciklama) { this.aciklama = aciklama; }
    public String getDonem() { return donem; }
    public void setDonem(String donem) { this.donem = donem; }
    public Kullanici getDanisman() { return danisman; }
    public void setDanisman(Kullanici danisman) { this.danisman = danisman; }
    public ProjeDurum getDurum() { return durum; }
    public void setDurum(ProjeDurum durum) { this.durum = durum; }
}
