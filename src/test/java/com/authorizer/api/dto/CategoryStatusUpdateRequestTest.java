package com.authorizer.api.dto;

import com.authorizer.domain.CategoryStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CategoryStatusUpdateRequestTest {

    @Test
    void shouldDeserializeValidRequestBodyWithActiveStatus() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        String json = "{\"status\":\"ACTIVE\"}";

        CategoryStatusUpdateRequest request = mapper.readValue(json, CategoryStatusUpdateRequest.class);

        assertThat(request.status()).isEqualTo(CategoryStatus.ACTIVE);
    }

    @Test
    void shouldDeserializeValidRequestBodyWithInactiveStatus() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        String json = "{\"status\":\"INACTIVE\"}";

        CategoryStatusUpdateRequest request = mapper.readValue(json, CategoryStatusUpdateRequest.class);

        assertThat(request.status()).isEqualTo(CategoryStatus.INACTIVE);
    }

    @Test
    void shouldFailValidationWhenStatusIsNull() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        String json = "{\"status\":null}";

        CategoryStatusUpdateRequest request = mapper.readValue(json, CategoryStatusUpdateRequest.class);

        assertThat(request.status()).isNull();
    }
}
