package org.example.authservice.dto;

import java.util.Map;

public record ConfirmRequest(String token,
                             String type,
                             Map<String,String> params) {}
