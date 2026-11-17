package com.maltepe.odg.repository;

import com.maltepe.odg.model.*;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface KullaniciRepository extends JpaRepository<Kullanici, Integer> {
    Optional<Kullanici> findByEmail(String email);
    List<Kullanici> findByRol(KullaniciRol rol);
}
