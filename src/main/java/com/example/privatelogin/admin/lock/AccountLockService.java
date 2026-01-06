package com.example.privatelogin.admin.lock;


import com.example.privatelogin.domain.AppUser;
import com.example.privatelogin.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Serwis odpowiedzialny za blokowanie kont nieaktywnych użytkowników.
 */
@Service
@RequiredArgsConstructor
@Log4j2
public class AccountLockService {

    private final AppUserRepository userRepository;

    /** Ilość dni nieaktywności po której następuje blokada. */
    @Value("${app.lock.inactive-days}")
    private int inactiveDays;

    /**
     * Uruchom proces blokowania kont.
     * @return liczba zablokowanych kont
     */
    @Transactional
    public int lockInactiveUsers() {
        LocalDate cutoff = LocalDate.now().minusDays(inactiveDays);
        List<AppUser> candidates = userRepository.findCandidatesForLock(cutoff);
        List<String> lockedUsernames = new ArrayList<>();

        for (AppUser user : candidates) {
            if (user.hasRole("ROLE_ADM")) {
                continue; // pomiń administratora
            }
            user.setAccountNonLocked(false);
            lockedUsernames.add(user.getUsername());
        }

        int lockedCount = lockedUsernames.size();

        if (lockedCount > 0) {
            log.info("Zablokowano {} kont: {}", lockedCount, lockedUsernames);
        } else {
            log.info("Brak kont do zablokowania (próg dni: {}).", inactiveDays);
        }
        return lockedCount;
    }

    /**
     * Zwraca próg nieaktywności w dniach.
     */
    public int getInactiveDays() {
        return inactiveDays;
    }
}
