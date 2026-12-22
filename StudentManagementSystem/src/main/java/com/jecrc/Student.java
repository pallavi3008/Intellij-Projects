package com.jecrc;

import com.jecrc.Department;

private int studentId;
    private String studentName;

    private Department department;
    private College college;

    // Constructor Injection
    public Student(int studentId, String studentName) {
        this.studentId = studentId;
        this.studentName = studentName;
    }

    // Setter Injection
    public void setDepartment(Department department) {
        this.department = department;
    }

    public void setCollege(College college) {
        this.college = college;
    }

    // Getters
    public int getStudentId() {
        return studentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public Department getDepartment() {
        return department;
    }

    public College getCollege() {
        return college;
    }

    // Display Student Details
    public void displayStudent() {

        System.out.println(" STUDENT DETAILS");

        System.out.println("Student ID: " + studentId);
        System.out.println("Student Name: " + studentName);

        System.out.println("DEPARTMENT");
        department.displayDepartment();

        System.out.println(" COLLEGE");
        college.displayCollege();
    }
}