package com.campusmedical.module.doctor.dto;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.stream.Collectors;
import javax.validation.ConstraintViolation;
import javax.validation.Validation;
import javax.validation.Validator;
import org.junit.jupiter.api.Test;

class DoctorDtosValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void createRequestRequiresElevenDigitPhone() {
        DoctorDtos.CreateRequest request = validCreateRequest();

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
        DoctorDtos.UpdateRequest request = new DoctorDtos.UpdateRequest();

        request.setPhone("13800138000");
        assertTrue(validator.validate(request).isEmpty());

        request.setPhone(null);
        assertHasViolationOn(validator.validate(request), "phone");
    }

    private DoctorDtos.CreateRequest validCreateRequest() {
        DoctorDtos.CreateRequest request = new DoctorDtos.CreateRequest();
        request.setDoctorId("D001");
        request.setUsername("doctor01");
        request.setPassword("password123");
        request.setEmail("doctor@example.com");
        request.setFullName("医生一");
        request.setDepartmentId(1L);
        request.setTitle("主任医师");
        request.setIntroduction("擅长常见病诊疗");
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
