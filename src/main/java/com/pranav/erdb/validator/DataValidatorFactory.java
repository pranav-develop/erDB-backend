/*
 * Author: Pranav Shukla
 * Created On: 2025/10/14 21:17
 *
 * Copyright © 2025 Pranav Shukla. All rights reserved.
 * This source code is proprietary and confidential.
 * Unauthorized copying or distribution of this file, via any medium,
 * is strictly prohibited without the express permission of Pranav Shukla.
 */

package com.pranav.erdb.validator;

import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class DataValidatorFactory {

    private final List<Validator<?>> validators;
    private final Map<Class<?>, Validator<?>> validatorMap = new HashMap<>();

    public DataValidatorFactory(List<Validator<?>> validators) {
        this.validators = validators;
    }

    @PostConstruct
    public void init() {
        for (Validator<?> validator : validators) {
            validatorMap.put(validator.getSupportedClass(), validator);
        }
    }

    @SuppressWarnings("unchecked")
    public <T> Validator<T> getDataValidator(Class<T> clazz) {
        return (Validator<T>) validatorMap.get(clazz);
    }
}
