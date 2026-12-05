package com.morteza.hospital.service;

import com.morteza.hospital.enums.BedStatus;
import com.morteza.hospital.dto.RoomDTO;
import com.morteza.hospital.entity.Department;
import com.morteza.hospital.entity.Room;
import com.morteza.hospital.exception.DuplicateResourceException;
import com.morteza.hospital.exception.ResourceNotFoundException;
import com.morteza.hospital.repository.BedRepository;
import com.morteza.hospital.repository.DepartmentRepository;
import com.morteza.hospital.repository.RoomRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class RoomService {

    private final RoomRepository roomRepository;
    private final DepartmentRepository departmentRepository;
    private final BedRepository bedRepository;

    public RoomService(RoomRepository roomRepository,
                       DepartmentRepository departmentRepository,
                       BedRepository bedRepository) {
        this.roomRepository = roomRepository;
        this.departmentRepository = departmentRepository;
        this.bedRepository = bedRepository;
    }

    @Transactional
    public Room createRoom(Room room) {
        if (room == null) {
            throw new IllegalArgumentException("room must not be null");
        }
        Department department = findActiveDepartment(room.getDepartment());
        // نمونه‌ی جدید با بخش مدیریت‌شده؛ سازنده اعتبارسنجی و trim را انجام می‌دهد
        Room newRoom = new Room(room.getRoomNumber(), department, room.getFloor(), room.getRoomType());

        if (roomRepository.existsByRoomNumber(newRoom.getRoomNumber())) {
            throw new DuplicateResourceException("a room with this number already exists");
        }
        try {
            return roomRepository.save(newRoom);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateResourceException("a room with this number already exists");
        }
    }

    @Transactional
    public Room updateRoom(Long id, Room room) {
        if (room == null) {
            throw new IllegalArgumentException("room must not be null");
        }
        Room existing = getRoomById(id);
        Department target = resolveTargetDepartment(existing, room.getDepartment());

        String newNumber = room.getRoomNumber() == null ? null : room.getRoomNumber().trim();
        if (newNumber != null && !newNumber.equals(existing.getRoomNumber())
                && roomRepository.existsByRoomNumber(newNumber)) {
            throw new DuplicateResourceException("a room with this number already exists");
        }
        existing.updateRoomInfo(room.getRoomNumber(), target, room.getFloor(), room.getRoomType());
        try {
            return roomRepository.saveAndFlush(existing);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateResourceException("a room with this number already exists");
        }
    }

    public Room getRoomById(Long id) {
        return roomRepository.findById(Ids.require(id, "id"))
                .orElseThrow(() -> new ResourceNotFoundException("Room", id));
    }

    public List<Room> getRoomsByDepartment(Long departmentId) {
        if (!departmentRepository.existsById(Ids.require(departmentId, "departmentId"))) {
            throw new ResourceNotFoundException("Department", departmentId);
        }
        return roomRepository.findByDepartmentId(departmentId);
    }

    /** با کوئری COUNT؛ بدون لود همه‌ی تخت‌های اتاق. */
    public long getAvailableBedsCount(Long roomId) {
        if (!roomRepository.existsById(Ids.require(roomId, "roomId"))) {
            throw new ResourceNotFoundException("Room", roomId);
        }
        return bedRepository.countByRoomIdAndStatus(roomId, BedStatus.AVAILABLE);
    }

    // ---------- کمکی ----------

    private Department findActiveDepartment(Department department) {
        if (department == null || department.getId() == null) {
            throw new IllegalArgumentException("department must be an existing department");
        }
        Department managed = departmentRepository.findById(department.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Department", department.getId()));
        if (!managed.isActive()) {
            throw new IllegalStateException("department is not active");
        }
        return managed;
    }

    /** اگر بخش عوض نشده همان بخش فعلی پذیرفته می‌شود؛ بخش جدید باید فعال باشد. */
    private Department resolveTargetDepartment(Room existing, Department requested) {
        if (requested == null || requested.getId() == null) {
            throw new IllegalArgumentException("department must be an existing department");
        }
        if (requested.getId().equals(existing.getDepartment().getId())) {
            return existing.getDepartment();
        }
        return findActiveDepartment(requested);
    }

        public List<Room> getAllRooms() {
        return roomRepository.findAll();
    }

    @Transactional
    public Room createRoom(RoomDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("dto must not be null");
        }
        Department department = findActiveDepartment(dto.departmentId());
        Room room = new Room(dto.roomNumber(), department, dto.floor(), dto.roomType());

        if (roomRepository.existsByRoomNumber(room.getRoomNumber())) {
            throw new DuplicateResourceException("a room with this number already exists");
        }
        try {
            return roomRepository.save(room);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateResourceException("a room with this number already exists");
        }
    }

    @Transactional
    public Room updateRoom(Long id, RoomDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("dto must not be null");
        }
        Room existing = getRoomById(id);
        Department target = resolveTargetDepartment(existing, dto.departmentId());

        String newNumber = dto.roomNumber() == null ? null : dto.roomNumber().trim();
        if (newNumber != null && !newNumber.equals(existing.getRoomNumber())
                && roomRepository.existsByRoomNumber(newNumber)) {
            throw new DuplicateResourceException("a room with this number already exists");
        }
        existing.updateRoomInfo(dto.roomNumber(), target, dto.floor(), dto.roomType());
        try {
            return roomRepository.saveAndFlush(existing);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateResourceException("a room with this number already exists");
        }
    }

    // دو متد کمکی: به‌جای Department، شناسه می‌گیرند (همان‌هایی که در DoctorService نوشتیم)
    private Department findActiveDepartment(Long departmentId) {
        Department managed = departmentRepository.findById(Ids.require(departmentId, "departmentId"))
                .orElseThrow(() -> new ResourceNotFoundException("Department", departmentId));
        if (!managed.isActive()) {
            throw new IllegalStateException("department is not active");
        }
        return managed;
    }

    private Department resolveTargetDepartment(Room existing, Long requestedId) {
        Ids.require(requestedId, "departmentId");
        if (requestedId.equals(existing.getDepartment().getId())) {
            return existing.getDepartment();
        }
        return findActiveDepartment(requestedId);
    }
}