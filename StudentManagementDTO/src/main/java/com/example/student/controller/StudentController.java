package com.example.student.controller;

import com.example.student.dto.StudentRequestDto;
import com.example.student.dto.StudentResponseDto;
import com.example.student.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentService service;

    public StudentController(StudentService service) {
        this.service = service;
    }

    @PostMapping("/create")
    public ResponseEntity<StudentResponseDto> createStudent(
            @Valid @RequestBody StudentRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.createStudent(dto));
    }

    @GetMapping("/get")
    public ResponseEntity<StudentResponseDto> getStudent(@RequestParam Long id) {
        return ResponseEntity.ok(service.getStudentById(id));
    }

    @GetMapping("/getAll")
    public ResponseEntity<List<StudentResponseDto>> getAllStudents() {
        return ResponseEntity.ok(service.getAllStudents());
    }

    @PutMapping("/update")
    public ResponseEntity<StudentResponseDto> updateStudent(
            @RequestParam Long id, @Valid @RequestBody StudentRequestDto dto) {
        return ResponseEntity.ok(service.updateStudent(id, dto));
    }

    @DeleteMapping("/delete")
    public ResponseEntity<Void> deleteStudent(@RequestParam Long id) {
        service.deleteStudent(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/delete-soft")
    public ResponseEntity<Void> softDeleteStudent(@RequestParam Long id) {
        service.softDeleteStudent(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/search")
    public ResponseEntity<List<StudentResponseDto>> searchStudents(
            @RequestParam String name) {
        return ResponseEntity.ok(service.searchStudents(name));
    }
}
