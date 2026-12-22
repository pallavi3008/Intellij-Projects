package com.jecrc.event;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class WelcomeRunner implements CommandLineRunner {

    @Autowired
    private CollegeConfig college;

    @Autowired
    private EventConfig event;

    @Autowired
    private RegistrationConfig registration;

    @Override
    public void run(String... args) {

        System.out.println("\n======================================");
        System.out.println("       WELCOME TO TECHFEST 2026");
        System.out.println("======================================");

        System.out.println("College Name: "
                + college.getCollegeName());

        System.out.println("Location: "
                + college.getLocation());

        System.out.println("Event Name: "
                + event.getEventName());

        System.out.println("Event Venue: "
                + event.getVenue());

        System.out.println("Event Date: "
                + event.getDate());

        System.out.println("Registration Status: "
                + registration.getRegistrationStatus());

        System.out.println("======================================");
    }
}

