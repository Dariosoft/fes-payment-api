package com.friendlyeshop.payment.exception;

import static org.assertj.core.api.Assertions.assertThat;

import com.friendlyeshop.payment.model.dto.ErrorResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class ApiExceptionHandlerTest {

    @Test
    void mapsPublishFailuresToServiceUnavailable() {
        ResponseEntity<ErrorResponse> response =
                new ApiExceptionHandler().handlePublishFailure(new PaymentPublishException("boom"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message()).isEqualTo("boom");
    }
}
