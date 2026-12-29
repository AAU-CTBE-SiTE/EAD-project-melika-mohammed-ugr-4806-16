package com.equb.equb.config;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

// A class with setters, not a record, so that /actuator/refresh can change the value while the service runs.
@Validated
@ConfigurationProperties("equb")
public class EqubProperties {

    // The highest member limit that an ADMIN may choose for one equb.
    @Min(2)
    private int maxMembers;

    public int getMaxMembers() {
        return maxMembers;
    }

    public void setMaxMembers(int maxMembers) {
        this.maxMembers = maxMembers;
    }
}
