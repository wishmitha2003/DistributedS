package com.msg.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Message {
    private String messageId;
    private String conversationId;
    private String sender;
    private String receiver;
    private String content;
    private long timestamp;
    private long logicalSequence;
    private boolean deduplicated;
}
