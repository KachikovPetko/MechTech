package bg.tuvarna.mechtech.security;

import bg.tuvarna.mechtech.model.AppUser;
import bg.tuvarna.mechtech.repository.AppUserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.Optional;

/** Помощен клас - връща текущо влезлия потребител. */
@Service
public class CurrentUserService {

    private final AppUserRepository userRepository;

    public CurrentUserService(AppUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Optional<AppUser> find() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return Optional.empty();
        }
        return userRepository.findByUsername(auth.getName());
    }

    public AppUser get() {
        return find().orElseThrow(() -> new IllegalStateException("Няма влязъл потребител"));
    }
}
