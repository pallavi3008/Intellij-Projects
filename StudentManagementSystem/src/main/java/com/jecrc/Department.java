package com.jecrc;

public class Department {


    private String departmentName;
    private String hod;

    // Constructor
    public Department(String departmentName, String hod) {
        this.departmentName = departmentName;
        this.hod = hod;
    }

    // Getters
    public String getDepartmentName() {
        return departmentName;
    }

    public String getHod() {
        return hod;
    }

    // Display method
    public void displayDepartment() {
        System.out.println("Department Name: " + departmentName);
        System.out.println("HOD: " + hod);
    }
}