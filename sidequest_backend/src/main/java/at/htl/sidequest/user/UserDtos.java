package at.htl.sidequest.user;

import at.htl.sidequest.domain.Interest;
import at.htl.sidequest.domain.Mobility;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.Set;

public final class UserDtos {

    private UserDtos() {
    }

    public record PreferencesDto(
            @NotEmpty(message = "Bitte wähle mindestens eine Option.") Set<Interest> interests,
            @NotEmpty(message = "Bitte wähle mindestens eine Option.") Set<Mobility> mobility,
            @NotNull(message = "Bitte wähle ein Budget.")
            @Min(value = 0, message = "Das Budget muss zwischen 0 und 50 € liegen.")
            @Max(value = 50, message = "Das Budget muss zwischen 0 und 50 € liegen.") Integer defaultBudget) {
    }

    public record MeDto(long userId, String displayName, String email, boolean onboardingDone,
                        PreferencesDto preferences, long totalXp, int level) {
    }

    public record ProfileDto(String displayName, int level, long totalXp, long levelStartXp, long nextLevelXp,
                             int questsTotal, int questsThisWeek, int weekStreak, String favoriteCategory) {
    }
}
