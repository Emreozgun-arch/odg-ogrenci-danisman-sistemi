package com.maltepe.odg.repository;

import com.maltepe.odg.model.*;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BildirimRepository extends JpaRepository<Bildirim, Integer> {
    List<Bildirim> findByKullaniciIdAndOkunduFalse(Integer kullaniciId);
}
