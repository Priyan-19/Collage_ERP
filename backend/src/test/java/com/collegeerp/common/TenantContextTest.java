package com.collegeerp.common;

import com.collegeerp.common.exception.TenantMissingException;
import com.collegeerp.common.tenant.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TenantContextTest {

    @AfterEach
    void cleanup() {
        TenantContext.clear();
    }

    @Test
    void setGetAndClearWorkProperly() {
        UUID collegeId = UUID.randomUUID();
        TenantContext.setCollegeId(collegeId);

        assertThat(TenantContext.getCollegeId()).isEqualTo(collegeId);
        assertThat(TenantContext.requireCollegeId()).isEqualTo(collegeId);

        TenantContext.clear();
        assertThat(TenantContext.getCollegeId()).isNull();
    }

    @Test
    void requireCollegeIdThrowsWhenMissing() {
        TenantContext.clear();
        assertThatThrownBy(TenantContext::requireCollegeId)
                .isInstanceOf(TenantMissingException.class)
                .hasMessageContaining("Active college context is required");
    }
}