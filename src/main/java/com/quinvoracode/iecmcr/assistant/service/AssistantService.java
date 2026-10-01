package com.quinvoracode.iecmcr.assistant.service;

import com.quinvoracode.iecmcr.assistant.dto.AssistantActionResponse;
import com.quinvoracode.iecmcr.assistant.dto.AssistantChatRequest;
import com.quinvoracode.iecmcr.assistant.dto.AssistantStatusResponse;

import java.util.List;

public interface AssistantService {

    /** Responde la consulta enviando los fragmentos al sink conforme se generan. */
    void chat(AssistantChatRequest request, AssistantEventSink sink);

    AssistantStatusResponse status();

    List<AssistantActionResponse> pendingActions();

    AssistantActionResponse confirm(Long actionId);

    AssistantActionResponse discard(Long actionId);
}
