package org.example.authservice.service;

import org.example.authservice.entity.UserToken;

import java.util.Map;

public interface TokenHandler {
    String getType();

    void handleConfirm(UserToken token, Map<String,String> params);
}
