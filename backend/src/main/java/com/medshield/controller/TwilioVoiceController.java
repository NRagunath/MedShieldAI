package com.medshield.controller;

import com.medshield.service.TwilioVoiceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/voice")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class TwilioVoiceController {

    private final TwilioVoiceService twilioVoiceService;

    @PostMapping("/call")
    public ResponseEntity<?> initiateCall(@RequestBody Map<String, String> request) {
        try {
            String toNumber = request.get("toNumber");
            String message = request.get("message");

            if (toNumber == null || toNumber.isEmpty()) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "Phone number is required");
                return ResponseEntity.badRequest().body(error);
            }

            String callSid = twilioVoiceService.initiateVoiceCall(toNumber, message);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Call initiated successfully");
            response.put("callSid", callSid);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "Failed to initiate call: " + e.getMessage());

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    @PostMapping("/emergency")
    public ResponseEntity<?> makeEmergencyCall(@RequestBody Map<String, String> request) {
        try {
            String toNumber = request.get("toNumber");
            String patientName = request.get("patientName");
            String emergencyType = request.get("emergencyType");
            String location = request.get("location");

            String callSid = twilioVoiceService.makeEmergencyCall(
                    toNumber, patientName, emergencyType, location);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Emergency call initiated");
            response.put("callSid", callSid);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "Failed to initiate emergency call: " + e.getMessage());

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    @PostMapping(value = "/webhook/incoming", produces = MediaType.APPLICATION_XML_VALUE)
    public String handleIncomingCall(
            @RequestParam("From") String from,
            @RequestParam("To") String to) {
        return twilioVoiceService.handleIncomingCall(from, to);
    }

    @PostMapping("/webhook/status")
    public ResponseEntity<Void> handleCallStatus(
            @RequestParam("CallSid") String callSid,
            @RequestParam("CallStatus") String callStatus) {
        twilioVoiceService.handleCallStatus(callSid, callStatus);
        return ResponseEntity.ok().build();
    }

    @PostMapping(value = "/twiml", produces = MediaType.APPLICATION_XML_VALUE)
    public String generateTwiML(@RequestBody Map<String, String> request) {
        String message = request.get("message");
        return twilioVoiceService.generateTwiML(message);
    }
}
