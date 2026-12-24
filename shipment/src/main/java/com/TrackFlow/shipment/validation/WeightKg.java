package com.TrackFlow.shipment.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Positive;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Positive
@DecimalMax("100")
@Digits(integer = 3, fraction = 2)
@Constraint(validatedBy = {})
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface WeightKg {

    String message() default "must be a weight in kg";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
