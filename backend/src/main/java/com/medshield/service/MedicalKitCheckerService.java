import com.medshield.dto.MedicalKitRequest;
import com.medshield.dto.MedicalKitResponse;
import com.medshield.model.MedicalKit;
import com.medshield.model.User;
import com.medshield.repository.MedicalKitRepository;
import com.medshield.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class MedicalKitCheckerService {

    private final OpenAIClientService openAIClientService;
    private final MedicalKitRepository medicalKitRepository;
    private final UserRepository userRepository;

    private static final Map<String, List<String>> ESSENTIAL_ITEMS = Map.of(
            "RURAL", List.of("Bandages", "Antiseptic", "Gauze", "Scissors", "Tweezers", "Thermometer",
                    "Pain relievers", "Antibiotic ointment", "Burn cream", "Splint", "Emergency blanket",
                    "Flashlight", "Water purification tablets", "Snake bite kit"),
            "URBAN", List.of("Bandages", "Antiseptic", "Gauze", "Scissors", "Thermometer",
                    "Pain relievers", "Antibiotic ointment", "Burn cream", "Adhesive tape",
                    "Disposable gloves", "CPR mask"),
            "SUBURBAN", List.of("Bandages", "Antiseptic", "Gauze", "Scissors", "Thermometer",
                    "Pain relievers", "Antibiotic ointment", "Burn cream", "Adhesive tape",
                    "Disposable gloves", "Emergency blanket"));

    @Transactional
    public MedicalKitResponse analyzeKit(MedicalKitRequest request, Long userId) {
        try {
            // Get AI analysis
            String aiAnalysis = getAIAnalysis(request);

            // Calculate completeness score
            int completenessScore = calculateCompletenessScore(request);

            // Identify missing items
            List<MedicalKitResponse.MissingItem> missingItems = identifyMissingItems(request);

            // Get recommendations
            List<String> recommendations = generateRecommendations(request, aiAnalysis);

            // Check for expiring items
            List<MedicalKitResponse.ExpiringItem> expiringItems = checkExpiringItems(request);

            // Save to database if userId provided
            if (userId != null) {
                saveMedicalKit(request, userId, completenessScore);
            }

            return MedicalKitResponse.builder()
                    .completenessScore(completenessScore)
                    .missingItems(missingItems)
                    .recommendations(recommendations)
                    .analysisSummary(aiAnalysis)
                    .expiringItems(expiringItems)
                    .build();

        } catch (Exception e) {
            log.error("Error analyzing medical kit", e);
            return getFallbackAnalysis(request);
        }
    }

    private String getAIAnalysis(MedicalKitRequest request) {
        if (!openAIClientService.isConfigured()) {
            return "Basic analysis completed. OpenAI integration not configured.";
        }

        try {
            String itemsList = request.getItems().stream()
                    .map(item -> String.format("%s (%d)", item.getName(), item.getQuantity()))
                    .collect(Collectors.joining(", "));

            String prompt = String.format("""
                    Analyze this medical emergency kit for a %s location with family size %d:

                    Items: %s
                    Special conditions: %s

                    Provide:
                    1. Overall assessment
                    2. Critical gaps
                    3. Specific recommendations based on location and family needs
                    4. Priority improvements

                    Keep response concise and actionable.
                    """,
                    request.getLocationType() != null ? request.getLocationType() : "general",
                    request.getFamilySize() != null ? request.getFamilySize() : 4,
                    itemsList,
                    request.getSpecialConditions() != null ? String.join(", ", request.getSpecialConditions())
                            : "None");

            List<Map<String, String>> messages = List.of(
                    Map.of("role", "system", "content", "You are a medical emergency preparedness expert."),
                    Map.of("role", "user", "content", prompt));

            return openAIClientService.chatCompletion(messages, 0.3, 400);

        } catch (Exception e) {
            log.error("Error getting AI analysis", e);
            return "AI analysis unavailable. Using rule-based assessment.";
        }
    }

    private int calculateCompletenessScore(MedicalKitRequest request) {
        String locationType = request.getLocationType() != null ? request.getLocationType() : "SUBURBAN";
        List<String> essentialItems = ESSENTIAL_ITEMS.getOrDefault(locationType, ESSENTIAL_ITEMS.get("SUBURBAN"));

        Set<String> userItems = request.getItems().stream()
                .map(item -> item.getName().toLowerCase())
                .collect(Collectors.toSet());

        long matchCount = essentialItems.stream()
                .filter(essential -> userItems.stream()
                        .anyMatch(userItem -> userItem.contains(essential.toLowerCase())))
                .count();

        return (int) ((matchCount * 100.0) / essentialItems.size());
    }

    private List<MedicalKitResponse.MissingItem> identifyMissingItems(MedicalKitRequest request) {
        String locationType = request.getLocationType() != null ? request.getLocationType() : "SUBURBAN";
        List<String> essentialItems = ESSENTIAL_ITEMS.getOrDefault(locationType, ESSENTIAL_ITEMS.get("SUBURBAN"));

        Set<String> userItems = request.getItems().stream()
                .map(item -> item.getName().toLowerCase())
                .collect(Collectors.toSet());

        return essentialItems.stream()
                .filter(essential -> userItems.stream()
                        .noneMatch(userItem -> userItem.contains(essential.toLowerCase())))
                .map(missing -> MedicalKitResponse.MissingItem.builder()
                        .itemName(missing)
                        .category(categorizeItem(missing))
                        .priority(determinePriority(missing))
                        .reason(getReasonForItem(missing))
                        .build())
                .collect(Collectors.toList());
    }

    private List<String> generateRecommendations(MedicalKitRequest request, String aiAnalysis) {
        List<String> recommendations = new ArrayList<>();

        // Basic recommendations
        if (request.getFamilySize() != null && request.getFamilySize() > 4) {
            recommendations.add("Consider increasing quantities for larger family size");
        }

        if (request.getSpecialConditions() != null && !request.getSpecialConditions().isEmpty()) {
            recommendations.add("Add specific medications for mentioned medical conditions");
        }

        if ("RURAL".equals(request.getLocationType())) {
            recommendations.add("Include extra supplies for delayed emergency response");
            recommendations.add("Add water purification and emergency shelter items");
        }

        // Add general recommendations
        recommendations.add("Check and replace expired items every 6 months");
        recommendations.add("Store kit in easily accessible location");
        recommendations.add("Include emergency contact information");

        return recommendations;
    }

    private List<MedicalKitResponse.ExpiringItem> checkExpiringItems(MedicalKitRequest request) {
        LocalDate now = LocalDate.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        return request.getItems().stream()
                .filter(item -> item.getExpiryDate() != null && !item.getExpiryDate().isEmpty())
                .map(item -> {
                    try {
                        LocalDate expiryDate = LocalDate.parse(item.getExpiryDate(), formatter);
                        long daysUntilExpiry = ChronoUnit.DAYS.between(now, expiryDate);

                        if (daysUntilExpiry < 90) { // Less than 3 months
                            return MedicalKitResponse.ExpiringItem.builder()
                                    .itemName(item.getName())
                                    .expiryDate(item.getExpiryDate())
                                    .daysUntilExpiry((int) daysUntilExpiry)
                                    .build();
                        }
                    } catch (Exception e) {
                        log.warn("Invalid expiry date format for item: {}", item.getName());
                    }
                    return null;
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    private void saveMedicalKit(MedicalKitRequest request, Long userId, int completenessScore) {
        // Note: This is a placeholder. In production, you should use UUID and
        // UserRepository
        // For now, we'll skip saving if userId is provided as Long
        // TODO: Update to use UUID when integrating with authentication

        List<MedicalKit.KitItem> kitItems = request.getItems().stream()
                .map(dto -> MedicalKit.KitItem.builder()
                        .name(dto.getName())
                        .quantity(dto.getQuantity())
                        .category(dto.getCategory())
                        .expiryDate(dto.getExpiryDate())
                        .notes(dto.getNotes())
                        .build())
                .collect(Collectors.toList());

        Optional<MedicalKit> existingKit = medicalKitRepository.findByUserId(userId);

        if (existingKit.isPresent()) {
            MedicalKit kit = existingKit.get();
            kit.setItems(kitItems);
            kit.setCompletenessScore(completenessScore);
            kit.setLocationType(request.getLocationType());
            kit.setFamilySize(request.getFamilySize());
            kit.setSpecialConditions(request.getSpecialConditions());
            medicalKitRepository.save(kit);
        } else {
            MedicalKit newKit = MedicalKit.builder()
                    .user(user)
                    .items(kitItems)
                    .completenessScore(completenessScore)
                    .locationType(request.getLocationType())
                    .familySize(request.getFamilySize())
                    .specialConditions(request.getSpecialConditions())
                    .build();
            medicalKitRepository.save(newKit);
        }
    }

    private MedicalKitResponse getFallbackAnalysis(MedicalKitRequest request) {
        return MedicalKitResponse.builder()
                .completenessScore(calculateCompletenessScore(request))
                .missingItems(identifyMissingItems(request))
                .recommendations(List.of("Unable to perform detailed analysis. Please check essential items manually."))
                .analysisSummary("Basic analysis completed.")
                .expiringItems(checkExpiringItems(request))
                .build();
    }

    private String categorizeItem(String item) {
        String lower = item.toLowerCase();
        if (lower.contains("bandage") || lower.contains("gauze") || lower.contains("tape")) {
            return "BANDAGE";
        } else if (lower.contains("pain") || lower.contains("antibiotic") || lower.contains("cream")) {
            return "MEDICATION";
        } else if (lower.contains("scissors") || lower.contains("tweezers") || lower.contains("thermometer")) {
            return "TOOL";
        }
        return "SUPPLY";
    }

    private String determinePriority(String item) {
        String lower = item.toLowerCase();
        if (lower.contains("bandage") || lower.contains("antiseptic") || lower.contains("gauze")) {
            return "CRITICAL";
        } else if (lower.contains("pain") || lower.contains("thermometer") || lower.contains("scissors")) {
            return "HIGH";
        }
        return "MEDIUM";
    }

    private String getReasonForItem(String item) {
        return "Essential for emergency first aid and medical response";
    }

    public Optional<MedicalKit> getUserKit(Long userId) {
        return medicalKitRepository.findByUserId(userId);
    }
}
