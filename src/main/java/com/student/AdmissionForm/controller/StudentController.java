package com.student.AdmissionForm.controller;

import com.student.AdmissionForm.entity.Student;
import com.student.AdmissionForm.service.StudentService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
public class StudentController {
    private final StudentService studentService;
    public StudentController(StudentService studentService) { this.studentService = studentService; }

    @GetMapping({"/", "/admission"})
    public String admissionForm(HttpSession session, Model model) {
        String email = (String) session.getAttribute("studentEmail");
        if (email == null) return "redirect:/login";
        if (!model.containsAttribute("student")) {
            Student student = new Student();
            student.setEmail(email);
            model.addAttribute("student", student);
        }
        return "admission-form";
    }

    @PostMapping("/admission")
    public String submitAdmission(@Valid @ModelAttribute("student") Student student,
                                  BindingResult result, HttpSession session) {
        if (session.getAttribute("studentEmail") == null) return "redirect:/login";
        if (!result.hasFieldErrors("email") && studentService.emailExists(student.getEmail().trim())) {
            result.rejectValue("email", "duplicate", "This email is already registered");
        }
        if (result.hasErrors()) return "admission-form";
        try {
            student.setEmail(student.getEmail().trim());
            studentService.save(student);
            return "redirect:/success";
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            result.rejectValue("email", "duplicate", "This email is already registered");
            return "admission-form";
        }
    }

    @GetMapping("/success")
    public String success() { return "success"; }
}
