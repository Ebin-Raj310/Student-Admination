package com.student.AdmissionForm.repository;

import com.student.AdmissionForm.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StudentRepository extends JpaRepository<Student, Long> {
    boolean existsByEmail(String email);
    boolean existsByEmailAndIdNot(String email, Long id);
    List<Student> findByStudentNameContainingIgnoreCaseOrEmailContainingIgnoreCase(String name, String email);
}
