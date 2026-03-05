package org.example.scheduleservice.config;

import org.example.scheduleservice.enums.ActorType;
import org.example.scheduleservice.exception.BusinessException;
import org.example.scheduleservice.exception.ErrorCode;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ActorContextResolver {

    public void validate(Jwt jwt, ActorType actorType) {
        List<String> roles = jwt.getClaimAsStringList("roles");

        if (actorType == ActorType.STUDENT && !roles.contains("ROLE_STUDENT")) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }

        if (actorType == ActorType.TUTOR && !roles.contains("ROLE_TUTOR")) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }
    }
}
