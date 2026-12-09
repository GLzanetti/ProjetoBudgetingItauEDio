package br.com.ItauDIO.Budgeting.application;

import br.com.ItauDIO.Budgeting.infrastructure.exception.AIServiceException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProcessTextCommandUseCaseTest {

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private ChatClient chatClient;

    @InjectMocks
    private ProcessTextCommandUseCase processTextCommandUseCase;

    @Test
    @DisplayName("Deve processar comando de texto via IA com sucesso")
    void deveProcessarComandoDeTextoComSucesso() {
        String message = "Gastei 50 no mercado";
        String expectedReply = "Transação registrada.";

        when(chatClient.prompt().user(message).call().content()).thenReturn(expectedReply);

        String result = processTextCommandUseCase.execute(message);

        assertEquals(expectedReply, result);
    }

    @Test
    @DisplayName("Deve propagar exceção quando serviço de IA falhar")
    void devePropagarExcecaoQuandoServicoDeIaFalhar() {
        String message = "Quanto gastei?";

        when(chatClient.prompt().user(message).call().content())
                .thenThrow(new AIServiceException("Serviço indisponível"));

        assertThrows(AIServiceException.class, () -> processTextCommandUseCase.execute(message));
    }
}
