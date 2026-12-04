package com.collegeerp.common.tenant;

import com.collegeerp.common.exception.TenantMissingException;

import java.util.UUID;

public final class TenantContext {

    private static final ThreadLocal<UUID> CURRENT_COLLEGE_ID = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void setCollegeId(UUID collegeId) {
        if (collegeId == null) {
            CURRENT_COLLEGE_ID.remove();
        } else {
            CURRENT_COLLEGE_ID.set(collegeId);
        }
    }

    public static UUID getCollegeId() {
        return CURRENT_COLLEGE_ID.get();
    }

    public static UUID requireCollegeId() {
        UUID collegeId = CURRENT_COLLEGE_ID.get();
        if (collegeId == null) {
            throw new TenantMissingException("TENANT_CONTEXT_MISSING", "Active college context is required");
        }
        return collegeId;
    }

    public static void clear() {
        CURRENT_COLLEGE_ID.remove();
    }
}