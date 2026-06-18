package com.cco.knowledge.support;

import com.cco.knowledge.domain.port.ChatPort;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component
@Primary
public class FakeChatModel implements ChatPort {

    private String lastPrompt;

    @Override
    public String complete(String prompt) {
        this.lastPrompt = prompt;
        return "Grounded answer from trusted corpus.";
    }

    public String lastPrompt() {
        return lastPrompt;
    }
}
