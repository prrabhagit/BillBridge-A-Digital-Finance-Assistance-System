package com.billbridge.mapper;

import com.billbridge.dto.RegionResponse;
import com.billbridge.dto.UserResponse;
import com.billbridge.entity.Region;
import com.billbridge.entity.User;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public UserResponse toResponse(User u) {
        return toResponse(u, null, null, null);
    }

    public UserResponse toResponse(User u, Boolean anonymousByDefault, Boolean shareStoryConsent, Boolean publicRegionVisible) {
        return new UserResponse(u.getId(), u.getEmail(), u.getDisplayName(), u.getCountryCode(), u.getCurrencyCode(),
                toResponse(u.getRegion()),
                u.getRoles().stream().map(r -> r.getName().name()).collect(Collectors.toCollection(TreeSet::new)),
                u.isEmailVerified(), u.getIdentityStatus().name(),
                anonymousByDefault, shareStoryConsent, publicRegionVisible, u.getCreatedAt());
    }

    public RegionResponse toResponse(Region r) {
        return r == null ? null : new RegionResponse(r.getId(), r.getCountryCode(), r.getCode(), r.getName());
    }
}
