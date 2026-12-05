package com.morteza.hospital.repository;

import com.morteza.hospital.entity.Bed;
import com.morteza.hospital.enums.BedStatus;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BedRepository extends JpaRepository<Bed, Long> {

    boolean existsByRoomIdAndBedNumber(Long roomId, String bedNumber);
    
    long countByRoomIdAndStatus(Long roomId, BedStatus status);

    long countByStatus(BedStatus status);

    List<Bed> findByStatus(BedStatus status);

    @EntityGraph(attributePaths = "room")
    List<Bed> findByRoomId(Long roomId);

    @Override
    @EntityGraph(attributePaths = "room")
    List<Bed> findAll();
}