package com.medshield.service;

import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Call;
import com.twilio.type.PhoneNumber;
import com.twilio.twiml.VoiceResponse;
import com.twilio.twiml.voice.Say;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.net.URI;

@Service
@Slf4j
public class TwilioVoiceService {

    @Value("${twilio.account.sid:}")
    private String accountSid;

    @Value("${twilio.auth.token:}")
    private String authToken;

    @Value("${twilio.phone.number:}")
    private String twilioPhoneNumber;

    @PostConstruct
    public void init() {
        if (accountSid != null && !accountSid.isEmpty() && authToken != null && !authToken.isEmpty()) {
            Twilio.init(accountSid, authToken);
            log.info("Twilio Voice Service initialized");
        } else {
            log.warn("Twilio credentials not configured - voice calls will be disabled");
        }
    }

    /**
     * Initiate an outbound voice call
     */
    public String initiateVoiceCall(String toNumber, String message) {
        if (accountSid == null || accountSid.isEmpty()) {
            throw new IllegalStateException("Twilio not configured");
        }

        try {
            // Generate TwiML for the call
            String twimlUrl = generateTwiMLUrl(message);

            Call call = Call.creator(
                    new PhoneNumber(toNumber),
                    new PhoneNumber(twilioPhoneNumber),
                    URI.create(twimlUrl)).create();

            log.info("Voice call initiated: {} to {}", call.getSid(), toNumber);
            return call.getSid();
        } catch (Exception e) {
            log.error("Failed to initiate voice call", e);
            throw new RuntimeException("Failed to initiate voice call: " + e.getMessage());
        }
    }

    /**
     * Generate TwiML response for voice message
     */
    public String generateTwiML(String message) {
        Say say = new Say.Builder(message)
                .voice(Say.Voice.ALICE)
                .language(Say.Language.EN_US)
                .build();

        VoiceResponse response = new VoiceResponse.Builder()
                .say(say)
                .build();

        return response.toXml();
    }

    /**
     * Generate TwiML URL (in production, this should be a webhook endpoint)
     */
    private String generateTwiMLUrl(String message) {
        // In production, this should return a URL to your webhook endpoint
        // For now, we'll use Twilio's TwiML Bins or a simple echo endpoint
        // This is a placeholder - you'll need to implement a webhook endpoint
        return "http://demo.twilio.com/docs/voice.xml";
    }

    /**
     * Handle incoming call webhook
     */
    public String handleIncomingCall(String from, String to) {
        log.info("Incoming call from {} to {}", from, to);

        String message = "Thank you for calling MedShield AI. " +
                "This is an automated emergency health assistant. " +
                "Please visit our website or mobile app for assistance.";

        return generateTwiML(message);
    }

    /**
     * Handle call status callback
     */
    public void handleCallStatus(String callSid, String callStatus) {
        log.info("Call {} status: {}", callSid, callStatus);
        // You can save call status to database or trigger other actions
    }

    /**
     * Make emergency voice call
     */
    public String makeEmergencyCall(String toNumber, String patientName, String emergencyType, String location) {
        String message = String.format(
                "Emergency alert from MedShield AI. " +
                        "Patient %s requires immediate assistance. " +
                        "Emergency type: %s. " +
                        "Location: %s. " +
                        "Please respond immediately.",
                patientName, emergencyType, location);

        return initiateVoiceCall(toNumber, message);
    }
}
