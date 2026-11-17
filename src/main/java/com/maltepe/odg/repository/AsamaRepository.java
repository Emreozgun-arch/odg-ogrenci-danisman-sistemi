package com.maltepe.odg.repository;

import com.maltepe.odg.model.*;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AsamaRepository extends JpaRepository<Asama, Integer> {
    List<Asama> findByProjeIdOrderBySira(Integer projeId);
}
