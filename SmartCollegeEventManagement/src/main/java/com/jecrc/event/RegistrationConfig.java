package com.jecrc.event;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class RegistrationConfig {

    @Value("${registration.enabled}")
    private boolean enabled;

    @Value("${registration.max-participants}")
    private int maxParticipants;

    @Value("${registration.fee}")
    private double fee;

    @Value("${registration.discount}")
    private double discount;

    @Value("${registration.last-date}")
    private String lastDate;

    public boolean isEnabled() {
        return enabled;
    }

    public int getMaxParticipants() {
        return maxParticipants;
    }

    public double getFee() {
        return fee;
    }

    public double getDiscount() {
        return discount;
    }

    public String getLastDate() {
        return lastDate;
    }

    public String getRegistrationStatus() {
        return enabled ? "OPEN" : "CLOSED";
    }
}
