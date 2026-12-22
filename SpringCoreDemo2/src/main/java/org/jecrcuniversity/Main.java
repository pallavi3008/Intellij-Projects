
package org.jecrcuniversity;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;

    public class Main {

        public static void main(String[] args) {

            // Create Spring Container
            AnnotationConfigApplicationContext context =
                    new AnnotationConfigApplicationContext(AppConfig.class);

            // Get Register object from Spring
            Register register = context.getBean(Register.class);

            // Create student
            User student = new User(
                    "Pallavi",
                    "pallavi@gmail.com",
                    "9876543210"
            );

            // Create event
            Event event = new Event(
                    "Tech Fest 2026",
                    "JECRC University Auditorium",
                    "15 November 2026"
            );

            // Register using Email
            register.registerStudent(student, event, "email");

            // Register using SMS
            register.registerStudent(student, event, "sms");

            // Close Spring Container
            context.close();
        }
    }

