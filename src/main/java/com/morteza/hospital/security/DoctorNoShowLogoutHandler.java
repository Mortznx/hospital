package com.morteza.hospital.security;

import com.morteza.hospital.enums.UserRole;
import com.morteza.hospital.service.AppointmentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;

@Component
public class DoctorNoShowLogoutHandler implements LogoutHandler {

    private static final Logger log = LoggerFactory.getLogger(DoctorNoShowLogoutHandler.class);

    private final AppointmentService appointmentService;

    public DoctorNoShowLogoutHandler(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @Override
    public void logout(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails me)) {
            return;
        }
        if (me.getRole() != UserRole.DOCTOR || me.getDoctorId() == null) {
            return;
        }
        try {
            int n = appointmentService.autoNoShowShiftAppointments(me.getDoctorId());
            if (n > 0) {
                log.info("Auto-marked {} appointment(s) as NO_SHOW for doctor id {} on logout",
                        n, me.getDoctorId());
            }
        } catch (RuntimeException e) {
            log.error("Failed to auto-mark missed appointments for doctor id " + me.getDoctorId(), e);
        }
    }
}