package com.billbridge.repository;

import com.billbridge.entity.DonorProfile;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DonorProfileRepository extends JpaRepository<DonorProfile, UUID> {}

