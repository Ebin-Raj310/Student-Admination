package com.student.AdmissionForm.service;

import com.student.AdmissionForm.entity.Student;
import com.student.AdmissionForm.repository.StudentRepository;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.util.List;

@Service
public class StudentService {
    private final StudentRepository repository;
    public StudentService(StudentRepository repository) { this.repository = repository; }

    public Student save(Student student) {
        student.setAdmissionDate(LocalDate.now());
        return repository.save(student);
    }

    public List<Student> findAll() { return repository.findAll(); }

    public Student findById(Long id) {
        return repository.findById(id).orElseThrow(() -> new IllegalArgumentException("Student not found: " + id));
    }

    public boolean emailExists(String email) { return repository.existsByEmail(email); }

    public boolean emailUsedByAnother(String email, Long id) {
        return repository.existsByEmailAndIdNot(email, id);
    }
    public Student update(Long id, Student form) {
        Student existing = findById(id);
        existing.setStudentName(form.getStudentName());
        existing.setEmail(form.getEmail());
        existing.setPhone(form.getPhone());
        existing.setDob(form.getDob());
        existing.setGender(form.getGender());
        existing.setAddress(form.getAddress());
        existing.setQualification(form.getQualification());
        existing.setCourse(form.getCourse());
        return repository.save(existing);
    }

    public List<Student> search(String keyword) {
        if (keyword == null || keyword.isBlank()) return repository.findAll();
        return repository.findByStudentNameContainingIgnoreCaseOrEmailContainingIgnoreCase(keyword.trim(), keyword.trim());
    }

    public void delete(Long id) { repository.deleteById(id); }
    public long count() { return repository.count(); }
}
