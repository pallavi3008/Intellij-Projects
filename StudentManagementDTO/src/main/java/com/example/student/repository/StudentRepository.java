package com.example.student.repository;


import com.example.student.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentRepository extends JpaRepository<Student, Long> {

    Optional<Student> findByIdAndDeletedFalse(Long id);

    List<Student> findByDeletedFalse();

    boolean existsByEmail(String email);

    boolean existsByRollNo(int rollNo);

    boolean existsByEmailAndIdNot(String email, Long id);

    boolean existsByRollNoAndIdNot(int rollNo, Long id);

    List<Student> findByNameContainingIgnoreCaseAndDeletedFalse(String name);
}