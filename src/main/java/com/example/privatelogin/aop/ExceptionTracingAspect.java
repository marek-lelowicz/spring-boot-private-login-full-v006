package com.example.privatelogin.aop;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.*;
import org.slf4j.MDC;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.stereotype.Component;
import org.thymeleaf.exceptions.TemplateEngineException;
import org.thymeleaf.exceptions.TemplateInputException;
import org.thymeleaf.exceptions.TemplateProcessingException;

import java.util.UUID;

@Slf4j
@Aspect
@Component
public class ExceptionTracingAspect {

    // Interesują nas kontrolery MVC oraz renderowanie widoków
    @Pointcut("within(@org.springframework.stereotype.Controller *) || within(@org.springframework.web.bind.annotation.RestController *)")
    public void anyController() {}

    // Opcjonalnie: także service/repo, jeśli chcesz pełny tracing:
    @Pointcut("within(@org.springframework.stereotype.Service *) || within(@org.springframework.stereotype.Repository *)")
    public void serviceOrRepo() {}

    @Around("anyController() || serviceOrRepo()")
    public Object addCorrelationAndMeasure(ProceedingJoinPoint pjp) throws Throwable {
        String corrId = MDC.get("corrId");
        boolean put = false;
        if (corrId == null) {
            corrId = UUID.randomUUID().toString();
            MDC.put("corrId", corrId);
            put = true;
        }
        long t0 = System.currentTimeMillis();
        try {
            return pjp.proceed();
        } catch (Throwable ex) {
            // Specjalna ścieżka dla wyjątków Thymeleaf
            if (isThymeleafException(ex)) {
                log.error("[{}] Thymeleaf failure in {}: {}",
                        corrId, pjp.getSignature().toShortString(),
                        summarizeThymeleaf(ex), ex);
            } else {
                log.error("[{}] Exception in {}: {}",
                        corrId, pjp.getSignature().toShortString(),
                        NestedExceptionUtils.getMostSpecificCause(ex).getMessage(), ex);
            }
            throw ex; // nie tłumaczymy tutaj — od tego jest ControllerAdvice
        } finally {
            long dt = System.currentTimeMillis() - t0;
            log.debug("[{}] {} took {} ms", corrId, pjp.getSignature().toShortString(), dt);
            if (put) MDC.remove("corrId");
        }
    }

    private boolean isThymeleafException(Throwable ex) {
        return ex instanceof TemplateInputException
                || ex instanceof TemplateProcessingException
                || ex instanceof TemplateEngineException
                || hasCause(ex, TemplateEngineException.class);
    }

    private boolean hasCause(Throwable ex, Class<? extends Throwable> type) {
        Throwable t = ex;
        while (t != null) {
            if (type.isInstance(t)) return true;
            t = t.getCause();
        }
        return false;
    }

    private String summarizeThymeleaf(Throwable ex) {
        Throwable cause = ex;
        String templateName = null;
        Integer line = null, col = null;

        if (ex instanceof TemplateInputException) {
            TemplateInputException tie = (TemplateInputException) ex;
            templateName = tie.getTemplateName();
            line = tie.getLine();
            col = tie.getCol();
        } else if (ex instanceof TemplateProcessingException) {
            TemplateProcessingException tpe = (TemplateProcessingException) ex;
            templateName = tpe.getTemplateName();
            line = tpe.getLine();
            col = tpe.getCol();
        }

        String loc = (line != null ? " at " + line + (col != null ? ":" + col : "") : "");
        return "template=" + templateName + loc;
    }
}
