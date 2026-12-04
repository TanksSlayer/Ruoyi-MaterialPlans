package com.tanksslayer.purchase.model;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class PurchasePlanRequest {
    @NotBlank private String title;
    @NotBlank private String department;
    @NotBlank private String applicant;
    @NotNull @DecimalMin("0.00") private BigDecimal budget;
    @NotBlank private String detail;
    private String attachmentUrl;
}
