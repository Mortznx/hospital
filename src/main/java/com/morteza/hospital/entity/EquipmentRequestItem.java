package com.morteza.hospital.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** یک ردیف از درخواست تجهیزات: کدام تجهیزات، چه تعداد. */
@Entity
@Table(name = "equipment_request_items")
public class EquipmentRequestItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id", nullable = false, updatable = false)
    private EquipmentRequest request;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipment_id", nullable = false, updatable = false)
    private Equipment equipment;

    @Column(nullable = false)
    private Integer quantity;

    /** الزامی برای JPA */
    protected EquipmentRequestItem() {
    }

    EquipmentRequestItem(EquipmentRequest request, Equipment equipment, int quantity) {
        if (request == null || equipment == null) {
            throw new IllegalArgumentException("request and equipment must not be null");
        }
        if (quantity < 1) {
            throw new IllegalArgumentException("تعداد درخواستی باید حداقل ۱ باشد.");
        }
        this.request = request;
        this.equipment = equipment;
        this.quantity = quantity;
    }

    public Long getId() { return id; }
    public EquipmentRequest getRequest() { return request; }
    public Equipment getEquipment() { return equipment; }
    public Integer getQuantity() { return quantity; }

    @Override
    public String toString() {
        return "EquipmentRequestItem{equipment=" + equipment.getName() + ", quantity=" + quantity + "}";
    }
}
