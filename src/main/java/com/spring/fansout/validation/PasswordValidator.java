package com.spring.fansout.validation;

import com.spring.fansout.request.RegisterRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class PasswordValidator implements ConstraintValidator<PasswordMatches, RegisterRequest> {
    @Override
    public void initialize(PasswordMatches constraintAnnotation) {
        ConstraintValidator.super.initialize(constraintAnnotation);
    }

    @Override
    public boolean isValid(RegisterRequest registerRequest, ConstraintValidatorContext constraintValidatorContext) {
        if(registerRequest == null){
            return true;
        }
        if(registerRequest.getPassword() == null || registerRequest.getConfirmPassword() == null){
            return true;
        }
        return registerRequest.getPassword().equals(registerRequest.getConfirmPassword());
    }
}
