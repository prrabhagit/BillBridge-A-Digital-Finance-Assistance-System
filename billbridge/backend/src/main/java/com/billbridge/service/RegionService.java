package com.billbridge.service;

import com.billbridge.audit.AuditService;
import com.billbridge.dto.CountryResponse;
import com.billbridge.dto.CreateRegionRequest;
import com.billbridge.dto.RegionResponse;
import com.billbridge.entity.Region;
import com.billbridge.exception.ApiException;
import com.billbridge.mapper.UserMapper;
import com.billbridge.repository.RegionRepository;
import com.billbridge.util.ClientInfo;
import com.billbridge.util.CountryCurrency;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RegionService {

    private final RegionRepository regions;
    private final UserMapper mapper;
    private final AuditService audit;

    /** Every ISO country with the currency its residents will use. Computed from the JDK, not hardcoded. */
    public List<CountryResponse> listCountries() {
        return CountryCurrency.allCountries().stream()
                .flatMap(code -> CountryCurrency.currencyFor(code).stream()
                        .map(cur -> new CountryResponse(code, CountryCurrency.displayName(code), cur)))
                .sorted(Comparator.comparing(CountryResponse::name))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RegionResponse> listRegions(String countryCode) {
        if (!CountryCurrency.isValidCountry(countryCode)) {
            throw ApiException.badRequest("UNSUPPORTED_COUNTRY", "Unsupported country code");
        }
        return regions.findByCountryCodeAndActiveTrueOrderByNameAsc(countryCode.toUpperCase(Locale.ROOT))
                .stream().map(mapper::toResponse).toList();
    }

    @Transactional
    public RegionResponse create(UUID adminId, CreateRegionRequest req, ClientInfo client) {
        String country = req.countryCode().toUpperCase(Locale.ROOT);
        if (!CountryCurrency.isValidCountry(country)) {
            throw ApiException.badRequest("UNSUPPORTED_COUNTRY", "Unsupported country code");
        }
        String code = req.code().trim().toUpperCase(Locale.ROOT);
        if (regions.existsByCountryCodeAndCode(country, code)) {
            throw ApiException.conflict("REGION_EXISTS", "Region already exists for this country");
        }
        Region r = new Region();
        r.setCountryCode(country);
        r.setCode(code);
        r.setName(req.name().trim());
        regions.save(r);
        audit.record(adminId, "REGION_CREATED", "REGION", r.getId().toString(),
                Map.of("country", country, "code", code), client.ip());
        return mapper.toResponse(r);
    }
}
