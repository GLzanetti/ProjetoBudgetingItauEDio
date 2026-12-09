# Budgeting — Assistente Financeiro com IA

[![Java](https://img.shields.io/badge/Java-Spring%20Boot-6DB33F?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Spring AI](https://img.shields.io/badge/Spring%20AI-2.0.1-6DB33F)](https://spring.io/projects/spring-ai)
[![MySQL](https://img.shields.io/badge/MySQL-9.6-4479A1?logo=mysql&logoColor=white)](https://www.mysql.com/)
[![Status](https://img.shields.io/badge/status-active-green.svg)]()

API REST para gerenciamento de transações financeiras pessoais por categoria, integrada a um assistente de Inteligência Artificial (Google Gemini via Spring AI). O sistema interpreta comandos em texto e voz (áudio), executa ferramentas de registro, listagem e soma de gastos, e responde em texto ou áudio sintetizado (`audio/wav`).

---

## 📌 Índice

- [Funcionalidades](#-funcionalidades)
- [Arquitetura e Estrutura do Projeto](#-arquitetura-e-estrutura-do-projeto)
- [Pré-requisitos e Configuração](#-pré-requisitos-e-configuração)
- [Como Executar o Projeto](#-como-executar-o-projeto)
- [Rotas / API Endpoints](#-rotas--api-endpoints)
- [Tecnologias Utilizadas](#-tecnologias-utilizadas)

---

## 🚀 Funcionalidades

Abaixo estão listadas as principais funcionalidades que este sistema disponibiliza:

- **Cadastro Manual de Transações:** Registra novas transações financeiras informando descrição, categoria (`GROCERIES`, `PHARMA`, `AUTO`) e valor em centavos (`PersistTransactionUseCase`).
- **Listagem de Transações por Categoria:** Retorna todas as transações cadastradas filtradas por uma categoria específica (`ListTransactionsByCategoryUseCase`).
- **Assistente de IA por Texto:** Recebe mensagens em linguagem natural via JSON, processa com o `ChatClient` (Spring AI + Google Gemini) utilizando o prompt de sistema e ferramentas (`PersistTransactionUseCase`, `ListTransactionsByCategoryUseCase`, `SumTransactionsByCategoryUseCase`) para registrar, listar ou somar transações (`ProcessTextCommandUseCase`).
- **Assistente de IA por Voz (Áudio):** Recebe um arquivo de áudio (`MultipartFile`), transcreve o conteúdo (`TranscribeAudioUseCase` / `GeminiAudioTranscriber`), processa o comando via `ChatClient` com as ferramentas financeiras e sintetiza a resposta em áudio WAV (`SpeechSynthesizerUseCase` / `GeminiSpeechSynthesizer`).
- **Documentação Interativa de API (Swagger/OpenAPI):** Especificação OpenAPI e interface Swagger UI configuradas com `springdoc-openapi-starter-webmvc-ui` e `OpenApiConfig`.
- **Tratamento Global de Exceções:** Padronização de respostas de erro para exceções de domínio (`InvalidCategoryException`, `InvalidTransactionException`, `TransactionNotFoundException`) e infraestrutura (`AIServiceException`, `AudioProcessingException`) via `GlobalExceptionHandler`.

---

## 🏗️ Arquitetura e Estrutura do Projeto

O projeto segue o padrão arquitetural **Clean Architecture / Arquitetura Hexagonal (Ports and Adapters)** combinado com **DDD (Domain-Driven Design)** leve, organizado nas camadas `domain`, `application` e `infrastructure`.

### Estrutura de Pastas

```text
ProjetoBudgetingItauEDio/
├── src/
│   └── main/
│       ├── java/br/com/ItauDIO/Budgeting/
│       │   ├── domain/          # Entidades (Transaction) e contratos de repositório/exceções
│       │   ├── application/     # Casos de uso (Persist, List, Sum, ProcessText, ProcessVoice, Transcribe, SpeechSynthesizer)
│       │   └── infrastructure/  # Controllers HTTP, adaptadores JPA/MySQL, Gemini AI, OpenAPI e GlobalExceptionHandler
│       └── resources/
│           ├── application.yaml
│           └── prompts/
│               └── system-message.st
├── compose.yml
├── Dockerfile
├── mvnw / mvnw.cmd
└── pom.xml
```

---

## ⚙️ Pré-requisitos e Configuração

### Requisitos Mínimos
- **Java (JDK)** compatível com o projeto e **Maven Wrapper** (`mvnw` / `mvnw.cmd` incluídos no repositório)
- **Docker** e **Docker Compose** (para execução containerizada com MySQL 9.6)
- **Chave de API do Google Gemini** (`GOOGLE_API_KEY`)

### Variáveis de Ambiente (`.env`)

A aplicação importa `optional:file:.env[.properties]` no `application.yaml` e utiliza variáveis de ambiente no `compose.yml`. Crie um arquivo `.env` na raiz do projeto com valores equivalentes ao modelo abaixo:

```env
GOOGLE_API_KEY=sua-chave-api-google-gemini
MYSQL_DATABASE=budgeting
MYSQL_ROOT_PASSWORD=sua-senha-root
MYSQL_USER=budgeting_user
MYSQL_PASSWORD=sua-senha-usuario
SPRING_DATASOURCE_URL=jdbc:mysql://database:3306/budgeting
SPRING_DATASOURCE_USERNAME=budgeting_user
SPRING_DATASOURCE_PASSWORD=sua-senha-usuario
```

| Variável | Descrição | Obrigatória |
|----------|-----------|-------------|
| `GOOGLE_API_KEY` | Chave de API do Google Gemini usada pelo Spring AI (`spring.ai.google.genai.api-key`). | Sim |
| `MYSQL_DATABASE` | Nome do banco de dados MySQL usado no `compose.yml`. | Sim (Docker) |
| `MYSQL_ROOT_PASSWORD` | Senha do usuário `root` do MySQL no `compose.yml`. | Sim (Docker) |
| `MYSQL_USER` | Usuário do banco de dados MySQL no `compose.yml`. | Sim (Docker) |
| `MYSQL_PASSWORD` | Senha do usuário MySQL no `compose.yml`. | Sim (Docker) |
| `SPRING_DATASOURCE_URL` | URL JDBC de conexão com o MySQL (ex.: `jdbc:mysql://database:3306/${MYSQL_DATABASE}`). | Sim |
| `SPRING_DATASOURCE_USERNAME` | Usuário do datasource Spring (`${MYSQL_USER}`). | Sim |
| `SPRING_DATASOURCE_PASSWORD` | Senha do datasource Spring (`${MYSQL_PASSWORD}`). | Sim |

---

## 💻 Como Executar o Projeto

Siga os passos abaixo para configurar e executar a aplicação localmente ou via containers.

### 1. Clonar o Repositório
```bash
git clone <URL_DO_REPOSITORIO>
cd ProjetoBudgetingItauEDio
```

### 2. Instalar Dependências e Gerar o Pacote
No Windows:
```powershell
.\mvnw.cmd clean package
```

No Linux/macOS:
```bash
./mvnw clean package
```

### 3. Executar o Aplicativo

**Modo de Desenvolvimento (requer `.env` ou variáveis de ambiente configuradas):**
```powershell
.\mvnw.cmd spring-boot:run
```

**Modo Container / Produção (sobe a aplicação na porta `8080` e o MySQL 9.6 na porta `3307`):**
```bash
docker compose up --build
```

A aplicação escuta por padrão na porta `8080`.

### 🧪 Executando os Testes

Executa os testes unitários e de integração e gera o relatório de cobertura JaCoCo:
```powershell
.\mvnw.cmd test
```

---

## 📜 Rotas / API Endpoints

Abaixo estão mapeadas as rotas expostas pelo `TransactionController`:

| Método | Endpoint | Parâmetros | Descrição |
|--------|----------|------------|-----------|
| `POST` | `/transactions` | `{ description, category, amount }` (Body JSON — `TransactionRequest`) | Registra uma nova transação financeira (`GROCERIES`, `PHARMA` ou `AUTO`, valor em centavos) e retorna HTTP `201`. |
| `GET` | `/transactions/{category}` | `category` (Path — `GROCERIES`, `PHARMA` ou `AUTO`) | Lista todas as transações filtradas pela categoria informada. |
| `POST` | `/transactions/ai` | `file` (`MultipartFile`, `multipart/form-data`) | Transcreve o áudio enviado, processa o comando financeiro com IA e retorna a resposta em áudio (`audio/wav`). |
| `POST` | `/transactions/ai/text` | `{ message }` (Body JSON — `TextChatRequest`) | Processa uma mensagem de texto com o assistente de IA e retorna a resposta em texto (`TextChatResponse`). |

---

## 🛠️ Tecnologias Utilizadas

Este projeto foi construído com as seguintes tecnologias e bibliotecas:

- **Spring Boot (`spring-boot-starter-webmvc`)** — Base para construção da API REST e tratamento de requisições HTTP.
- **Spring AI (`spring-ai-starter-model-google-genai` 2.0.1)** — Integração com os modelos Google Gemini (`gemini-3.5-flash` para chat com *tool calling* e `gemini-3.8-flash-lite-tts` com voz `Kore` para síntese de fala).
- **Spring Data JPA (`spring-boot-starter-data-jpa`) & MySQL Connector/J** — Persistência relacional com JPA/Hibernate e conexão ao MySQL 9.6.
- **Spring Validation (`spring-boot-starter-validation`)** — Validação declarativa dos DTOs de entrada (`@NotBlank`, `@NotNull`, `@Positive`).
- **Springdoc OpenAPI (`springdoc-openapi-starter-webmvc-ui` 2.8.8)** — Geração automática da especificação OpenAPI e interface Swagger UI.
- **Lombok (1.18.48)** — Redução de código boilerplate.
- **JaCoCo (`jacoco-maven-plugin` 0.8.12)** — Geração de relatórios de cobertura de testes.
