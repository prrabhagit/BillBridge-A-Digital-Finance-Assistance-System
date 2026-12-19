package com.billbridge.dto;

import com.billbridge.fraud.FraudFlag;
import java.util.List;
import java.util.UUID;

public record AdminBillDetailResponse(BillDetailResponse bill, ApplicantInfo applicant, List<FraudFlag> flags) {
    public record ApplicantInfo(UUID id, String displayName, String countryCode, String identityStatus) {}
}
