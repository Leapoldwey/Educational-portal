package org.example.authservice.dto.role;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.example.authservice.entity.Role;
import org.example.authservice.entity.User;

public record TransferDto(User operator,
                          User target,
                          @JsonProperty("super_role")
                          Role superRole) { }
