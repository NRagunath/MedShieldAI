package com.medshield.service;

import com.medshield.dto.SOSRequest;
import com.medshield.dto.SOSResponse;
import com.medshield.model.EmergencyCase;
import com.medshield.model.User;
import com.medshield.repository.EmergencyCaseRepository;
import com.medshield.repository.UserRepository;
import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmergencySOSService {

    @Value("${twilio.account.sid}")
    private String twilioAccountSid;

    @Value("${twilio.auth.token}")
    private String twilioAuthToken;

    @Value("${twilio.phone.number}")
    private String twilioPhoneNumber;

    private final UserRepository userRepository;
    private final EmergencyCaseRepository emergencyCaseRepository;
    private final GeometryFactory geometryFactory = new GeometryFactory();

    @Transactional
    public SOSResponse sendEmergencySOS(UUID userId, SOSRequest request) {
        // Initialize Twilio
        Twilio.init(twilioAccountSid, twilioAuthToken);

        // Get user details
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Create emergency case
        Point location = geometryFactory.createPoint(
                new Coordinate(request.getLocation().getLongitude(), request.getLocation().getLatitude()));
        location.setSRID(4326);

        EmergencyCase emergencyCase = EmergencyCase.builder()
                .userId(userId)
                .emergencyType(request.getEmergencyType())
                .location(location)
                .symptoms(request.getSymptoms())
                .urgencyScore(request.getUrgencyScore())
                .status("ACTIVE")
                .build();

        emergencyCaseRepository.save(emergencyCase);

        // Build SOS message
        String sosMessage = buildSOSMessage(user, request);

        // Send SMS to emergency contacts
        List<String> sentTo = new ArrayList<>();
        List<String> failedTo = new ArrayList<>();

        Map<String, Object> medicalInfo = user.getMedicalInfo();
        if (medicalInfo != null && medicalInfo.containsKey("emergency_contacts")) {
            @SuppressWarnings("unchecked")
            List<Map<String, String>> emergencyContacts = (List<Map<String, String>>) medicalInfo
                    .get("emergency_contacts");

            for (Map<String, String> contact : emergencyContacts) {
                String phoneNumber = contact.get("phone");
                try {
                    Message message = Message.creator(
                            new PhoneNumber(phoneNumber),
                            new PhoneNumber(twilioPhoneNumber),
                            sosMessage).create();

                    sentTo.add(phoneNumber);
                    log.info("SOS sent to {} - SID: {}", phoneNumber, message.getSid());
                } catch (Exception e) {
                    failedTo.add(phoneNumber);
                    log.error("Failed to send SOS to {}", phoneNumber, e);
                }
            }
        }

        return SOSResponse.builder()
                .emergencyCaseId(emergencyCase.getId())
                .sentTo(sentTo)
                .failedTo(failedTo)
                .message("Emergency SOS sent successfully")
                .timestamp(System.currentTimeMillis())
                .build();
    }

    private String buildSOSMessage(User user, SOSRequest request) {
        StringBuilder message = new StringBuilder();
        message.append("🚨 EMERGENCY ALERT - MediShieldAI\n\n");
        message.append("Patient: ").append(user.getFullName()).append("\n");
        message.append("Emergency: ").append(request.getEmergencyType()).append("\n");
        message.append("Urgency: ").append(request.getUrgencyScore()).append("/10\n\n");

        if (request.getLocation() != null) {
            message.append("Location: \n");
            message.append("Lat: ").append(request.getLocation().getLatitude()).append("\n");
            message.append("Lon: ").append(request.getLocation().getLongitude()).append("\n");
            message.append("Google Maps: https://maps.google.com/?q=")
                    .append(request.getLocation().getLatitude())
                    .append(",")
                    .append(request.getLocation().getLongitude())
                    .append("\n\n");
        }

        Map<String, Object> medicalInfo = user.getMedicalInfo();
        if (medicalInfo != null) {
            if (medicalInfo.containsKey("blood_type")) {
                message.append("Blood Type: ").append(medicalInfo.get("blood_type")).append("\n");
            }
            if (medicalInfo.containsKey("allergies")) {
                message.append("Allergies: ").append(medicalInfo.get("allergies")).append("\n");
            }
        }

        message.append("\nPlease respond immediately!");
        return message.toString();
    }
}
