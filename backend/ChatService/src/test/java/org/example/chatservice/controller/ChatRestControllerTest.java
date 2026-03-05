package org.example.chatservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.chatservice.dto.conversation.*;
import org.example.chatservice.dto.message.MessageDto;
import org.example.chatservice.dto.message.MessageEditing;
import org.example.chatservice.dto.participant.AddParticipantRequest;
import org.example.chatservice.dto.participant.ParticipantDto;
import org.example.chatservice.dto.participant.RoleChangeDto;
import org.example.chatservice.enums.ConversationType;
import org.example.chatservice.service.ConversationService;
import org.example.chatservice.service.MessageService;
import org.example.chatservice.service.ParticipantService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ChatRestController.class)
class ChatRestControllerTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private ChatRestController chatRestController;

    @MockitoBean
    private MessageService messageService;
    @MockitoBean
    private ParticipantService participantService;
    @MockitoBean
    private ConversationService conversationService;

    @Test
    void createConversation_dataIsValid_created() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        CreateConversationRequest request = new CreateConversationRequest(
                List.of(),
                "title",
                "DIRECT",
                Map.of()
        );
        ConversationDto dto = new ConversationDto(
                UUID.randomUUID(),
                ConversationType.DIRECT,
                "title",
                List.of(),
                mock(MessageDto.class),
                1,
                Instant.now(),
                Instant.now(),
                Map.of()
        );
        when(conversationService.createConversation(
                any(UUID.class),
                anySet(),
                any(ConversationType.class),
                anyString(),
                anyMap()))
                .thenReturn(dto);

        // when
        mvc.perform(post("/api/v1/chats")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        // then
        verify(conversationService, times(1))
                .createConversation(
                        eq(userId),
                        anySet(),
                        eq(ConversationType.DIRECT),
                        eq("title"),
                        anyMap()
                );
    }

    @Test
    void createConversation_bindingErrors_throwBindException() throws Exception {
        // given
        CreateConversationRequest req = new CreateConversationRequest(
                List.of(),
                "invaildTitleinvaildTitleinvaildTitleinvaildTitleinvaildTitleinvaildTitleinvaildTitleinvaildTitlein" +
                        "vaildTitleinvaildTitleinvaildTitleinvaildTitleinvaildTitleinvaildTitle" +
                        "invaildTitleinvaildTitleinvaildTitleinvaildTitleinvaildTitleinvaildTitleinvaildTitleinvaildTitle",
                "DIRECT",
                Map.of()
        );

        // when / then
        mvc.perform(post("/api/v1/chats")
                        .with(jwt().jwt(jwt -> jwt.subject(UUID.randomUUID().toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void findAllConversationsByUserId_returnsPageOk() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        ConversationDtos elem = mock(ConversationDtos.class);
        when(conversationService.findAllConversationsByUserId(eq(userId), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(elem)));

        // when / then
        mvc.perform(get("/api/v1/chats")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString())))
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk());
        verify(conversationService).findAllConversationsByUserId(eq(userId), any(Pageable.class));
    }

    @Test
    void findConversationById_returnsOk() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        ConversationDto convDto = mock(ConversationDto.class);
        when(conversationService.findConversationById(eq(conversationId), eq(userId))).thenReturn(convDto);

        // when / then
        mvc.perform(get("/api/v1/chats/{conversationId}", conversationId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isOk());

        verify(conversationService).findConversationById(conversationId, userId);
    }

    @Test
    void findConversationByTitle_returnsOk() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        ConversationDtos dtos = mock(ConversationDtos.class);
        when(conversationService.findConversationByTitle(eq(userId), eq("hello"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(dtos)));

        // when / then
        mvc.perform(get("/api/v1/chats/search")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString())))
                        .param("title", "hello"))
                .andExpect(status().isOk());

        verify(conversationService).findConversationByTitle(eq(userId), eq("hello"), any(Pageable.class));
    }

    @Test
    void renameConversation_valid_returnsRenamed() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        String newTitle = "new title";
        RenamedConversationDto renamed = mock(RenamedConversationDto.class);
        when(conversationService.renameConversation(eq(conversationId), eq(userId), eq(newTitle)))
                .thenReturn(renamed);
        RenameConversationDto rename = new RenameConversationDto(newTitle);

        // when / then
        mvc.perform(patch("/api/v1/chats/{conversationId}/rename", conversationId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(rename)))
                .andExpect(status().isOk());

        verify(conversationService).renameConversation(conversationId, userId, newTitle);
    }

    @Test
    void renameConversation_bindingErrors_throwBindException() throws Exception {
        // given
        UUID conversationId = UUID.randomUUID();
        RenameConversationDto dto = new RenameConversationDto(
                "invalidNewTitleinvalidNewTitleinvalidNewTitleinvalidNewTitleinvalidNewTitleinvalidNewTitleinvalidNewTitle" +
                        "invalidNewTitleinvalidNewTitleinvalidNewTitleinvalidNewTitleinvalidNewTitleinvalidNewTitleinvalidNewTitle" +
                        "invalidNewTitleinvalidNewTitleinvalidNewTitleinvalidNewTitleinvalidNewTitleinvalidNewTitleinvalidNewTitle"
        );

        // when / then
        mvc.perform(patch("/api/v1/chats/{conversationId}/rename", conversationId)
                        .with(jwt().jwt(jwt -> jwt.subject(UUID.randomUUID().toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(conversationService);
    }

    @Test
    void deleteConversationById_noContent() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();

        // when / then
        mvc.perform(delete("/api/v1/chats/{conversationId}/me", conversationId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isNoContent());
        verify(conversationService).deleteConversationForUser(conversationId, userId);
    }
    
    @Test
    void deleteConversationForAll_noContent() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();

        // when / then
        mvc.perform(delete("/api/v1/chats/{conversationId}/all", conversationId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isNoContent());
        verify(conversationService).deleteConversationForAll(conversationId, userId);
    }

    @Test
    void editMessageById_valid_returnsOk() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        MessageDto messageDto = mock(MessageDto.class);
        when(messageService.editMessage(eq(conversationId), eq(messageId), eq(userId), eq("edited text")))
                .thenReturn(messageDto);
        MessageEditing editing = new MessageEditing("edited text");

        // when / then
        mvc.perform(patch("/api/v1/chats/{conversationId}/messages/{messageId}", conversationId, messageId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(editing)))
                .andExpect(status().isOk());
        verify(messageService).editMessage(conversationId, messageId, userId, "edited text");
    }

    @Test
    void editMessageById_bindingErrors_throwBindException() throws Exception {
        // given
        String newTitle = "invalidTitle";
        for (int i = 0; i < 4000; i++) {
            newTitle += "newTitle";
        }
        MessageEditing editing = new MessageEditing(newTitle);
        UUID conversationId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();

        // when / then
        mvc.perform(patch("/api/v1/chats//{conversationId}/messages/{messageId}", conversationId, messageId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", UUID.randomUUID().toString())))
                        .content(objectMapper.writeValueAsString(editing))
                        .contentType(MediaType.APPLICATION_JSON))
                        .andExpect(status().isBadRequest());
        verifyNoInteractions(messageService);
    }

    @Test
    void findMessagesByConversationIdAndDate_withBefore_returnsOk() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        MessageDto msg = mock(MessageDto.class);
        when(messageService.findMessagesByConversationIdAndDate(eq(conversationId), eq(userId), any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(msg)));
        String before = Instant.now().toString();

        // when / then
        mvc.perform(get("/api/v1/chats/{conversationId}/messages", conversationId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString())))
                        .param("before", before))
                .andExpect(status().isOk());
        verify(messageService).findMessagesByConversationIdAndDate(eq(conversationId), eq(userId), any(), any(Pageable.class));
    }

    @Test
    void findMessageById_returnsOk() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        MessageDto msg = mock(MessageDto.class);
        when(messageService.findMessageById(eq(messageId), eq(userId))).thenReturn(msg);

        // when / then
        mvc.perform(get("/api/v1/chats/messages/{id}", messageId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isOk());
        verify(messageService).findMessageById(messageId, userId);
    }

    @Test
    void findMessagesByConversationIdAndText_returnsOk() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        MessageDto msg = mock(MessageDto.class);
        when(messageService.findMessageByText(eq(userId), eq(conversationId), eq("hello"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(msg)));

        // when / then
        mvc.perform(get("/api/v1/chats/{conversationId}/messages/search", conversationId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString())))
                        .param("text", "hello"))
                .andExpect(status().isOk());
        verify(messageService).findMessageByText(
                eq(userId),
                eq(conversationId),
                eq("hello"),
                any(Pageable.class)
        );
    }

    @Test
    void addParticipant_valid_created() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        ParticipantDto dto = mock(ParticipantDto.class);
        when(participantService.addParticipant(eq(conversationId), eq(userId), any(AddParticipantRequest.class)))
                .thenReturn(List.of(dto));
        AddParticipantRequest request = mock(AddParticipantRequest.class);

        // when / then
        mvc.perform(post("/api/v1/chats/{conversationId}/participants", conversationId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
        verify(participantService).addParticipant(eq(conversationId), eq(userId), any(AddParticipantRequest.class));
    }

    @Test
    void changeParticipantRole_valid_noContent() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        UUID participantId = UUID.randomUUID();
        RoleChangeDto roleChangeDto = new RoleChangeDto("MEMBER");

        // when / then
        mvc.perform(patch("/api/v1/chats/{conversationId}/participants/{participantId}",
                        conversationId,
                        participantId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(roleChangeDto)))
                .andExpect(status().isNoContent());
        verify(participantService).changeParticipantRole(eq(conversationId), eq(userId), eq(participantId), any());
    }

    @Test
    void changeParticipantRole_bindingErrors_throwBindException() throws Exception {
        // given
        RoleChangeDto dto = new RoleChangeDto("");
        UUID conversationId = UUID.randomUUID();
        UUID participantId = UUID.randomUUID();

        // when / then
        mvc.perform(patch("/api/v1/chats/{conversationId}/participants/{participantId}",
                conversationId,
                participantId)
                .with(jwt().jwt(jwt -> jwt.claim("sub", participantId.toString())))
                .content(objectMapper.writeValueAsString(dto))
                .contentType(MediaType.APPLICATION_JSON)
        ).andExpect(status().isBadRequest());
        verifyNoInteractions(participantService);
    }

    @Test
    void removeParticipant_noContent() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        UUID participantId = UUID.randomUUID();

        // when / then
        mvc.perform(delete("/api/v1/chats/{conversationId}/participants/{participantId}",
                        conversationId,
                        participantId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isNoContent());
        verify(participantService).removeParticipant(conversationId, userId, participantId);
    }

    // ---------- deleteMessage ----------
    @Test
    void deleteMessage_noContent() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();

        // when / then
        mvc.perform(delete("/api/v1/chats/{conversationId}/messages/{messageId}", conversationId, messageId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isNoContent());
        verify(messageService).deleteMessageForEveryone(conversationId, messageId, userId);
    }
}