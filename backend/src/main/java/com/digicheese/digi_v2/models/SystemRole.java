package com.digicheese.digi_v2.models;

import java.util.Arrays;

public enum SystemRole {
    ADMIN,
    OP_COLIS,
    OP_STOCK;

    public static boolean isSystemRole(String roleLabel) {
        return Arrays.stream(values()).anyMatch(systemRole -> systemRole.name().equals(roleLabel));
    }
}
