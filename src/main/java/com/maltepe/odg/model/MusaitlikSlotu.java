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

/** Danışmanın randevuya açtığı zaman aralığı (FR-03, BR-09). */
@Entity
@Table(name = "musaitlik_slotu")
public class MusaitlikSlotu {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "danisman_id", nullable = false)
    private Kullanici danisman;

    @Column(name = "baslangic", nullable = false)
    private OffsetDateTime baslangic;

    @Column(name = "bitis", nullable = false)
    private OffsetDateTime bitis;

    @Column(name = "yer", nullable = false, length = 150)
    private String yer;

    @Column(name = "online", nullable = false)
    private Boolean online = false;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Kullanici getDanisman() { return danisman; }
    public void setDanisman(Kullanici danisman) { this.danisman = danisman; }
    public OffsetDateTime getBaslangic() { return baslangic; }
    public void setBaslangic(OffsetDateTime baslangic) { this.baslangic = baslangic; }
    public OffsetDateTime getBitis() { return bitis; }
    public void setBitis(OffsetDateTime bitis) { this.bitis = bitis; }
    public String getYer() { return yer; }
    public void setYer(String yer) { this.yer = yer; }
    public Boolean getOnline() { return online; }
    public void setOnline(Boolean online) { this.online = online; }
}
