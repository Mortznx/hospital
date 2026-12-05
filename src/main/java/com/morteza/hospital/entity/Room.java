package com.morteza.hospital.entity;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import com.morteza.hospital.enums.RoomType;

/**
 * اتاق‌های بیمارستان. تخت‌ها بخشی از اتاق‌اند.
 */
@Entity
@Table(name = "rooms")
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_number", nullable = false, unique = true, length = 20)
    private String roomNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @Column(nullable = false)
    private Integer floor;

    @Enumerated(EnumType.STRING)
    @Column(name = "room_type", nullable = false, length = 20)
    private RoomType roomType;

    @OneToMany(mappedBy = "room", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Bed> beds = new ArrayList<>();

    /** الزامی برای JPA */
    protected Room() {
    }

    public Room(String roomNumber, Department department, Integer floor, RoomType roomType) {
        apply(roomNumber, department, floor, roomType);
    }

    // ---------- منطق دامنه ----------

    public void updateRoomInfo(String roomNumber, Department department,
                               Integer floor, RoomType roomType) {
        apply(roomNumber, department, floor, roomType);
    }

    public int getAvailableBedsCount() {
        return (int) beds.stream()
            .filter(bed -> bed.isAvailable())
            .count();
    }

    public void addBed(Bed bed) {
        if (bed == null) {
            throw new IllegalArgumentException("bed must not be null");
        }
        beds.add(bed);
        bed.setRoom(this);
    }

    // ---------- اعتبارسنجی ----------

    private void apply(String roomNumber, Department department,
                       Integer floor, RoomType roomType) {
        if (roomNumber == null || roomNumber.isBlank()) {
            throw new IllegalArgumentException("roomNumber must not be blank");
        }
        if (department == null || floor == null || roomType == null) {
            throw new IllegalArgumentException("department, floor and roomType must not be null");
        }
        this.roomNumber = roomNumber.trim();
        this.department = department;
        this.floor = floor;
        this.roomType = roomType;
    }

    // ---------- Getter ----------

    public Long getId() { return id; }
    public String getRoomNumber() { return roomNumber; }
    public Department getDepartment() { return department; }
    public Integer getFloor() { return floor; }
    public RoomType getRoomType() { return roomType; }

    public List<Bed> getBeds() {
        return Collections.unmodifiableList(beds);
    }

    // ---------- equals / hashCode / toString ----------

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Room other)) return false;
        return Objects.equals(roomNumber, other.roomNumber); // کلید طبیعی
    }

    @Override
    public int hashCode() {
        return Objects.hash(roomNumber);
    }

    @Override
    public String toString() {
        return "Room{id=" + id + ", number=" + roomNumber + ", type=" + roomType + "}";
    }
}