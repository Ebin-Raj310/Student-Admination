package com.student.AdmissionForm.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.regex.Pattern;

@Controller
public class StudentAuthController {
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    @GetMapping("/login")
    public String loginPage(HttpSession session) {
        if (session.getAttribute("studentEmail") != null) return "redirect:/admission";
        return "index";
    }

    @PostMapping("/login")
    public String login(@RequestParam String email, @RequestParam String password,
                        HttpSession session, Model model) {
        String cleanEmail = email == null ? "" : email.trim();
        if (!EMAIL.matcher(cleanEmail).matches()) {
            model.addAttribute("error", "Please enter a valid email address");
            model.addAttribute("email", cleanEmail);
            return "index";
        }
        if (password == null || password.isBlank()) {
            model.addAttribute("error", "Please enter a password");
            model.addAttribute("email", cleanEmail);
            return "index";
        }
        session.setAttribute("studentEmail", cleanEmail);
        return "redirect:/admission";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.removeAttribute("studentEmail");
        return "redirect:/login";
    }
}
