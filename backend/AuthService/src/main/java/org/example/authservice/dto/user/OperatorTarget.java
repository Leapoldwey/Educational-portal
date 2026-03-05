package org.example.authservice.dto.user;

import org.example.authservice.entity.User;

public record OperatorTarget(User operator, User target) {
}
