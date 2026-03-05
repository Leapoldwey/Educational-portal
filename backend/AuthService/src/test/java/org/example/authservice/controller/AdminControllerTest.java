package org.example.authservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.authservice.dto.role.ChangeRolesRequest;
import org.example.authservice.dto.role.GrantRoleRequest;
import org.example.authservice.dto.role.RevokeRoleRequest;
import org.example.authservice.dto.role.TransferSuperAdmin;
import org.example.authservice.security.SecurityConfig;
import org.example.authservice.service.AdminService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(SecurityConfig.class)
@WebMvcTest(controllers = AdminController.class)
class AdminControllerTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AdminService adminService;
    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    void changeRoles_success_callsService() throws Exception {
        // given
        UUID operatorId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        ChangeRolesRequest request = new ChangeRolesRequest(targetUserId, Set.of("ROLE_A","ROLE_B"));

        // when / then
        mvc.perform(post("/api/v1/admin/roles/change")
                        .with(jwt()
                                .jwt(jwt -> jwt.claim("sub", operatorId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_SUPERADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
        verify(adminService).changeRoles(eq(operatorId), eq(targetUserId), eq(request.roles()));
    }

    @Test
    void grantRole_success_callsService() throws Exception {
        // given
        UUID operatorId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        GrantRoleRequest request = new GrantRoleRequest(targetUserId, "ROLE_X");

        // when / then
        mvc.perform(post("/api/v1/admin/roles/grant")
                        .with(jwt()
                                .authorities(new SimpleGrantedAuthority("ROLE_SUPERADMIN"))
                                .jwt(jwt -> jwt.claim("sub", operatorId.toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        verify(adminService).grantRole(eq(operatorId), eq(targetUserId), eq("ROLE_X"));
    }

    @Test
    void transferSuper_accepts_and_callsService() throws Exception {
        // given
        UUID operatorId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        TransferSuperAdmin request = new TransferSuperAdmin(operatorId, targetUserId);

        // when / then
        mvc.perform(post("/api/v1/admin/transfer-super")
                        .with(jwt()
                                .authorities(new SimpleGrantedAuthority("ROLE_SUPERADMIN"))
                                .jwt(jwt -> jwt.claim("sub", operatorId.toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isAccepted());

        verify(adminService).transferSuperAdmin(eq(operatorId), eq(targetUserId));
    }

    @Test
    void revokeRole_callsService() throws Exception {
        // given
        UUID operatorId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        RevokeRoleRequest request = new RevokeRoleRequest(targetUserId, "ROLE_Y");

        // when / then
        mvc.perform(post("/api/v1/admin/roles/revoke")
                        .with(jwt()
                                .authorities(new SimpleGrantedAuthority("ROLE_SUPERADMIN"))
                                .jwt(jwt -> jwt.claim("sub", operatorId.toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        verify(adminService).revokeRole(eq(operatorId), eq(targetUserId), eq("ROLE_Y"));
    }

    @Test
    void enableDisable_DelSoftHard_callsMethods() throws Exception {
        // given
        UUID operatorId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        // when / then
        mvc.perform(post("/api/v1/admin/enable/" + userId)
                        .with(jwt()
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))
                                .jwt(jwt -> jwt.claim("sub", operatorId.toString()))))
                .andExpect(status().isOk());
        verify(adminService).enableUser(eq(operatorId), eq(userId));

        mvc.perform(post("/api/v1/admin/disable/" + userId)
                        .with(jwt()
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))
                                .jwt(jwt -> jwt.claim("sub", operatorId.toString()))))
                .andExpect(status().isOk());
        verify(adminService).disableUser(eq(operatorId), eq(userId));

        mvc.perform(post("/api/v1/admin/soft-delete/" + userId)
                        .with(jwt()
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))
                                .jwt(jwt -> jwt.claim("sub", operatorId.toString()))))
                .andExpect(status().isOk());
        verify(adminService).softDeleteUser(eq(operatorId), eq(userId));

        mvc.perform(post("/api/v1/admin/hard-delete/" + userId)
                        .with(jwt()
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))
                                .jwt(jwt -> jwt.claim("sub", operatorId.toString()))))
                .andExpect(status().isOk());
        verify(adminService).hardDeleteUser(eq(operatorId), eq(userId));
    }
}