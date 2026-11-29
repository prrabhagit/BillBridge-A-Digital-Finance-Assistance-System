package com.billbridge.dto;
import java.util.UUID;


public record RegionResponse(UUID id, String countryCode,String code, String name){}
