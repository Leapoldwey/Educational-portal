package org.example.authservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.authservice.dto.role.CreatingRole;
import org.example.authservice.dto.role.RoleDto;
import org.example.authservice.dto.role.UpdatingRole;
import org.example.authservice.security.SecurityConfig;
import org.example.authservice.service.RoleService;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Import(SecurityConfig.class)
@WebMvcTest(controllers = RoleController.class)
class RoleControllerTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private RoleService roleService;
    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    void createRole_success_callsService() throws Exception {
        // given
        CreatingRole creatingRole = new CreatingRole("ROLE_X");

        //when / then
        mvc.perform(post("/api/v1/roles")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_SUPERADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(creatingRole)))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("role ROLE_X is created")));
        verify(roleService).create(any(CreatingRole.class));
    }

    @Test
    void updateRole_success_callsService() throws Exception {
        //given
        UUID id = UUID.randomUUID();
        UpdatingRole updatingRole = new UpdatingRole("ROLE_NEW");

        //when / then
        mvc.perform(put("/api/v1/roles/" + id)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_SUPERADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatingRole)))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("is updated")));
        verify(roleService).update(eq(id), any(UpdatingRole.class));
    }

    @Test
    void findAllRoles_exists_returnsPage() throws Exception {
        // given
        Pageable pageable = PageRequest.of(0, 20);
        RoleDto roleDto = new RoleDto(UUID.randomUUID(), "A");
        Page<RoleDto> page = new PageImpl<>(List.of(roleDto), pageable, 1);
        when(roleService.findAll(any(Pageable.class))).thenReturn(page);

        //when //then
        mvc.perform(get("/api/v1/roles").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_SUPERADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("A"));

        verify(roleService).findAll(any(Pageable.class));
    }

    @Test
    void findById_and_delete() throws Exception {
        //given
        UUID id = UUID.randomUUID();
        RoleDto dto = new RoleDto(id, "R");
        when(roleService.findById(id)).thenReturn(dto);

        //when / then
        mvc.perform(get("/api/v1/roles/" + id).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_SUPERADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("R"));
        mvc.perform(delete("/api/v1/roles/" + id).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_SUPERADMIN"))))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("is deleted")));
        verify(roleService).findById(id);
        verify(roleService).delete(id);
    }
}