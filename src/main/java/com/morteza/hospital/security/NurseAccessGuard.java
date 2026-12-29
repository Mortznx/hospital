package com.morteza.hospital.security;

import com.morteza.hospital.enums.UserRole;
import com.morteza.hospital.service.NurseService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;


@Component
public class NurseAccessGuard {

    private final NurseService nurseService;

    public NurseAccessGuard(NurseService nurseService) {
        this.nurseService = nurseService;
    }

    /** اگر کاربر پرستار باشد و این بیمار از بیمارانِ او نباشد، ۴۰۳ می‌دهد. */
    public void assertCanSeePatient(CustomUserDetails me, Long patientId) {
        if (!isNurse(me)) {
            return;
        }
        Long nurseId = nurseService.nurseIdOf(me.getUsername());
        if (nurseId == null || !nurseService.isNurseOfPatient(nurseId, patientId)) {
            throw new AccessDeniedException("این بیمار به شما سپرده نشده است.");
        }
    }

    /** نام کامل پرستارِ کاربر واردشده (برای عنوان صفحه‌ی کاردکس)؛ برای غیرپرستار نام کاربری. */
    public String nurseNameOf(CustomUserDetails me) {
        if (!isNurse(me)) {
            return (me != null) ? me.getUsername() : null;
        }
        var nurse = nurseService.findByUsername(me.getUsername());
        return (nurse != null) ? nurse.getFullName() : me.getUsername();
    }

    /** شناسه‌ی پرستارِ کاربر واردشده؛ برای غیرپرستار {@code null}. */
    public Long nurseIdOf(CustomUserDetails me) {
        return isNurse(me) ? nurseService.nurseIdOf(me.getUsername()) : null;
    }

    public boolean isNurse(CustomUserDetails me) {
        return me != null && me.getRole() == UserRole.NURSE;
    }
}
