package com.SpringAiRagIntegrationApplication.demo;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
public class GenerateController {

    private final ChatModel chatModel;
    private final VectorStore vectorStore;

    private String prompt = """
    You are an assistant for TestApp AI.
    
    Your task is to provide helpful and accurate support to customers
    by answering questions about TestApp AI.
    
    Use the provided documents to formulate your response.

    QUESTION:
    {input}

    DOCUMENTS:
    {documents}
    """;

    public GenerateController(@Qualifier("openAiChatModel") ChatModel chatModel, VectorStore vectorStore) {
        this.chatModel = chatModel;
        this.vectorStore = vectorStore;
    }

    @GetMapping("/")
    public String simplify(@RequestParam(value = "question", required = false) String question) {

        if (question == null || question.isEmpty()) {
            return "Hello! Welcome to TestApp AI. How can I assist you today? Thank you for choosing TestApp AI.";
        }
        PromptTemplate template
                = new PromptTemplate(prompt);
        Map<String, Object> promptsParameters = new HashMap<>();
        promptsParameters.put("input", question);
        promptsParameters.put("documents", findSimilarData(question));

        return chatModel
                .call(template.create(promptsParameters))
                .getResult()
                .getOutput()
                .getText();
    }

    private String findSimilarData(String question) {
        SearchRequest searchRequest = SearchRequest.builder()
                .query(question)
                .topK(5)
                .build();

        List<Document> documents = vectorStore.similaritySearch(searchRequest);

        return documents.stream()
                .map(Document::getText)
                .collect(Collectors.joining(""));
    }

}
