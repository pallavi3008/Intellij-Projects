package org.jecrcuniversity;

import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

@Component
@Lazy
public class Battery {

    public Battery() {
        System.out.println("Battery Bean Created");
    }

    public void batteryInfo() {
        System.out.println("Battery is Ready");
    }
}