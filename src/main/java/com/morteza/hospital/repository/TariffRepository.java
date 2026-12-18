package com.morteza.hospital.repository;

import com.morteza.hospital.entity.Tariff;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TariffRepository extends JpaRepository<Tariff, Long> {

    Optional<Tariff> findByCode(String code);

    Optional<Tariff> findByCodeAndActiveTrue(String code);

    boolean existsByCode(String code);

    List<Tariff> findAllByOrderByCodeAsc();
}