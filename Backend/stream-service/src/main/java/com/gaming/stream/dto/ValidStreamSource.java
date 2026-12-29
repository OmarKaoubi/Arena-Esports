package com.gaming.stream.dto;

import com.gaming.stream.enums.Platform;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** External streams need a URL. Reported on the field "streamUrl", like the @NotBlank it replaces. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ValidStreamSource.Validator.class)
public @interface ValidStreamSource {

    String message() default "must not be blank";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<ValidStreamSource, StreamRequest> {
        @Override
        public boolean isValid(StreamRequest request, ConstraintValidatorContext context) {
            boolean valid = request.platform() == Platform.NATIVE
                    || (request.streamUrl() != null && !request.streamUrl().isBlank());
            if (!valid) {
                context.disableDefaultConstraintViolation();
                context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                        .addPropertyNode("streamUrl").addConstraintViolation();
            }
            return valid;
        }
    }
}
