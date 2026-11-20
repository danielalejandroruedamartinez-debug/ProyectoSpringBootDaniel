package com.logitrack.config;

import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

@Component
public class ContextoSpring implements ApplicationContextAware {

    private static ApplicationContext contexto;

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) {
        contexto = applicationContext;
    }

    public static <T> T bean(Class<T> tipo) {
        return contexto.getBean(tipo);
    }
}
