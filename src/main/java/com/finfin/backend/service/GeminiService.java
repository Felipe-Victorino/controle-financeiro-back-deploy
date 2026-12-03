package com.finfin.backend.service;

import com.finfin.backend.dto.app.transaction.TransactionSummaryDTOResponse;
import com.google.gson.Gson;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

@Service
public class GeminiService {

    @Autowired
    private ChatModel chatModel;
    String testPrompt = "Tell me about green";

    String basePrompt = "Give a short 256 word summary on this JSON containing transactions:\n";


    public String getTransactionSummary(List<TransactionSummaryDTOResponse> data) {
        try {
            return makeBasePrompt(dataToJson(data)).get();
        } catch (ExecutionException | InterruptedException exe) {
            throw new RuntimeException(exe);
        }
    }

    @Async
    public CompletableFuture<String> makeNewTestPrompt() {
        ChatResponse response = chatModel.call(
                new Prompt(testPrompt)
        );
        Generation result = response.getResult();
        if (result == null) {
            throw new RuntimeException("Prompt error");
        }
        return CompletableFuture.completedFuture(result.getOutput().getText());
    }

    private String dataToJson(List<TransactionSummaryDTOResponse> data) {
        Gson gson = new Gson();

        return gson.toJson(data);
    }

    @Async
    CompletableFuture<String> makeBasePrompt(String data) {
        ChatResponse response = chatModel.call(
                new Prompt(basePrompt + data)
        );
        Generation result = response.getResult();
        if (result == null) {
            throw new RuntimeException("Prompt error");
        }
        return CompletableFuture.completedFuture(result.getOutput().getText());
    }
}