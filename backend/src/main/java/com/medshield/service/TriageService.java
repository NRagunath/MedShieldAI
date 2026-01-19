package com.medshield.service;

import com.medshield.dto.TriageRequest;
import com.medshield.dto.TriageResponse;
import com.medshield.model.TriageAssessment;
import com.medshield.model.User;
import com.medshield.repository.TriageAssessmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TriageService {

    private final OpenAIClientService openAIClientService;
    private final TriageAssessmentRepository assessmentRepository;

    @Value("${ai.triage.hybrid.enabled:true}")
    private boolean hybridTriageEnabled;

    @Value("${ai.triage.ai-weight:0.6}")
    private double aiWeight;

    @Value("${ai.triage.rule-weight:0.4}")
    private double ruleWeight;

    @Transactional
    public TriageResponse assessSymptoms(TriageRequest request) {
        return assessSymptoms(request, null);
    }

    @Transactional
    public TriageResponse assessSymptoms(TriageRequest request, Long userId) {
        // Rule-based assessment
        int ruleBasedScore = calculateRuleBasedScore(request);

        // AI-powered assessment
        Integer aiScore = null;
        String aiReasoning = null;
        Double confidenceScore = null;

        if (hybridTriageEnabled && openAIClientService.isConfigured()) {
            try {
                Map<String, Object> aiAssessment = getAIAssessment(request);
                aiScore = (Integer) aiAssessment.get("score");
                aiReasoning = (String) aiAssessment.get("reasoning");
                confidenceScore = (Double) aiAssessment.get("confidence");
            } catch (Exception e) {
                log.error("Error getting AI assessment, falling back to rule-based only", e);
            }
        }

        // Calculate combined score
        int combinedScore = calculateCombinedScore(ruleBasedScore, aiScore);
        String urgencyLevel = getUrgencyLevel(combinedScore);
        List<String> possibleConditions = identifyPossibleConditions(request.getSymptoms());
        String recommendedSpecialty = determineSpecialty(request.getSymptoms(), possibleConditions);

        // Save assessment if userId provided
        if (userId != null) {
            saveAssessment(request, userId, ruleBasedScore, aiScore, combinedScore,
                    urgencyLevel, aiReasoning, confidenceScore, recommendedSpecialty, possibleConditions);
        }

        return TriageResponse.builder()
                .urgencyScore(combinedScore)
                .urgencyLevel(urgencyLevel)
                .recommendedAction(getRecommendedAction(combinedScore))
                .possibleConditions(possibleConditions)
                .recommendedSpecialty(recommendedSpecialty)
                .requiresImmediateAttention(combinedScore >= 8)
                .aiReasoning(aiReasoning)
                .confidenceScore(confidenceScore)
                .detailedAssessment(generateDetailedAssessment(request, combinedScore, aiReasoning))
                .alternativeDiagnoses(getAlternativeDiagnoses(possibleConditions))
                .build();
    }

    private Map<String, Object> getAIAssessment(TriageRequest request) {
        String symptomsText = String.join(", ", request.getSymptoms());
        String vitalSignsText = formatVitalSigns(request.getVitalSigns());

        String prompt = String.format("""
                Assess the following medical symptoms and provide a triage evaluation:

                Symptoms: %s
                Chief Complaint: %s
                Vital Signs: %s

                Provide:
                1. Urgency score (1-10)
                2. Brief clinical reasoning
                3. Confidence level (0.0-1.0)

                Format your response as:
                URGENCY: [score]
                REASONING: [clinical reasoning]
                CONFIDENCE: [confidence score]
                """,
                symptomsText,
                request.getChiefComplaint() != null ? request.getChiefComplaint() : "Not specified",
                vitalSignsText);

        List<Map<String, String>> messages = List.of(
                Map.of("role", "system", "content",
                        "You are a medical triage AI assistant. Provide accurate urgency assessments."),
                Map.of("role", "user", "content", prompt));

        String response = openAIClientService.chatCompletion(messages, 0.2, 300);

        return parseAIResponse(response);
    }

    private Map<String, Object> parseAIResponse(String response) {
        Map<String, Object> result = new HashMap<>();

        // Extract urgency score
        int score = 5; // default
        if (response.contains("URGENCY:")) {
            String urgencyLine = response.substring(response.indexOf("URGENCY:") + 8);
            String scoreStr = urgencyLine.split("\n")[0].trim();
            try {
                score = Integer.parseInt(scoreStr.replaceAll("[^0-9]", ""));
                score = Math.max(1, Math.min(10, score)); // Clamp to 1-10
            } catch (NumberFormatException e) {
                log.warn("Failed to parse urgency score from AI response");
            }
        }

        // Extract reasoning
        String reasoning = "AI assessment completed";
        if (response.contains("REASONING:")) {
            String reasoningLine = response.substring(response.indexOf("REASONING:") + 10);
            if (response.contains("CONFIDENCE:")) {
                reasoning = reasoningLine.substring(0, reasoningLine.indexOf("CONFIDENCE:")).trim();
            } else {
                reasoning = reasoningLine.trim();
            }
        }

        // Extract confidence
        double confidence = 0.7; // default
        if (response.contains("CONFIDENCE:")) {
            String confidenceLine = response.substring(response.indexOf("CONFIDENCE:") + 11);
            String confStr = confidenceLine.split("\n")[0].trim();
            try {
                confidence = Double.parseDouble(confStr.replaceAll("[^0-9.]", ""));
                confidence = Math.max(0.0, Math.min(1.0, confidence)); // Clamp to 0-1
            } catch (NumberFormatException e) {
                log.warn("Failed to parse confidence from AI response");
            }
        }

        result.put("score", score);
        result.put("reasoning", reasoning);
        result.put("confidence", confidence);

        return result;
    }

    private int calculateCombinedScore(int ruleBasedScore, Integer aiScore) {
        if (aiScore == null || !hybridTriageEnabled) {
            return ruleBasedScore;
        }

        // Weighted average
        double combined = (ruleBasedScore * ruleWeight) + (aiScore * aiWeight);
        return (int) Math.round(combined);
    }

    private int calculateRuleBasedScore(TriageRequest request) {
        int score = 5; // Base score

        List<String> symptoms = request.getSymptoms().stream()
                .map(String::toLowerCase)
                .toList();

        // Critical symptoms (9-10)
        if (symptoms.contains("chest pain") || symptoms.contains("difficulty breathing") ||
                symptoms.contains("severe bleeding") || symptoms.contains("unconscious") ||
                symptoms.contains("stroke symptoms") || symptoms.contains("seizure")) {
            score = 10;
        }
        // Severe symptoms (7-8)
        else if (symptoms.contains("high fever") || symptoms.contains("severe pain") ||
                symptoms.contains("vomiting blood") || symptoms.contains("confusion")) {
            score = 8;
        }
        // Moderate symptoms (5-6)
        else if (symptoms.contains("fever") || symptoms.contains("persistent cough") ||
                symptoms.contains("abdominal pain") || symptoms.contains("headache")) {
            score = 6;
        }
        // Mild symptoms (3-4)
        else if (symptoms.contains("cold") || symptoms.contains("minor pain") ||
                symptoms.contains("fatigue")) {
            score = 4;
        }

        // Adjust based on vital signs
        if (request.getVitalSigns() != null) {
            TriageRequest.VitalSigns vitals = request.getVitalSigns();

            // High heart rate
            if (vitals.getHeartRate() != null && vitals.getHeartRate() > 120) {
                score = Math.min(10, score + 2);
            }

            // High temperature
            if (vitals.getTemperature() != null && vitals.getTemperature() > 39.0) {
                score = Math.min(10, score + 1);
            }

            // Low oxygen saturation
            if (vitals.getOxygenSaturation() != null && vitals.getOxygenSaturation() < 90) {
                score = 10; // Critical
            }
        }

        return score;
    }

    private String getUrgencyLevel(int score) {
        if (score >= 9)
            return "CRITICAL";
        if (score >= 7)
            return "HIGH";
        if (score >= 5)
            return "MEDIUM";
        return "LOW";
    }

    private String getRecommendedAction(int score) {
        if (score >= 9) {
            return "Call emergency services immediately (911/108). Do not wait.";
        } else if (score >= 7) {
            return "Seek immediate medical attention at the nearest emergency room.";
        } else if (score >= 5) {
            return "Schedule a doctor consultation within 24 hours.";
        } else {
            return "Monitor symptoms. Schedule a routine consultation if symptoms persist.";
        }
    }

    private List<String> identifyPossibleConditions(List<String> symptoms) {
        List<String> conditions = new ArrayList<>();

        Set<String> symptomSet = new HashSet<>(symptoms.stream()
                .map(String::toLowerCase)
                .toList());

        // Cardiac conditions
        if (symptomSet.contains("chest pain") || symptomSet.contains("shortness of breath")) {
            conditions.add("Possible cardiac event");
        }

        // Respiratory conditions
        if (symptomSet.contains("cough") || symptomSet.contains("difficulty breathing")) {
            conditions.add("Respiratory infection");
        }

        // Infectious diseases
        if (symptomSet.contains("fever") && symptomSet.contains("headache")) {
            conditions.add("Viral/bacterial infection");
        }

        // Gastrointestinal
        if (symptomSet.contains("abdominal pain") || symptomSet.contains("vomiting")) {
            conditions.add("Gastrointestinal issue");
        }

        if (conditions.isEmpty()) {
            conditions.add("General consultation recommended");
        }

        return conditions;
    }

    private String determineSpecialty(List<String> symptoms, List<String> conditions) {
        Set<String> symptomSet = new HashSet<>(symptoms.stream()
                .map(String::toLowerCase)
                .toList());

        if (symptomSet.contains("chest pain") || symptomSet.contains("heart palpitations")) {
            return "Cardiology";
        }
        if (symptomSet.contains("difficulty breathing") || symptomSet.contains("asthma")) {
            return "Pulmonology";
        }
        if (symptomSet.contains("abdominal pain") || symptomSet.contains("digestive issues")) {
            return "Gastroenterology";
        }
        if (symptomSet.contains("skin rash") || symptomSet.contains("skin problem")) {
            return "Dermatology";
        }
        if (symptomSet.contains("joint pain") || symptomSet.contains("muscle pain")) {
            return "Orthopedics";
        }

        return "General Medicine";
    }

    private String formatVitalSigns(TriageRequest.VitalSigns vitals) {
        if (vitals == null) {
            return "Not provided";
        }

        List<String> parts = new ArrayList<>();
        if (vitals.getHeartRate() != null) {
            parts.add("HR: " + vitals.getHeartRate() + " bpm");
        }
        if (vitals.getBloodPressure() != null) {
            parts.add("BP: " + vitals.getBloodPressure());
        }
        if (vitals.getTemperature() != null) {
            parts.add("Temp: " + vitals.getTemperature() + "°C");
        }
        if (vitals.getRespiratoryRate() != null) {
            parts.add("RR: " + vitals.getRespiratoryRate() + "/min");
        }
        if (vitals.getOxygenSaturation() != null) {
            parts.add("SpO2: " + vitals.getOxygenSaturation() + "%");
        }

        return parts.isEmpty() ? "Not provided" : String.join(", ", parts);
    }

    private String generateDetailedAssessment(TriageRequest request, int score, String aiReasoning) {
        StringBuilder assessment = new StringBuilder();
        assessment.append("Triage Assessment Summary:\n\n");
        assessment.append("Urgency Score: ").append(score).append("/10\n");
        assessment.append("Symptoms: ").append(String.join(", ", request.getSymptoms())).append("\n");

        if (request.getVitalSigns() != null) {
            assessment.append("Vital Signs: ").append(formatVitalSigns(request.getVitalSigns())).append("\n");
        }

        if (aiReasoning != null) {
            assessment.append("\nAI Clinical Reasoning:\n").append(aiReasoning);
        }

        return assessment.toString();
    }

    private List<String> getAlternativeDiagnoses(List<String> possibleConditions) {
        // Return empty list for now, could be enhanced with AI
        return new ArrayList<>();
    }

    private void saveAssessment(TriageRequest request, Long userId, int ruleBasedScore,
            Integer aiScore, int combinedScore, String urgencyLevel,
            String aiReasoning, Double confidenceScore,
            String recommendedSpecialty, List<String> possibleConditions) {
        User user = new User();
        user.setId(userId);

        Map<String, Object> vitalSignsMap = new HashMap<>();
        if (request.getVitalSigns() != null) {
            TriageRequest.VitalSigns vitals = request.getVitalSigns();
            if (vitals.getHeartRate() != null)
                vitalSignsMap.put("heartRate", vitals.getHeartRate());
            if (vitals.getBloodPressure() != null)
                vitalSignsMap.put("bloodPressure", vitals.getBloodPressure());
            if (vitals.getTemperature() != null)
                vitalSignsMap.put("temperature", vitals.getTemperature());
            if (vitals.getRespiratoryRate() != null)
                vitalSignsMap.put("respiratoryRate", vitals.getRespiratoryRate());
            if (vitals.getOxygenSaturation() != null)
                vitalSignsMap.put("oxygenSaturation", vitals.getOxygenSaturation());
        }

        TriageAssessment assessment = TriageAssessment.builder()
                .user(user)
                .symptoms(request.getSymptoms())
                .vitalSigns(vitalSignsMap)
                .chiefComplaint(request.getChiefComplaint())
                .ruleBasedScore(ruleBasedScore)
                .aiScore(aiScore)
                .combinedUrgencyScore(combinedScore)
                .urgencyLevel(urgencyLevel)
                .aiReasoning(aiReasoning)
                .recommendedAction(getRecommendedAction(combinedScore))
                .recommendedSpecialty(recommendedSpecialty)
                .possibleConditions(possibleConditions)
                .confidenceScore(confidenceScore)
                .requiresImmediateAttention(combinedScore >= 8)
                .build();

        assessmentRepository.save(assessment);
    }

    public List<TriageAssessment> getUserHistory(Long userId) {
        return assessmentRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }
}
