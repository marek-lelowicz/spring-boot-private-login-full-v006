package com.example.privatelogin.admin.lock;

import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.stereotype.Component;

/**
 * Harmonogram uruchamiający dzienne blokowanie kont o wskazanej godzinie i minucie.
 * <p>
 * Implementacja bez użycia {@code Trigger} (deprecated) — zamiast tego
 * konfigurujemy zadanie cron, którego wyrażenie jest składane dynamicznie
 * z parametrów {@code app.lock.scheduler.hour} i {@code app.lock.scheduler.minute}.
 */
@Component
@EnableScheduling
@RequiredArgsConstructor
@Log4j2
public class AccountLockScheduler implements SchedulingConfigurer {

    private final AccountLockService accountLockService;

    @Value("${app.lock.scheduler.hour}")
    private int hour;

    @Value("${app.lock.scheduler.minute}")
    private int minute;

    /**
     * Rejestruje zadanie cron uruchamiane codziennie o skonfigurowanej godzinie i minucie.
     * Format cron (Spring, 6 pól): sekunda minuta godzina dzień miesiąc dzień-tygodnia.
     */
    @Override
    public void configureTasks(ScheduledTaskRegistrar taskRegistrar) {
        validateTime();
        // 0 <minute> <hour> * * *  -> codziennie o hour:minute:00
        String cron = String.format("0 %d %d * * *", minute, hour);
        log.info("Rejestruję zadanie blokowania kont z cron='{}' (hour={}, minute={})", cron, hour, minute);
        taskRegistrar.addCronTask(this::runDailyJob, cron);
    }

    /**
     * Właściwe zadanie — wywołuje serwis blokujący i loguje start/koniec.
     */
    void runDailyJob() {
        log.info("Start zadania blokowania kont ({}:{:02}).", hour, minute);
        int locked = accountLockService.lockInactiveUsers();
        log.info("Koniec zadania – zablokowano {} kont.", locked);
    }

    /**
     * Prosta walidacja parametrów czasu.
     */
    private void validateTime() {
        if (hour < 0 || hour > 23) {
            throw new IllegalArgumentException("Nieprawidłowa godzina (0-23): " + hour);
        }
        if (minute < 0 || minute > 59) {
            throw new IllegalArgumentException("Nieprawidłowa minuta (0-59): " + minute);
        }
    }
}

