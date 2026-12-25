package com.digicheese.digi_v2.dtos;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.time.LocalDate;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ValidPeriod.Validator.class)
public @interface ValidPeriod {

    String message() default "Période invalide";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    // Missing dates are reported by the fields themselves
    class Validator implements ConstraintValidator<ValidPeriod, PeriodDTO> {

        private static final int MAX_YEARS = 5;
        private static final LocalDate MIN_DATE = LocalDate.of(1900, 1, 1);
        private static final LocalDate MAX_DATE = LocalDate.of(9999, 1, 1);

        @Override
        public boolean isValid(PeriodDTO period, ConstraintValidatorContext context) {
            LocalDate start = period.start();
            LocalDate end = period.end();
            if (start != null && isOutOfRange(start)) {
                return refuse(context, "start", "La date de début est invalide");
            }
            if (end != null && isOutOfRange(end)) {
                return refuse(context, "end", "La date de fin est invalide");
            }
            if (start == null || end == null) {
                return true;
            }
            if (end.isBefore(start)) {
                return refuse(context, "end", "La date de fin ne peut pas être avant la date de début");
            }
            if (!end.isBefore(start.plusYears(MAX_YEARS))) {
                return refuse(context, "end", "La période ne peut pas dépasser " + MAX_YEARS + " ans");
            }
            return true;
        }

        private static boolean isOutOfRange(LocalDate date) {
            return date.isBefore(MIN_DATE) || date.isAfter(MAX_DATE);
        }

        private static boolean refuse(ConstraintValidatorContext context, String field, String message) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(message)
                    .addPropertyNode(field)
                    .addConstraintViolation();
            return false;
        }
    }
}
