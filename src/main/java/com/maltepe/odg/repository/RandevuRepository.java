package com.maltepe.odg.repository;

import com.maltepe.odg.model.*;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RandevuRepository extends JpaRepository<Randevu, Integer> {
    List<Randevu> findByOgrenciId(Integer ogrenciId);
    List<Randevu> findByDurum(RandevuDurum durum);
}
