package com.billbridge.repository;
package com.billbridge.repository;

import com.billbridge.entity.Region;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RegionRepository extends JpaRepository<Region, UUID> {
    List<Region> findByCountryCodeAndActiveTrueOrderByNameAsc(String countryCode);
    Optional<Region> findByIdAndActiveTrue(UUID id);
    boolean existsByCountryCodeAndCode(String countryCode, String code);
}