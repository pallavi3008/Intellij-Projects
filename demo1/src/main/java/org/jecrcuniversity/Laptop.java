package org.jecrcuniversity;

import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

@Component
public class Laptop {

    private final Battery battery;

    public Laptop(@Lazy Battery battery) {
        this.battery = battery;
    }

    public void startLaptop() {
        System.out.println("Laptop is starting");
        battery.batteryInfo();
    }
}