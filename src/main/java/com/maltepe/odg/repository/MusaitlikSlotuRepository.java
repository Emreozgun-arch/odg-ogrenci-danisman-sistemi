package com.maltepe.odg.repository;

import com.maltepe.odg.model.*;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MusaitlikSlotuRepository extends JpaRepository<MusaitlikSlotu, Integer> {
    List<MusaitlikSlotu> findByDanismanIdOrderByBaslangic(Integer danismanId);
}
