package com.devinhy.Buyad_Platform.auth.dto;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CompleteProfileRequest {

    @NotBlank(message = "Country is required")
    private String country;

    @NotBlank(message = "Organisation type is required")
    private String organisationType;

    @Size(max = 255)
    private String website;
}
