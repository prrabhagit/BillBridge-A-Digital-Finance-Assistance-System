package com.billbridge.repository;

import com.billbridge.entity.ApplicantProfile;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicantProfileRepository extends JpaRepository<ApplicantProfile, UUID> {}
