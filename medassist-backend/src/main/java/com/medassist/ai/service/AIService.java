package com.medassist.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medassist.common.constants.AppConstants;
import com.medassist.ai.dto.request.ChatRequest;
import com.medassist.ai.dto.request.SymptomRequest;
import com.medassist.ai.dto.response.ChatResponse;
import com.medassist.ai.model.AiChat;
import com.medassist.ai.model.OllamaModels;
import com.medassist.report.model.MedicalReport;
import com.medassist.ai.repository.ChatRepository;
import com.medassist.report.repository.MedicalReportRepository;
import com.medassist.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Core AI service â€” orchestrates chat, report analysis, and symptom checking.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AIService {

    private final OllamaClient ollamaClient;
    private final ContextBuilder contextBuilder;
    private final SafetyGuard safetyGuard;
    private final ChatRepository chatRepository;
    private final MedicalReportRepository reportRepository;
    private final UserRepository userRepository;

    @Value("${ai.model.default:llama3.2}")
    private String defaultModel;

    @Value("${ai.model.medical:llama3.2}")
    private String medicalModel;

    // ── AI Chat ───────────────────────────────────────────────────────────────

    public ChatResponse chat(String userId, ChatRequest request) {
        // Safety check
        if (safetyGuard.isHarmfulRequest(request.getMessage())) {
            log.warn("Blocked harmful request from user: {}", userId);
            return ChatResponse.builder()
                    .role("assistant")
                    .message(safetyGuard.getBlockedResponse())
                    .flagged(true)
                    .timestamp(LocalDateTime.now())
                    .build();
        }

        // Get or create chat session
        AiChat session = getOrCreateSession(userId, request.getSessionId());

        // Build context
        String userContext = contextBuilder.buildUserContext(userId);
        String language = request.getLanguage() != null ? request.getLanguage() : getUserLanguage(userId);
        String systemPrompt = contextBuilder.buildSystemPrompt(userContext, language);

        // Build message history for AI
        List<OllamaModels.OllamaMessage> messages = new ArrayList<>();
        messages.add(OllamaModels.OllamaMessage.builder()
                .role("system").content(systemPrompt).build());
        messages.addAll(contextBuilder.buildChatHistory(session, AppConstants.AI_MAX_CONVERSATION_HISTORY));
        messages.add(OllamaModels.OllamaMessage.builder()
                .role("user").content(request.getMessage()).build());

        // Call AI
        String aiResponse = ollamaClient.chat(messages, defaultModel);
        aiResponse = safetyGuard.processResponse(aiResponse);

        // Save to session
        addMessageToSession(session, "user", request.getMessage(), null);
        addMessageToSession(session, "assistant", aiResponse, defaultModel);
        chatRepository.save(session);

        return ChatResponse.builder()
                .sessionId(session.getId())
                .message(aiResponse)
                .role("assistant")
                .model(defaultModel)
                .flagged(false)
                .timestamp(LocalDateTime.now())
                .build();
    }

    // ── Medical Report Analysis ───────────────────────────────────────────────

    @Async("aiExecutor")
    public CompletableFuture<MedicalReport.AnalysisResult> analyzeReport(
            String extractedText, String userId) {

        String userContext = contextBuilder.buildUserContext(userId);

        String prompt = """
            You are a medical AI assistant analyzing a patient's medical report.
            
            PATIENT CONTEXT:
            %s
            
            MEDICAL REPORT TEXT:
            %s
            
            Please analyze this report and provide a structured response in the following JSON format:
            {
              "summary": "Brief 2-3 sentence plain-language summary",
              "keyFindings": ["finding 1", "finding 2", ...],
              "riskLevel": "LOW|MODERATE|HIGH|CRITICAL",
              "recommendations": ["recommendation 1", "recommendation 2", ...],
              "doctorQuestions": ["question to ask doctor 1", ...],
              "labValues": [
                {"name": "Hemoglobin", "value": "11.8", "unit": "g/dL", "referenceRange": "13.5-17.5", "status": "LOW"},
                ...
              ]
            }
            
            IMPORTANT: Provide health information only. Do not diagnose. Recommend professional consultation.
            """.formatted(userContext, extractedText);

        MedicalReport.AnalysisResult result;
        try {
            String response = ollamaClient.generate(prompt, medicalModel);
            result = parseAnalysisResult(response);
            if (result.getSummary() != null) {
                result.setSummary(safetyGuard.processResponse(result.getSummary()));
            }
        } catch (Exception e) {
            log.warn("AI report analysis failed for model {}: {}", medicalModel, e.getClass().getSimpleName());
            result = MedicalReport.AnalysisResult.builder()
                    .summary("AI analysis is temporarily unavailable. Please consult a healthcare professional or try again later.")
                    .riskLevel("UNAVAILABLE")
                    .build();
        }
        result.setAiModel(medicalModel);
        result.setAnalyzedAt(LocalDateTime.now());

        return CompletableFuture.completedFuture(result);
    }

    // ── Symptom Analysis ──────────────────────────────────────────────────────

    public Map<String, String> analyzeSymptoms(String userId, SymptomRequest request) {
        String userContext = contextBuilder.buildUserContext(userId);
        String symptomsText = String.join(", ", request.getSymptoms());

        String prompt = """
            You are a medical AI assistant helping assess reported symptoms.
            
            PATIENT CONTEXT:
            %s
            
            Reported Symptoms: %s
            Duration: %s days
            Severity: %s
            
            Provide a response with:
            - category: general health area (e.g., "Respiratory", "Digestive", "Cardiovascular")
            - urgency: EMERGENCY|URGENT|SOON|ROUTINE
            - recommendation: clear action guidance
            
            IMPORTANT: This is health information only, NOT a diagnosis. Always recommend professional consultation.
            """.formatted(userContext, symptomsText,
                request.getAgeDays() != null ? request.getAgeDays() : "Unknown",
                request.getSeverity() != null ? request.getSeverity() : "Not specified");

        String response = ollamaClient.generate(prompt, medicalModel);
        response = safetyGuard.processResponse(response);

        return Map.of(
            "category", "General",
            "urgency", "ROUTINE",
            "recommendation", response
        );
    }

    // ── Doctor Patient Summary ────────────────────────────────────────────────

    public String generatePatientSummary(String patientUserId, String language) {
        String context = contextBuilder.buildUserContext(patientUserId);
        String prompt = "Generate a concise clinical summary for the following patient:\n\n" + context +
                        "\nProvide key health indicators, active conditions, and relevant history in a professional format.";
        return ollamaClient.generate(prompt, medicalModel);
    }

    // â”€â”€ Internal Helpers â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    private AiChat getOrCreateSession(String userId, String sessionId) {
        if (sessionId != null) {
            return chatRepository.findByIdAndUserId(sessionId, userId)
                    .orElseGet(() -> createNewSession(userId));
        }
        return createNewSession(userId);
    }

    private AiChat createNewSession(String userId) {
        AiChat session = AiChat.builder()
                .userId(userId)
                .sessionTitle("Health Chat " + LocalDateTime.now().toLocalDate())
                .messages(new ArrayList<>())
                .active(true)
                .build();
        return chatRepository.save(session);
    }

    private void addMessageToSession(AiChat session, String role, String content, String model) {
        AiChat.ChatMessage msg = AiChat.ChatMessage.builder()
                .role(role)
                .content(content)
                .model(model)
                .timestamp(LocalDateTime.now())
                .flagged(false)
                .build();
        if (session.getMessages() == null) session.setMessages(new ArrayList<>());
        session.getMessages().add(msg);
        session.setMessageCount(session.getMessageCount() + 1);
        session.setLastMessageAt(LocalDateTime.now());
    }

    private String getUserLanguage(String userId) {
        return userRepository.findById(userId)
                .map(u -> u.getLanguagePreference() != null ? u.getLanguagePreference() : "en")
                .orElse("en");
    }

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final java.util.Set<String> VALID_RISK_LEVELS =
            java.util.Set.of("LOW", "MODERATE", "HIGH", "CRITICAL", "UNKNOWN", "UNAVAILABLE");

    MedicalReport.AnalysisResult parseAnalysisResult(String response) {
        if (response == null || response.isBlank()) {
            return MedicalReport.AnalysisResult.builder()
                    .summary("Analysis unavailable — empty response.")
                    .keyFindings(List.of())
                    .riskLevel("UNKNOWN")
                    .recommendations(List.of("Please consult your healthcare provider for a complete evaluation."))
                    .doctorQuestions(List.of("Please review these results with your doctor."))
                    .build();
        }

        String trimmed = response.trim();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            int lastFence = trimmed.lastIndexOf("```");
            if (firstNewline > 0 && lastFence > firstNewline) {
                trimmed = trimmed.substring(firstNewline + 1, lastFence).trim();
            }
        }

        try {
            JsonNode node = OBJECT_MAPPER.readTree(trimmed);
            if (node != null && node.isObject()) {
                String summary = node.hasNonNull("summary") ? node.get("summary").asText() : "";
                String rawRiskLevel = node.hasNonNull("riskLevel") && !node.get("riskLevel").asText().isBlank()
                        ? node.get("riskLevel").asText().trim().toUpperCase()
                        : "UNKNOWN";
                String riskLevel = VALID_RISK_LEVELS.contains(rawRiskLevel) ? rawRiskLevel : "UNKNOWN";
                List<String> keyFindings = readStringList(node.get("keyFindings"));
                List<String> recommendations = readStringList(node.get("recommendations"));
                if (recommendations.isEmpty()) {
                    recommendations = List.of("Please consult your healthcare provider for a complete evaluation.");
                }
                List<String> doctorQuestions = readStringList(node.get("doctorQuestions"));
                if (doctorQuestions.isEmpty()) {
                    doctorQuestions = List.of("Please review these results with your doctor.");
                }
                List<MedicalReport.LabValue> labValues = readLabValues(node.get("labValues"));
                return MedicalReport.AnalysisResult.builder()
                        .summary(summary.isBlank() ? "Analysis completed; review findings with your doctor." : summary)
                        .keyFindings(keyFindings)
                        .riskLevel(riskLevel)
                        .recommendations(recommendations)
                        .doctorQuestions(doctorQuestions)
                        .labValues(labValues)
                        .build();
            }
        } catch (Exception e) {
            log.warn("Failed to parse AI analysis JSON; falling back to UNKNOWN riskLevel: {}", e.getMessage());
        }

        return MedicalReport.AnalysisResult.builder()
                .summary(trimmed.length() > 500 ? trimmed.substring(0, 500) : trimmed)
                .keyFindings(List.of())
                .riskLevel("UNKNOWN")
                .recommendations(List.of("Please consult your healthcare provider for a complete evaluation."))
                .doctorQuestions(List.of("Please review these results with your doctor."))
                .build();
    }

    private List<String> readStringList(JsonNode arrayNode) {
        if (arrayNode == null || !arrayNode.isArray()) {
            return List.of();
        }
        List<String> items = new ArrayList<>();
        for (JsonNode item : arrayNode) {
            if (item != null && item.isTextual() && !item.asText().isBlank()) {
                items.add(item.asText());
            }
        }
        return items;
    }

    private List<MedicalReport.LabValue> readLabValues(JsonNode arrayNode) {
        if (arrayNode == null || !arrayNode.isArray()) {
            return List.of();
        }
        List<MedicalReport.LabValue> values = new ArrayList<>();
        for (JsonNode item : arrayNode) {
            if (item == null || !item.isObject()) {
                continue;
            }
            String name = item.hasNonNull("name") ? item.get("name").asText().trim() : "";
            String value = item.hasNonNull("value") ? item.get("value").asText().trim() : "";
            if (name.isBlank() || value.isBlank()) {
                continue;
            }
            values.add(MedicalReport.LabValue.builder()
                    .name(name)
                    .value(value)
                    .unit(item.hasNonNull("unit") ? item.get("unit").asText().trim() : "")
                    .referenceRange(item.hasNonNull("referenceRange") ? item.get("referenceRange").asText().trim() : "")
                    .status(item.hasNonNull("status") ? item.get("status").asText().trim().toUpperCase() : "UNKNOWN")
                    .build());
        }
        return values;
    }
}

