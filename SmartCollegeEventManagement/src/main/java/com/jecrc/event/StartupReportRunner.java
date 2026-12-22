package com.jecrc.event;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class StartupReportRunner implements ApplicationRunner {

    @Value("${spring.application.name}")
    private String applicationName;

    @Autowired
    private CollegeConfig college;

    @Autowired
    private EventConfig event;

    @Autowired
    private RegistrationConfig registration;

    @Override
    public void run(ApplicationArguments args) {

        System.out.println("\n======================================");
        System.out.println("       APPLICATION STARTUP REPORT");
        System.out.println("======================================");

        System.out.println("Application Name: "
                + applicationName);

        System.out.println("Academic Year: "
                + college.getAcademicYear());

        System.out.println("Department: "
                + college.getDepartment());

        System.out.println("Coordinator: "
                + college.getCoordinator());

        System.out.println("Event Category: "
                + event.getCategory());

        System.out.println("Event Organizer: "
                + event.getOrganizer());

        System.out.println("Maximum Participants: "
                + registration.getMaxParticipants());

        System.out.println("Registration Fee: Rs. "
                + registration.getFee());

        System.out.println("Discount: "
                + registration.getDiscount() + "%");

        System.out.println("Last Registration Date: "
                + registration.getLastDate());

        System.out.println("======================================");
    }
}

