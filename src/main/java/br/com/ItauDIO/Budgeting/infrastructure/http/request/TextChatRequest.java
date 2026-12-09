package br.com.ItauDIO.Budgeting.infrastructure.http.request;

import jakarta.validation.constraints.NotBlank;

public record TextChatRequest(
        @NotBlank(message = "A mensagem não pode estar vazia.")
        String message
) {
}
