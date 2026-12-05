package com.morteza.hospital.repository;

import com.morteza.hospital.entity.Room;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoomRepository extends JpaRepository<Room, Long> {

    @Override
    @EntityGraph(attributePaths = "department")
    List<Room> findAll();

    @EntityGraph(attributePaths = "department")
    List<Room> findByDepartmentId(Long departmentId);

    boolean existsByRoomNumber(String roomNumber);
}