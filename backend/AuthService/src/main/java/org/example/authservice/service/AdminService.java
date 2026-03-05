package org.example.authservice.service;

import java.util.Set;
import java.util.UUID;

public interface AdminService {
    void changeRoles(UUID operatorId, UUID targetUserId, Set<String> roles);

    void grantRole(UUID operatorId, UUID targetId, String roleName);

    void revokeRole(UUID operatorId, UUID targetId, String roleName);

    void transferSuperAdmin(UUID operatorId, UUID targetUserId);

    void confirmTransferSuperAdmin(UUID operatorId, UUID targetUserId);

    void enableUser(UUID operatorId, UUID userId);

    void disableUser(UUID operatorId, UUID userId);

    void softDeleteUser(UUID operatorId, UUID userId);

    void hardDeleteUser(UUID operatorId, UUID userId);
}
