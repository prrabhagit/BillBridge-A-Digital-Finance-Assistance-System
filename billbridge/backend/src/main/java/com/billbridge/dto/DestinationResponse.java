package com.billbridge.dto;

import com.billbridge.entity.PaymentDestinationStatus;
import com.billbridge.entity.PaymentDestinationType;
import java.util.UUID;

/** The account reference is always masked (last 4 characters only). */
public record DestinationResponse(UUID id, PaymentDestinationType type, String billerName,
                                  String accountReferenceMasked, PaymentDestinationStatus status, String disclosureText) {}
