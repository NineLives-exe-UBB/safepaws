package com.ninelives.safepaws.dto;

import com.ninelives.safepaws.model.Message;

import java.time.LocalDateTime;

/**
 * One message of a conversation. The read time is empty until the recipient opens the conversation.
 */
public record MessageResponse(
        Long id,
        Long senderId,
        Long recipientId,
        String body,
        LocalDateTime createdAt,
        LocalDateTime readAt
) {
    public static MessageResponse from(Message message) {
        return new MessageResponse(
                message.getId(),
                message.getSender().getId(),
                message.getRecipient().getId(),
                message.getBody(),
                ApiTime.toSeconds(message.getCreatedAt()),
                ApiTime.toSeconds(message.getReadAt()));
    }
}
