package com.morteza.hospital.entity;

import jakarta.persistence.*;
import com.morteza.hospital.enums.BedStatus;
import com.morteza.hospital.exception.BedUnavailableException;
/**
 * تخت بیمارستان. تغییر وضعیت فقط از مسیرهای مجاز انجام می‌شود.
 */
@Entity
@Table(name = "beds",
       uniqueConstraints = @UniqueConstraint(columnNames = {"room_id", "bed_number"}))
public class Bed {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "bed_number", nullable = false, length = 10)
    private String bedNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BedStatus status = BedStatus.AVAILABLE;

    /** قفل خوش‌بینانه: جلوگیری از اشغال هم‌زمان یک تخت توسط دو نفر */
    @Version
    private Long version;

    /** الزامی برای JPA */
    protected Bed() {
    }

    public Bed(String bedNumber) {
        if (bedNumber == null || bedNumber.isBlank()) {
            throw new IllegalArgumentException("bedNumber must not be blank");
        }
        this.bedNumber = bedNumber.trim();
    }

    // ---------- منطق دامنه ----------

    public void occupy() {
        if (status != BedStatus.AVAILABLE) {
            throw new BedUnavailableException();
        }
        status = BedStatus.OCCUPIED;
    }

    /** آزاد کردن تخت (پس از ترخیص/جابه‌جایی یا پایان تعمیرات) */
    public void release() {
        if (status == BedStatus.AVAILABLE) {
            throw new IllegalStateException("bed is already available");
        }
        status = BedStatus.AVAILABLE;
    }

    public void setUnderMaintenance() {
        if (status == BedStatus.OCCUPIED) {
            throw new IllegalStateException("occupied bed cannot go under maintenance");
        }
        status = BedStatus.MAINTENANCE;
    }

    public boolean isAvailable() {
        return status == BedStatus.AVAILABLE;
    }

    /** فقط برای هماهنگی رابطه توسط Room (package-private). */
    void setRoom(Room room) {
        this.room = room;
    }

    // ---------- Getter ----------

    public Long getId() { return id; }
    public String getBedNumber() { return bedNumber; }
    public Room getRoom() { return room; }
    public BedStatus getStatus() { return status; }

    @Override
    public String toString() {
        return "Bed{id=" + id + ", number=" + bedNumber + ", status=" + status + "}";
    }
}