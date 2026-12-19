package com.billbridge.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Currency, country and region are taken from the applicant's account, never from the request. */
public record CreateBillRequest(
        @NotNull Short categoryId,
        @NotBlank @Size(min = 5, max = 160) String title,
        @Size(max = 2000) String description,
        @NotNull @DecimalMin("1.00") @Digits(integer = 15, fraction = 2) BigDecimal amountRequested,
        @NotNull @Future LocalDate dueDate,
        boolean shareStoryPublicly,
        @NotNull @Valid PaymentDestinationInput destination) {}
