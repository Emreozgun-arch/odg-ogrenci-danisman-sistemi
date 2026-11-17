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

/** Görüşme notundan çıkan yapılacak iş. */
@Entity
@Table(name = "aksiyon_maddesi")
public class AksiyonMaddesi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "not_id", nullable = false)
    private GorusmeNotu not;

    @Column(name = "aciklama", nullable = false, columnDefinition = "text")
    private String aciklama;

    @Column(name = "son_tarih")
    private LocalDate sonTarih;

    @Column(name = "tamamlandi", nullable = false)
    private Boolean tamamlandi = false;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public GorusmeNotu getNot() { return not; }
    public void setNot(GorusmeNotu not) { this.not = not; }
    public String getAciklama() { return aciklama; }
    public void setAciklama(String aciklama) { this.aciklama = aciklama; }
    public LocalDate getSonTarih() { return sonTarih; }
    public void setSonTarih(LocalDate sonTarih) { this.sonTarih = sonTarih; }
    public Boolean getTamamlandi() { return tamamlandi; }
    public void setTamamlandi(Boolean tamamlandi) { this.tamamlandi = tamamlandi; }
}
