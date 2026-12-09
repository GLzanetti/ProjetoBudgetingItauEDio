# Análise da Camada de Validação de Dados

> **Projeto:** ProjetoBudgetingItauEDio  
> **Data:** 27/11/2026  
> **Escopo:** Validação de dados no fluxo de criação de transações (REST e IA)

---

## 1. Visão Geral da Arquitetura de Validação

O projeto implementa uma estratégia de **validação em três camadas**, o que é positivo do ponto de vista de defesa em profundidade:

```mermaid
flowchart TD
    A["Requisição HTTP\n(JSON)"] --> B["TransactionRequest\n@NotBlank, @NotNull, @Positive"]
    B -->|@Valid dispara\nBean Validation| C{"Validação\npassa?"}
    C -->|Não| D["MethodArgumentNotValidException\n→ GlobalExceptionHandler\n→ 400 ProblemDetail"]
    C -->|Sim| E["TransactionRequest.toInput()"]
    E --> F["PersistTransactionInput\n(compact constructor c/ validação)"]
    F -->|Validação manual| G{"Validação\npassa?"}
    G -->|Não| H["InvalidTransactionException\n→ GlobalExceptionHandler\n→ 400 ProblemDetail"]
    G -->|Sim| I["Transaction (domínio)\n(construtor c/ validação)"]
    I -->|Validação manual| J{"Validação\npassa?"}
    J -->|Não| H
    J -->|Sim| K["Persistência"]
```

---

## 2. Análise do `@Valid` no TransactionController

### O que acontece (TransactionController.java, linha 36)

```java
public TransactionResponse createTransaction(@Valid @RequestBody TransactionRequest request)
```

A annotation `@Valid` ativa o mecanismo de **Bean Validation** (JSR 380 / Jakarta Validation) do Spring. Antes do corpo do método sequer ser executado, o Spring valida o objeto `TransactionRequest` conforme as constraints declaradas no record.

### As constraints no TransactionRequest

| Campo | Annotation | Efeito |
|---|---|---|
| `description` | `@NotBlank` | Rejeita `null`, `""` e `"   "` (apenas espaços) |
| `category` | `@NotNull` | Rejeita `null` (a deserialização do enum já rejeita valores inválidos via `HttpMessageNotReadableException`) |
| `amount` | `@Positive` | Rejeita valores ≤ 0 |

Quando qualquer constraint falha, o Spring lança `MethodArgumentNotValidException`, que é capturada pelo `GlobalExceptionHandler` e retorna um `ProblemDetail` com status 400.

### O `@Valid` é necessário?

**Sim, é necessário e está correto.** A razão é que, apesar do domínio e do `PersistTransactionInput` também validarem, a annotation `@Valid` cumpre um papel distinto:

| Aspecto | `@Valid` (Controller) | Validação manual (Input / Domain) |
|---|---|---|
| **Quando executa** | Antes de qualquer lógica de negócio | Dentro do construtor do record/classe |
| **Resposta HTTP** | 400 com detalhes de cada campo violado (padrão REST/RFC 9457) | 400 genérico via `InvalidTransactionException` |
| **Formato do erro** | Lista de campos com mensagens individuais (ex: `description: A descrição é obrigatória., amount: O valor deve ser maior que zero.`) | Apenas a primeira regra violada é reportada |
| **Performance** | Rejeita cedo, sem instanciar objetos de domínio | Precisa criar Input e Transaction antes de falhar |
| **Propósito** | Contrato da API HTTP (infraestrutura) | Invariantes de negócio (domínio) |

> **⚠️ Importante:** Sem o `@Valid`, um request com `description: "   "` passaria direto pela deserialização JSON, criaria o `PersistTransactionInput` (que lançaria a mesma exceção, mas com um fluxo de erro diferente e menos informativo para o consumidor da API).

---

## 3. Validação Triplicada — Redundância Intencional ou Excessiva?

O projeto valida as **mesmas regras** em três lugares:

### Camada 1: `TransactionRequest` — Bean Validation (infraestrutura)
```java
@NotBlank(message = "A descrição é obrigatória.") String description,
@NotNull(message = "A categoria é obrigatória.") Category category,
@Positive(message = "O valor deve ser maior que zero.") long amount
```

### Camada 2: `PersistTransactionInput` — Validação programática (application)
```java
public PersistTransactionInput {
    if (description == null || description.isBlank()) { throw ... }
    if (category == null) { throw ... }
    if (amount <= 0) { throw ... }
}
```

### Camada 3: `Transaction` — Validação de domínio
```java
public Transaction(String description, long amount, Category category) {
    if (description == null || description.isBlank()) { throw ... }
    if (amount <= 0) { throw ... }
    if (category == null) { throw ... }
    // ...
}
```

### Avaliação

| | Mantém | Remove | Justificativa |
|---|---|---|---|
| **TransactionRequest** (Bean Validation) | ✅ | | Responsável pelo contrato HTTP. Resposta rica com todos os campos inválidos. É a fronteira da API. |
| **PersistTransactionInput** (compact constructor) | ⚠️ Avaliar | Pode ser removida | O Input é criado **apenas** pelo `TransactionRequest.toInput()` no fluxo REST (já validado pelo `@Valid`) e pelo agente IA. Se o agente IA for o único outro ponto de entrada, essa validação é justificada. Caso contrário, é redundante. |
| **Transaction** (domínio) | ✅ | | Garante que o domínio **nunca** existe em estado inválido, independente da origem dos dados. É a última linha de defesa. Princípio DDD. |

> **💡 Dica:** A validação no `PersistTransactionInput` **faz sentido** neste projeto porque o `PersistTransactionUseCase` é anotado com `@Tool` para uso como ferramenta de IA (Spring AI). Neste cenário, os dados chegam do LLM e **não** passam pelo controller REST, logo não passam pelo `@Valid`. O `PersistTransactionInput` atua como barreira de validação para o fluxo de IA.

---

## 4. Análise do `@Positive` com Tipo Primitivo `long`

> **⚠️ Atenção:** A annotation `@Positive` no campo `long amount` tem uma sutileza importante.

O tipo `long` (primitivo) **nunca é `null`** — seu valor padrão é `0`. Isso significa que:

- Se o JSON não enviar o campo `amount`, ele será `0L` → `@Positive` rejeita (correto ✅)
- Se o JSON enviar `"amount": null`, o Jackson tratará como `0L` para primitivo → `@Positive` rejeita (correto ✅)
- Se o JSON enviar `"amount": -5`, `@Positive` rejeita (correto ✅)

**O comportamento atual está correto**, mas há uma consideração de design:

Se no futuro o campo `amount` precisar distinguir entre "não informado" e "zero" (por exemplo, para operações de PATCH parcial), seria necessário trocar para `Long` (wrapper). Nesse caso, seria prudente adicionar `@NotNull` em conjunto com `@Positive`.

**Para o cenário atual (POST de criação): sem problemas.** ✅

---

## 5. Análise do `GlobalExceptionHandler`

O `GlobalExceptionHandler` é **excelente**. Pontos fortes:

- ✅ Usa `ProblemDetail` (RFC 9457) — padrão da indústria
- ✅ Cada tipo de erro tem `type`, `title` e `detail` descritivos
- ✅ Handler para `MethodArgumentNotValidException` agrega múltiplos erros de campo
- ✅ Handler para `MethodArgumentTypeMismatchException` lista categorias válidas
- ✅ Handler genérico `Exception.class` não vaza stack traces (segurança)
- ✅ Handler para `MaxUploadSizeExceededException` no endpoint de áudio

### Sugestão de melhoria

No handler de `MethodArgumentNotValidException`, considere retornar os erros como um array estruturado ao invés de uma string concatenada. Exemplo:

```java
@ExceptionHandler(MethodArgumentNotValidException.class)
public ProblemDetail handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
    List<Map<String, String>> errors = ex.getBindingResult().getFieldErrors().stream()
            .map(error -> Map.of(
                    "field", error.getField(),
                    "message", error.getDefaultMessage()
            ))
            .toList();

    ProblemDetail problemDetail = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
    problemDetail.setTitle("Erro de validação");
    problemDetail.setType(URI.create("/errors/validation"));
    problemDetail.setDetail("Falha na validação dos campos.");
    problemDetail.setProperty("errors", errors);  // campo extra no ProblemDetail
    return problemDetail;
}
```

Isso facilita o parsing no frontend, retornando:
```json
{
  "type": "/errors/validation",
  "title": "Erro de validação",
  "status": 400,
  "detail": "Falha na validação dos campos.",
  "errors": [
    { "field": "description", "message": "A descrição é obrigatória." },
    { "field": "amount", "message": "O valor deve ser maior que zero." }
  ]
}
```

---

## 6. Lacunas e Pontos de Atenção

### 6.1. Endpoint `/transactions/ai` — sem validação do arquivo

```java
public ResponseEntity<byte[]> transcribe(@RequestParam("file") MultipartFile file)
```

> **🔴 Risco:** Não há validação de:
> - **Arquivo vazio** (`file.isEmpty()`)
> - **Tipo MIME** do arquivo (qualquer tipo é aceito)
> - **Tamanho mínimo** do arquivo (um arquivo de 0 bytes será processado)
>
> O `MaxUploadSizeExceededException` cobre o máximo, mas o mínimo e o tipo não são validados no controller.

**Sugestão:**
```java
@PostMapping(value = "/ai", consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = "audio/wav")
public ResponseEntity<byte[]> transcribe(@RequestParam("file") MultipartFile file) {
    if (file.isEmpty()) {
        throw new AudioProcessingException("O arquivo de áudio não pode estar vazio.");
    }
    // Opcionalmente validar content type
    byte[] audio = processVoiceCommandUseCase.execute(file.getResource());
    // ...
}
```

### 6.2. Construtor `@AllArgsConstructor` no `Transaction` — bypass de validação

O `Transaction` usa `@AllArgsConstructor` (Lombok), que gera:

```java
public Transaction(TransactionId id, String description, long amount, Category category) {
    this.id = id;
    this.description = description;
    this.amount = amount;
    this.category = category;
}
```

> **⚠️ Atenção:** Este construtor **não executa nenhuma validação**. É possível criar um `Transaction` inválido:
> ```java
> new Transaction(null, null, -100, null); // compila e executa sem erro
> ```
> 
> Isso é usado no `TransactionTest` e provavelmente pela camada de persistência (reconstrução da entidade). Mas quebra o princípio de que "o domínio nunca existe em estado inválido".

**Sugestão:** Remova `@AllArgsConstructor` e crie um construtor explícito com validação, ou adicione um *factory method* `Transaction.reconstitute(id, description, amount, category)` que documente a intenção de reconstrução sem validação (padrão comum em DDD).

### 6.3. `@NoArgsConstructor` no `Transaction`

O `@NoArgsConstructor` também permite criar `new Transaction()` completamente vazio. Ele provavelmente é exigido pelo JPA/Hibernate (via `TransactionEntity`), mas como `Transaction` é uma classe de domínio e não uma entidade JPA diretamente, pode ser removido se a persistência usar apenas `TransactionEntity`.

---

## 7. Cobertura de Testes de Validação

| Cenário | Testado? | Arquivo de Teste |
|---|---|---|
| Descrição em branco (controller) | ✅ | `TransactionControllerValidationTest` |
| Valor zero/negativo (controller) | ✅ | `TransactionControllerValidationTest` |
| Categoria nula (controller) | ✅ | `TransactionControllerValidationTest` |
| Descrição nula (domínio) | ✅ | `TransactionValidationTest` |
| Descrição em branco (domínio) | ✅ | `TransactionValidationTest` |
| Valor zero (domínio) | ✅ | `TransactionValidationTest` |
| Valor negativo (domínio) | ✅ | `TransactionValidationTest` |
| Categoria inválida na URL | ✅ | `TransactionControllerErrorHandlingTest` |
| JSON malformado | ✅ | `TransactionControllerErrorHandlingTest` |
| **Descrição nula (controller)** | ❌ | Não testado — `@NotBlank` cobre, mas não há teste |
| **Descrição vazia `""` (controller)** | ❌ | Não testado — testam apenas `"   "` |
| **Valor negativo (controller)** | ❌ | Testam apenas `0`, não valor negativo |
| **Múltiplos campos inválidos ao mesmo tempo** | ❌ | Sem teste verificando agregação de erros |
| **Arquivo vazio no endpoint `/ai`** | ❌ | Sem validação e sem teste |

---

## 8. Resumo e Recomendações

### O que está bem feito ✅
1. `@Valid` no controller é **necessário e bem aplicado**
2. Bean Validation no DTO de request é o padrão correto do Spring
3. Validação de domínio no construtor de `Transaction` garante invariantes
4. `GlobalExceptionHandler` com `ProblemDetail` (RFC 9457) é profissional
5. Boa cobertura de testes para os cenários principais
6. Validação no `PersistTransactionInput` é justificada pelo uso como `@Tool` (Spring AI)

### O que melhorar ⚠️
1. **`@AllArgsConstructor`** no `Transaction` permite bypass da validação de domínio
2. **`@NoArgsConstructor`** no `Transaction` provavelmente é desnecessário (a entidade JPA é `TransactionEntity`)
3. **Validação do `MultipartFile`** no endpoint `/ai` está ausente
4. **Testes faltantes**: descrição nula no controller, descrição vazia, valor negativo, múltiplos erros
5. **Handler de validação** poderia retornar erros como array estruturado em vez de string concatenada
