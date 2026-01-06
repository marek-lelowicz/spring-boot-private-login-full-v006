package com.example.privatelogin.admin.lock;

import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.Trigger;
import org.springframework.scheduling.TriggerContext;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Date;

/**
 * Harmonogram uruchamiający dzienne blokowanie kont o wskazanej godzinie i minucie.
 */
@Component
@EnableScheduling
@RequiredArgsConstructor
@Log4j2
public class AccountLockScheduler2 implements SchedulingConfigurer {

    private final AccountLockService accountLockService;

    @Value("${app.lock.scheduler.hour}")
    private int hour;

    @Value("${app.lock.scheduler.minute}")
    private int minute;

    @Override
    public void configureTasks(ScheduledTaskRegistrar taskRegistrar) {
        taskRegistrar.addTriggerTask(this::runDailyJob, new DailyTrigger(hour, minute));
    }

    /**
     * Zadanie uruchamiane raz dziennie.
     */
    void runDailyJob() {
        log.info("Start zadania blokowania kont ({}:{:02}).", hour, minute);
        int locked = accountLockService.lockInactiveUsers();
        log.info("Koniec zadania – zablokowano {} kont.", locked);
    }

    /**
     * Wyzwalacz dzienny oparty na godzinie i minucie.
     */
    static class DailyTrigger implements Trigger {
        private final int hour;
        private final int minute;

        DailyTrigger(int hour, int minute) { this.hour = hour; this.minute = minute; }

        @Override
        public Date nextExecutionTime(TriggerContext triggerContext) {
            ZoneId zoneId = ZoneId.systemDefault();
            ZonedDateTime now = ZonedDateTime.now(zoneId);
            ZonedDateTime next = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0);
            if (!next.isAfter(now)) {
                next = next.plusDays(1);
            }
            return Date.from(next.toInstant());
        }

        @Override
        public Instant nextExecution(TriggerContext triggerContext) {
            return null;
        }
    }
}
