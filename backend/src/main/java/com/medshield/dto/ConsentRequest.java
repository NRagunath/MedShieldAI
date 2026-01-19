package com.medshield.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConsentRequest {

    @NotBlank(message = "Consent type is required")
    private String consentType;

    @NotNull(message = "Granted status is required")
    private Boolean granted;

    private Map<String, Object> consentDetails;

    private LocalDateTime expiresAt;
}
