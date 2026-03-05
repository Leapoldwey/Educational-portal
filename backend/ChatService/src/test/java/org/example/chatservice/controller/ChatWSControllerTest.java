package org.example.chatservice.controller;

import org.example.chatservice.dto.message.ReadReceiptDto;
import org.example.chatservice.dto.message.SendMessageRequest;
import org.example.chatservice.dto.message.TypingDto;
import org.example.chatservice.service.ChatWSService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.security.Principal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatWSControllerTest {
    @Mock
    private ChatWSService chatWSService;

    @InjectMocks
    private ChatWSController chatWSController;

    @Test
    void sendMessage_validPrincipal_callsService() {
        // given
        UUID userId = UUID.randomUUID();
        Principal principal = mock(Principal.class);
        when(principal.getName()).thenReturn(userId.toString());
        SendMessageRequest request = mock(SendMessageRequest.class);

        // when
        chatWSController.sendMessage(request, principal);

        // then
        verify(chatWSService, times(1)).saveMessage(request, userId);
        verifyNoMoreInteractions(chatWSService);
    }

    @Test
    void sendMessage_invalidUUID_throwsException() {
        // given
        Principal principal = mock(Principal.class);
        when(principal.getName()).thenReturn("not-a-uuid");
        SendMessageRequest request = mock(SendMessageRequest.class);

        // when / then
        assertThatThrownBy(() -> chatWSController.sendMessage(request, principal))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(chatWSService);
    }

    @Test
    void typing_validPrincipal_callsService() {
        // given
        UUID userId = UUID.randomUUID();
        Principal principal = mock(Principal.class);
        when(principal.getName()).thenReturn(userId.toString());
        TypingDto dto = mock(TypingDto.class);

        // when
        chatWSController.typing(dto, principal);

        // then
        verify(chatWSService, times(1)).typing(dto, userId);
        verifyNoMoreInteractions(chatWSService);
    }

    @Test
    void typing_invalidUUID_throwsException() {
        // given
        Principal principal = mock(Principal.class);
        when(principal.getName()).thenReturn("invalid");
        TypingDto dto = mock(TypingDto.class);

        // when / then
        assertThatThrownBy(() -> chatWSController.typing(dto, principal))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(chatWSService);
    }

    @Test
    void read_validPrincipal_callsService() {
        // given
        UUID userId = UUID.randomUUID();
        Principal principal = mock(Principal.class);
        when(principal.getName()).thenReturn(userId.toString());
        ReadReceiptDto dto = mock(ReadReceiptDto.class);

        // when
        chatWSController.read(dto, principal);

        // then
        verify(chatWSService, times(1))
                .markAsRead(dto, userId);
        verifyNoMoreInteractions(chatWSService);
    }

    @Test
    void read_invalidUuid_throwsException() {
        // given
        Principal principal = mock(Principal.class);
        when(principal.getName()).thenReturn("wrong-format");
        ReadReceiptDto dto = mock(ReadReceiptDto.class);

        // when / then
        assertThatThrownBy(() -> chatWSController.read(dto, principal))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(chatWSService);
    }
}