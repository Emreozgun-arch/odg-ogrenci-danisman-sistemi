package com.maltepe.odg.model;

import java.io.Serializable;
import java.util.Objects;

/** proje_uyesi tablosunun bileşik anahtarı (proje_id, ogrenci_id). */
public class ProjeUyesiId implements Serializable {
    private Integer projeId;
    private Integer ogrenciId;

    public ProjeUyesiId() {}
    public ProjeUyesiId(Integer projeId, Integer ogrenciId) { this.projeId = projeId; this.ogrenciId = ogrenciId; }

    @Override public boolean equals(Object o) {
        return o instanceof ProjeUyesiId k && Objects.equals(projeId, k.projeId) && Objects.equals(ogrenciId, k.ogrenciId);
    }
    @Override public int hashCode() { return Objects.hash(projeId, ogrenciId); }
}
