package org.example.authservice.service.impl;

import org.example.authservice.exception.BusinessException;
import org.example.authservice.exception.ErrorCode;
import org.example.authservice.service.TokenHandler;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class TokenHandlerRegistry {
    private final ApplicationContext ctx;
    private volatile Map<String, TokenHandler> handlers;

    public TokenHandlerRegistry(ApplicationContext ctx) {
        this.ctx = ctx;
    }

    private void initIfNeeded() {
        if (handlers == null) {
            synchronized (this) {
                if (handlers == null) {
                    Map<String, TokenHandler> beans = ctx.getBeansOfType(TokenHandler.class);
                    handlers = beans.values().stream()
                            .collect(Collectors.toUnmodifiableMap(TokenHandler::getType, Function.identity()));
                }
            }
        }
    }

    public TokenHandler get(String type) {
        initIfNeeded();
        TokenHandler h = handlers.get(type);
        if (h == null) {
            throw new BusinessException(ErrorCode.HANDLE_NOT_FOUND, type);
        }

        return h;
    }
}
