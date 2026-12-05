package com.morteza.hospital.service;

import com.morteza.hospital.enums.AdmissionStatus;
import com.morteza.hospital.entity.Bed;
import com.morteza.hospital.enums.BedStatus;
import com.morteza.hospital.entity.Room;
import com.morteza.hospital.exception.DuplicateResourceException;
import com.morteza.hospital.exception.ResourceNotFoundException;
import com.morteza.hospital.repository.AdmissionRepository;
import com.morteza.hospital.repository.BedRepository;
import com.morteza.hospital.repository.RoomRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class BedService {

    private final BedRepository bedRepository;
    private final RoomRepository roomRepository;
    private final AdmissionRepository admissionRepository;

    public BedService(BedRepository bedRepository,
                      RoomRepository roomRepository,
                      AdmissionRepository admissionRepository) {
        this.bedRepository = bedRepository;
        this.roomRepository = roomRepository;
        this.admissionRepository = admissionRepository;
    }

    public List<Bed> getAllBeds() {
        return bedRepository.findAll();
    }

    @Transactional
    public Bed createBed(Long roomId, String bedNumber) {
        Room room = roomRepository.findById(Ids.require(roomId, "roomId"))
                .orElseThrow(() -> new ResourceNotFoundException("Room", roomId));

        Bed bed = new Bed(bedNumber); // اعتبارسنجی و trim
        if (bedRepository.existsByRoomIdAndBedNumber(roomId, bed.getBedNumber())) {
            throw new DuplicateResourceException("this bed number already exists in the room");
        }
        room.addBed(bed);
        try {
            return bedRepository.saveAndFlush(bed);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateResourceException("this bed number already exists in the room");
        }
    }

    public Bed getBedById(Long id) {
        return bedRepository.findById(Ids.require(id, "id"))
                .orElseThrow(() -> new ResourceNotFoundException("Bed", id));
    }

    public List<Bed> getAvailableBeds() {
        return bedRepository.findByStatus(BedStatus.AVAILABLE);
    }

    public List<Bed> getBedsByRoom(Long roomId) {
        if (!roomRepository.existsById(Ids.require(roomId, "roomId"))) {
            throw new ResourceNotFoundException("Room", roomId);
        }
        return bedRepository.findByRoomId(roomId);
    }

    @Transactional
    public Bed setBedUnderMaintenance(Long id) {
        Bed bed = getBedById(id);
        bed.setUnderMaintenance(); // تخت اشغال‌شده را Entity رد می‌کند
        return bed;
    }

    /**
     * آزادسازی دستی (مثلاً پایان تعمیرات). تختی که بستری فعال دارد با این متد
     * آزاد نمی‌شود؛ آزادسازی آن فقط از مسیر ترخیص یا انتقال انجام می‌شود.
     */
    @Transactional
    public Bed releaseBed(Long id) {
        Bed bed = getBedById(id);
        if (admissionRepository.findByBedIdAndStatus(id, AdmissionStatus.ADMITTED).isPresent()) {
            throw new IllegalStateException(
                    "bed has an active admission; discharge or transfer the patient instead");
        }
        bed.release();
        return bed;
    }
}