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

/** Salt okunur görünüm: proje ilerleme yüzdesi (FR-11). */
@Entity
@Immutable
@Table(name = "v_proje_ilerleme")
public class ProjeIlerleme {

    @Id
    @Column(name = "id")
    private Integer id;

    @Column(name = "baslik")
    private String baslik;

    @Column(name = "asama_sayisi")
    private Long asamaSayisi;

    @Column(name = "tamamlanan")
    private Long tamamlanan;

    @Column(name = "ilerleme_yuzde")
    private BigDecimal ilerlemeYuzde;

    public Integer getId() { return id; }
    public String getBaslik() { return baslik; }
    public Long getAsamaSayisi() { return asamaSayisi; }
    public Long getTamamlanan() { return tamamlanan; }
    public BigDecimal getIlerlemeYuzde() { return ilerlemeYuzde; }
}
