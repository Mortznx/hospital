package com.morteza.hospital.controller;

import com.morteza.hospital.dto.DepartmentDTO;
import com.morteza.hospital.dto.RoomBedDTO;
import com.morteza.hospital.dto.RoomDTO;
import com.morteza.hospital.entity.Admission;
import com.morteza.hospital.entity.Bed;
import com.morteza.hospital.entity.Room;
import com.morteza.hospital.enums.RoomType;
import com.morteza.hospital.exception.DuplicateResourceException;
import com.morteza.hospital.mapper.DepartmentMapper;
import com.morteza.hospital.mapper.RoomMapper;
import com.morteza.hospital.service.AdmissionService;
import com.morteza.hospital.service.BedService;
import com.morteza.hospital.service.DepartmentService;
import com.morteza.hospital.service.RoomService;
import jakarta.validation.Valid;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.function.Function;
import java.util.Map;

@Controller
@RequestMapping("/rooms")
public class RoomController {

    /** مشاهده برای همه‌ی کاربران واردشده؛ تغییر فقط برای مدیر. */
    private static final String CAN_MODIFY = "hasRole('ADMIN')";

    private final RoomService roomService;
    private final BedService bedService;
    private final DepartmentService departmentService;
    private final RoomMapper roomMapper;
    private final DepartmentMapper departmentMapper;
    private final AdmissionService admissionService;

    public RoomController(RoomService roomService,
                          BedService bedService,
                          DepartmentService departmentService,
                          AdmissionService admissionService,
                          RoomMapper roomMapper,
                          DepartmentMapper departmentMapper) {
        this.roomService = roomService;
        this.bedService = bedService;
        this.departmentService = departmentService;
        this.admissionService = admissionService;
        this.roomMapper = roomMapper;
        this.departmentMapper = departmentMapper;
    }

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    // ---------- فهرست و جزئیات ----------

    @GetMapping
    public String listRooms(@RequestParam(required = false) Long departmentId, Model model) {
        List<Room> rooms = (departmentId != null)
                ? roomService.getRoomsByDepartment(departmentId)
                : roomService.getAllRooms();

        model.addAttribute("rooms", rooms.stream()
                .map(roomMapper::toDto)
                .sorted(Comparator.comparing(RoomDTO::roomNumber))
                .toList());
        model.addAttribute("departments", allDepartments());   // برای فیلتر بخش
        model.addAttribute("departmentId", departmentId);
        return "rooms/list";
    }

    @GetMapping("/{id}")
    public String showRoomDetails(@PathVariable Long id, Model model) {
        model.addAttribute("roomForm", populateDetails(model, id));
        return "rooms/details";
    }

    // ---------- ثبت ----------

    @GetMapping("/new")
    @PreAuthorize(CAN_MODIFY)
    public String showCreateRoomForm(Model model) {
        model.addAttribute("roomForm", RoomDTO.empty());
        populateFormOptions(model);
        return "rooms/form";
    }

    @PostMapping
    @PreAuthorize(CAN_MODIFY)
    public String createRoom(@Valid @ModelAttribute("roomForm") RoomDTO dto,
                             BindingResult result,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        if (!result.hasErrors()) {
            try {
                Room saved = roomService.createRoom(dto);
                redirectAttributes.addFlashAttribute("successMessage", "اتاق با موفقیت ثبت شد.");
                return "redirect:/rooms/" + saved.getId();
            } catch (DuplicateResourceException | IllegalArgumentException | IllegalStateException e) {
                result.reject("room.invalid", e.getMessage());   // شماره‌ی تکراری یا بخش غیرفعال
            }
        }
        populateFormOptions(model);
        return "rooms/form";
    }

    // ---------- ویرایش (فرم در صفحه‌ی جزئیات) ----------

    @PostMapping("/{id}")
    @PreAuthorize(CAN_MODIFY)
    public String updateRoom(@PathVariable Long id,
                             @Valid @ModelAttribute("roomForm") RoomDTO dto,
                             BindingResult result,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        if (!result.hasErrors()) {
            try {
                roomService.updateRoom(id, dto);
                redirectAttributes.addFlashAttribute("successMessage", "اطلاعات اتاق به‌روزرسانی شد.");
                return "redirect:/rooms/" + id;
            } catch (DuplicateResourceException | IllegalArgumentException | IllegalStateException e) {
                result.reject("room.invalid", e.getMessage());
            }
        }
        populateDetails(model, id);
        return "rooms/details";
    }

    // ---------- کمکی ----------

    /** مدل صفحه‌ی جزئیات را می‌سازد و DTO اتاق را برای پر کردن فرم برمی‌گرداند. */
        /** مدل صفحه‌ی جزئیات را می‌سازد و DTO اتاق را برای پر کردن فرم برمی‌گرداند. */
    private RoomDTO populateDetails(Model model, Long id) {
        RoomDTO room = roomMapper.toDto(roomService.getRoomById(id));
        model.addAttribute("room", room);
        model.addAttribute("roomId", id);

        List<Bed> roomBeds = bedService.getBedsByRoom(id);
        Map<Long, Admission> occupancy = admissionService.getActiveAdmissionsByBedIds(
                        roomBeds.stream().map(Bed::getId).toList()).stream()
                .collect(Collectors.toMap(a -> a.getBed().getId(), Function.identity()));

        List<RoomBedDTO> beds = roomBeds.stream()
                .sorted(Comparator.comparing(Bed::getBedNumber))
                .map(b -> {
                    Admission a = occupancy.get(b.getId());
                    return new RoomBedDTO(
                            b.getId(), b.getBedNumber(), b.getStatus(),
                            a != null ? a.getId() : null,
                            a != null ? a.getPatient().getId() : null,
                            a != null ? a.getPatient().getFullName() : null,
                            a != null ? a.getPatient().getPatientCode() : null);
                })          // ← این آکولاد لیبدا را می‌بندد
                .toList();
        model.addAttribute("beds", beds);
        model.addAttribute("availableBedsCount", roomService.getAvailableBedsCount(id));
        populateFormOptions(model);
        return room;        // ← حتماً باید باشد؛ این همان چیزی است که کامپایلر می‌خواهد
    }                       // ← آکولاد پایانی خودِ متد

    private void populateFormOptions(Model model) {
        model.addAttribute("departments", allDepartments());   // قالب بخش غیرفعال را غیرقابل‌انتخاب می‌کند
        model.addAttribute("roomTypes", RoomType.values());
    }

    private List<DepartmentDTO> allDepartments() {
        return departmentService.getAllDepartments().stream()
                .map(departmentMapper::toDto)
                .toList();
    }
}