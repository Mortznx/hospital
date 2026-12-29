package com.morteza.hospital.service;

final class Ids {

    private Ids() {
    }

    static Long require(Long id, String name) {
        if (id == null) {
            throw new IllegalArgumentException(name + " must not be null");
        }
        return id;
    }
}