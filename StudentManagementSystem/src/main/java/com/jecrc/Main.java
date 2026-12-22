package com.jecrc;

import org.springframework.context.ApplicationContext;
import org.springframework.context.support.ClassPathXmlApplicationContext;

public class Main {

    public static void main(String[] args) {

        // Load Spring Container
        ApplicationContext context =
                new ClassPathXmlApplicationContext("beans.xml");

        // Get Student Bean from Spring
        Student student = context.getBean("student", Student.class);

        // Display Details
        student.displayStudent();
    }
}
