package com.entitykart.monolith.service;

import com.entitykart.monolith.dto.response.PincodeCheckResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.regex.Pattern;

@Service
@Slf4j
public class PincodeService {

    private static final Pattern INDIAN_PINCODE_PATTERN = Pattern.compile("^[1-9][0-9]{5}$");

    // Mapping of 2-digit PIN prefixes to representative hubs & states
    private static final Map<String, PincodeMetadata> HUB_MAP = Map.ofEntries(
            Map.entry("11", new PincodeMetadata("New Delhi", "Delhi", 2)),
            Map.entry("12", new PincodeMetadata("Gurugram / Faridabad", "Haryana", 2)),
            Map.entry("20", new PincodeMetadata("Noida / Ghaziabad", "Uttar Pradesh", 2)),
            Map.entry("22", new PincodeMetadata("Lucknow", "Uttar Pradesh", 3)),
            Map.entry("30", new PincodeMetadata("Jaipur", "Rajasthan", 3)),
            Map.entry("38", new PincodeMetadata("Ahmedabad", "Gujarat", 2)),
            Map.entry("39", new PincodeMetadata("Surat / Vadodara", "Gujarat", 2)),
            Map.entry("40", new PincodeMetadata("Mumbai", "Maharashtra", 2)),
            Map.entry("41", new PincodeMetadata("Pune", "Maharashtra", 2)),
            Map.entry("45", new PincodeMetadata("Indore", "Madhya Pradesh", 3)),
            Map.entry("46", new PincodeMetadata("Bhopal", "Madhya Pradesh", 3)),
            Map.entry("50", new PincodeMetadata("Hyderabad", "Telangana", 2)),
            Map.entry("56", new PincodeMetadata("Bengaluru", "Karnataka", 2)),
            Map.entry("60", new PincodeMetadata("Chennai", "Tamil Nadu", 2)),
            Map.entry("68", new PincodeMetadata("Kochi", "Kerala", 3)),
            Map.entry("70", new PincodeMetadata("Kolkata", "West Bengal", 2)),
            Map.entry("75", new PincodeMetadata("Bhubaneswar", "Odisha", 3)),
            Map.entry("80", new PincodeMetadata("Patna", "Bihar", 3))
    );

    // Fallback region resolver by 1st digit
    private static final Map<Character, String[]> REGION_FALLBACK = Map.of(
            '1', new String[]{"North Zone", "Delhi / Punjab / Haryana"},
            '2', new String[]{"Central-North Zone", "Uttar Pradesh / Uttarakhand"},
            '3', new String[]{"West Zone", "Gujarat / Rajasthan"},
            '4', new String[]{"Central-West Zone", "Maharashtra / MP"},
            '5', new String[]{"South-Central Zone", "Karnataka / AP / Telangana"},
            '6', new String[]{"South Zone", "Tamil Nadu / Kerala"},
            '7', new String[]{"East Zone", "West Bengal / North-East"},
            '8', new String[]{"East-Central Zone", "Bihar / Jharkhand"}
    );

    public PincodeCheckResponse checkPincode(String pincode) {
        if (pincode == null || !INDIAN_PINCODE_PATTERN.matcher(pincode.trim()).matches()) {
            return PincodeCheckResponse.builder()
                    .pincode(pincode)
                    .serviceable(false)
                    .codAvailable(false)
                    .message("Invalid Indian PIN code format (must be 6 digits starting with 1-9)")
                    .build();
        }

        String cleanPin = pincode.trim();
        String prefix = cleanPin.substring(0, 2);

        PincodeMetadata meta = HUB_MAP.get(prefix);
        String city;
        String state;
        int deliveryDays;

        if (meta != null) {
            city = meta.city;
            state = meta.state;
            deliveryDays = meta.estimatedDays;
        } else {
            char regionChar = cleanPin.charAt(0);
            String[] fallback = REGION_FALLBACK.getOrDefault(regionChar, new String[]{"All-India Hub", "India"});
            city = fallback[0];
            state = fallback[1];
            deliveryDays = 4; // Non-metro standard delivery
        }

        String promise = deliveryDays <= 2
                ? "Express Priority Delivery: Guaranteed in " + deliveryDays + " days"
                : "Standard Ground Delivery: Expected in " + deliveryDays + " business days";

        return PincodeCheckResponse.builder()
                .pincode(cleanPin)
                .serviceable(true)
                .city(city)
                .state(state)
                .estimatedDeliveryDays(deliveryDays)
                .deliveryPromise(promise)
                .codAvailable(true)
                .message("Serviceable for Cash on Delivery & Prepaid Orders")
                .build();
    }

    private static class PincodeMetadata {
        final String city;
        final String state;
        final int estimatedDays;

        PincodeMetadata(String city, String state, int estimatedDays) {
            this.city = city;
            this.state = state;
            this.estimatedDays = estimatedDays;
        }
    }
}
