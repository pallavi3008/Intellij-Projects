package com.example.student.serviceImpl;

import com.example.student.dto.StudentRequestDto;
import com.example.student.dto.StudentResponseDto;
import com.example.student.entity.Student;
import com.example.student.exception.DuplicateStudentDataException;
import com.example.student.exception.StudentNotFoundException;
import com.example.student.repository.StudentRepository;
import com.example.student.service.StudentService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class StudentServiceImpl implements StudentService {

    private final StudentRepository repository;

    public StudentServiceImpl(StudentRepository repository) {
        this.repository = repository;
    }

    // Request DTO -> Entity (id and deleted are controlled by the server)
    private Student mapToEntity(StudentRequestDto dto) {
        Student student = new Student();
        student.setName(dto.getName().trim());
        student.setEmail(dto.getEmail().trim().toLowerCase());
        student.setAge(dto.getAge());
        student.setRollNo(dto.getRollNo());
        student.setSubject(dto.getSubject().trim());
        student.setDeleted(false);
        return student;
    }

    // Entity -> Response DTO (deleted is deliberately not exposed)
    private StudentResponseDto mapToDto(Student student) {
        StudentResponseDto dto = new StudentResponseDto();
        dto.setId(student.getId());
        dto.setName(student.getName());
        dto.setEmail(student.getEmail());
        dto.setAge(student.getAge());
        dto.setRollNo(student.getRollNo());
        dto.setSubject(student.getSubject());
        return dto;
    }

    private Student getActiveStudent(Long id) {
        return repository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new StudentNotFoundException(id));
    }

    private void checkUniqueForCreate(StudentRequestDto dto) {
        String email = dto.getEmail().trim().toLowerCase();
        int rollNo = dto.getRollNo();
        if (repository.existsByEmail(email)) {
            throw new DuplicateStudentDataException("Email already exists: " + email);
        }
        if (repository.existsByRollNo(rollNo)) {
            throw new DuplicateStudentDataException("Roll number already exists: " + rollNo);
        }
    }

    @Override
    public StudentResponseDto createStudent(StudentRequestDto dto) {
        checkUniqueForCreate(dto);
        return mapToDto(repository.save(mapToEntity(dto)));
    }

    @Override
    @Transactional(readOnly = true)
    public StudentResponseDto getStudentById(Long id) {
        return mapToDto(getActiveStudent(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentResponseDto> getAllStudents() {
        return repository.findByDeletedFalse().stream()
                .map(this::mapToDto)
                .toList();
    }

    @Override
    public StudentResponseDto updateStudent(Long id, StudentRequestDto dto) {
        Student student = getActiveStudent(id);
        String email = dto.getEmail().trim().toLowerCase();
        int rollNo = dto.getRollNo();

        if (repository.existsByEmailAndIdNot(email, id)) {
            throw new DuplicateStudentDataException("Email already exists: " + email);
        }
        if (repository.existsByRollNoAndIdNot(rollNo, id)) {
            throw new DuplicateStudentDataException("Roll number already exists: " + rollNo);
        }

        student.setName(dto.getName().trim());
        student.setEmail(email);
        student.setAge(dto.getAge());
        student.setRollNo(rollNo);
        student.setSubject(dto.getSubject().trim());

        return mapToDto(repository.save(student));
    }

    @Override
    public void deleteStudent(Long id) {
        Student student = repository.findById(id)
                .orElseThrow(() -> new StudentNotFoundException(id));
        repository.delete(student);
    }

    @Override
    public void softDeleteStudent(Long id) {
        Student student = getActiveStudent(id);
        student.setDeleted(true);
        repository.save(student);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentResponseDto> searchStudents(String name) {
        return repository.findByNameContainingIgnoreCaseAndDeletedFalse(name.trim())
                .stream()
                .map(this::mapToDto)
                .toList();
    }
}
