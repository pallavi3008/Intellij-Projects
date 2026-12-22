package com.example.student.exception;

public class DuplicateStudentDataException extends RuntimeException {
    public DuplicateStudentDataException(String message) {
        super(message);
    }
}
