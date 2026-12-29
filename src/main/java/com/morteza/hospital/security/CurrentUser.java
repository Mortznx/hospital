package com.morteza.hospital.security;

public record CurrentUser(String username, String role,
                          boolean admin, boolean frontDesk, boolean doctor,
                          boolean finance, boolean clinical, boolean pharmacy,
                          boolean nurse,
                          boolean warehouse) {
}