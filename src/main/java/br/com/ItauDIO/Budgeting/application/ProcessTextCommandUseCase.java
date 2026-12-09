package br.com.ItauDIO.Budgeting.application;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
public class ProcessTextCommandUseCase {

    private final ChatClient chatClient;

    public ProcessTextCommandUseCase(ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    public String execute(String message) {
        return chatClient.prompt().user(message).call().content();
    }
}
