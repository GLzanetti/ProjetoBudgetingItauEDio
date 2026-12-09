package br.com.ItauDIO.Budgeting.infrastructure.http;

import br.com.ItauDIO.Budgeting.application.ListTransactionsByCategoryUseCase;
import br.com.ItauDIO.Budgeting.application.PersistTransactionUseCase;
import br.com.ItauDIO.Budgeting.application.ProcessTextCommandUseCase;
import br.com.ItauDIO.Budgeting.application.ProcessVoiceCommandUseCase;
import br.com.ItauDIO.Budgeting.domain.Category;
import br.com.ItauDIO.Budgeting.infrastructure.exception.AudioProcessingException;
import br.com.ItauDIO.Budgeting.infrastructure.http.request.TextChatRequest;
import br.com.ItauDIO.Budgeting.infrastructure.http.request.TransactionRequest;
import br.com.ItauDIO.Budgeting.infrastructure.http.response.TextChatResponse;
import br.com.ItauDIO.Budgeting.infrastructure.http.response.TransactionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/transactions")
@Tag(name = "Transactions", description = "Gerenciamento de transações e assistente de IA")
public class TransactionController {

    private final PersistTransactionUseCase persistTransactionUseCase;
    private final ListTransactionsByCategoryUseCase listTransactionsByCategoryUseCase;
    private final ProcessVoiceCommandUseCase processVoiceCommandUseCase;
    private final ProcessTextCommandUseCase processTextCommandUseCase;

    public TransactionController(PersistTransactionUseCase persistTransactionUseCase,
                                 ListTransactionsByCategoryUseCase listTransactionsByCategoryUseCase,
                                 ProcessVoiceCommandUseCase processVoiceCommandUseCase,
                                 ProcessTextCommandUseCase processTextCommandUseCase) {
        this.persistTransactionUseCase = persistTransactionUseCase;
        this.listTransactionsByCategoryUseCase = listTransactionsByCategoryUseCase;
        this.processVoiceCommandUseCase = processVoiceCommandUseCase;
        this.processTextCommandUseCase = processTextCommandUseCase;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Criar transação", description = "Registra uma nova transação financeira.")
    public TransactionResponse createTransaction(@Valid @RequestBody TransactionRequest request){
        var transaction = persistTransactionUseCase.execute(request.toInput());
        return TransactionResponse.from(transaction);
    }

    @GetMapping("/{category}")
    @Operation(summary = "Listar transações por categoria", description = "Retorna todas as transações filtradas pela categoria informada.")
    public List<TransactionResponse> readTransactions(@PathVariable Category category){
        return listTransactionsByCategoryUseCase.execute(category).stream().map(TransactionResponse::from).toList();
    }

    @PostMapping(value = "/ai", consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = "audio/wav")
    @Operation(summary = "Comando de voz via IA", description = "Recebe um arquivo de áudio, transcreve, processa com IA e retorna a resposta em áudio WAV.")
    public ResponseEntity<byte[]> transcribe(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            throw new AudioProcessingException("O arquivo de áudio não pode estar vazio.");
        }
        byte[] audio = processVoiceCommandUseCase.execute(file.getResource());

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("audio/wav"))
                .body(audio);
    }

    @PostMapping("/ai/text")
    @Operation(summary = "Chat por texto via IA", description = "Recebe uma mensagem de texto em JSON, processa com IA e retorna a resposta em texto.")
    public TextChatResponse chat(@Valid @RequestBody TextChatRequest request) {
        String reply = processTextCommandUseCase.execute(request.message());
        return new TextChatResponse(reply);
    }
}
