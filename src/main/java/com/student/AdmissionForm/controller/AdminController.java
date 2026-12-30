package com.student.AdmissionForm.controller;

import com.student.AdmissionForm.entity.Student;
import com.student.AdmissionForm.service.ExcelService;
import com.student.AdmissionForm.service.StudentService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.io.IOException;

@Controller
@RequestMapping("/admin")
public class AdminController {
    private final StudentService studentService;
    private final ExcelService excelService;
    @Value("${app.admin.username}") private String adminUsername;
    @Value("${app.admin.password}") private String adminPassword;

    public AdminController(StudentService studentService, ExcelService excelService) {
        this.studentService = studentService; this.excelService = excelService;
    }
    private boolean loggedIn(HttpSession session) { return Boolean.TRUE.equals(session.getAttribute("adminLoggedIn")); }

    @GetMapping("/login")
    public String loginPage() { return "admin-login"; }

    @PostMapping("/login")
    public String login(@RequestParam String username, @RequestParam String password,
                        HttpSession session, RedirectAttributes redirect) {
        if (adminUsername.equals(username) && adminPassword.equals(password)) {
            session.setAttribute("adminLoggedIn", true);
            return "redirect:/admin/dashboard";
        }
        redirect.addFlashAttribute("error", "Invalid username or password");
        return "redirect:/admin/login";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) { session.invalidate(); return "redirect:/admin/login"; }

    @GetMapping({"", "/dashboard"})
    public String dashboard(@RequestParam(required = false) String keyword, HttpSession session, Model model) {
        if (!loggedIn(session)) return "redirect:/admin/login";
        model.addAttribute("students", studentService.search(keyword));
        model.addAttribute("totalStudents", studentService.count());
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        return "student-list";
    }

    @GetMapping("/students/edit/{id}")
    public String editForm(@PathVariable Long id, HttpSession session, Model model) {
        if (!loggedIn(session)) return "redirect:/admin/login";
        model.addAttribute("student", studentService.findById(id));
        return "edit-student";
    }

    @PostMapping("/students/update/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("student") Student student,
                         BindingResult result, HttpSession session) {
        if (!loggedIn(session)) return "redirect:/admin/login";
        student.setId(id);
        if (!result.hasFieldErrors("email") && studentService.emailUsedByAnother(student.getEmail().trim(), id)) {
            result.rejectValue("email", "duplicate", "This email is already used by another student");
        }
        if (result.hasErrors()) return "edit-student";
        student.setEmail(student.getEmail().trim());
        studentService.update(id, student);
        return "redirect:/admin/dashboard";
    }

    @PostMapping("/students/delete/{id}")
    public String delete(@PathVariable Long id, HttpSession session) {
        if (!loggedIn(session)) return "redirect:/admin/login";
        studentService.delete(id);
        return "redirect:/admin/dashboard";
    }

    @GetMapping("/students/export")
    public ResponseEntity<byte[]> export(HttpSession session) throws IOException {
        if (!loggedIn(session)) return ResponseEntity.status(302).header(HttpHeaders.LOCATION, "/admin/login").build();
        byte[] file = excelService.exportStudents(studentService.findAll());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=student-admissions.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(file);
    }
}
