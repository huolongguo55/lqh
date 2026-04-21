package com.campusmedical.module.student.dto;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.stream.Collectors;
import javax.validation.ConstraintViolation;
import javax.validation.Validation;
import javax.validation.Validator;
import org.junit.jupiter.api.Test;

class StudentDtosValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void createRequestRequiresElevenDigitPhone() {
        StudentDtos.CreateRequest request = validCreateRequest();

        request.setPhone("13800138000");
        assertTrue(validator.validate(request).isEmpty());

        request.setPhone(null);
        assertHasViolationOn(validator.validate(request), "phone");

        request.setPhone("1380013800");
        assertHasViolationOn(validator.validate(request), "phone");

        request.setPhone("138001380000");
        assertHasViolationOn(validator.validate(request), "phone");

        request.setPhone("138-0013-8000");
        assertHasViolationOn(validator.validate(request), "phone");
    }

    @Test
    void updateRequestRequiresElevenDigitPhone() {
        StudentDtos.UpdateRequest request = new StudentDtos.UpdateRequest();

        request.setPhone("13800138000");
        assertTrue(validator.validate(request).isEmpty());

        request.setPhone(null);
        assertHasViolationOn(validator.validate(request), "phone");
    }

    private StudentDtos.CreateRequest validCreateRequest() {
        StudentDtos.CreateRequest request = new StudentDtos.CreateRequest();
        request.setStudentId("S001");
        request.setUsername("student01");
        request.setPassword("password123");
        request.setEmail("student@example.com");
        request.setFullName("学生一");
        request.setMajor("计算机");
        request.setGrade("2024");
        request.setPhone("13800138000");
        return request;
    }

    private void assertHasViolationOn(Set<? extends ConstraintViolation<?>> violations, String property) {
        Set<String> properties = violations.stream()
            .map((violation) -> violation.getPropertyPath().toString())
            .collect(Collectors.toSet());
        assertFalse(violations.isEmpty());
        assertTrue(properties.contains(property));
    }
}
