package com.morteza.hospital.controller;

import com.morteza.hospital.dto.EquipmentSearchResult;
import com.morteza.hospital.service.EquipmentService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;


@RestController
@RequestMapping("/equipments")
public class EquipmentController {

    private static final String CAN_SEARCH = "hasAnyRole('ADMIN','NURSE')";

    private final EquipmentService equipmentService;

    public EquipmentController(EquipmentService equipmentService) {
        this.equipmentService = equipmentService;
    }

    @GetMapping("/search")
    @PreAuthorize(CAN_SEARCH)
    public List<EquipmentSearchResult> search(@RequestParam(required = false) String q) {
        return equipmentService.search(q);
    }
}
