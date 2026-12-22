package at.htl.sidequest.user;

import at.htl.sidequest.auth.AuthInterceptor;
import at.htl.sidequest.user.UserDtos.MeDto;
import at.htl.sidequest.user.UserDtos.PreferencesDto;
import at.htl.sidequest.user.UserDtos.ProfileDto;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users/me")
public class UserController {

    private final ProfileService profileService;

    public UserController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public MeDto me(@RequestAttribute(AuthInterceptor.USER_ID) long userId) {
        return profileService.me(userId);
    }

    @PutMapping("/preferences")
    public MeDto updatePreferences(@RequestAttribute(AuthInterceptor.USER_ID) long userId,
                                   @Valid @RequestBody PreferencesDto preferences) {
        return profileService.updatePreferences(userId, preferences);
    }

    @GetMapping("/profile")
    public ProfileDto profile(@RequestAttribute(AuthInterceptor.USER_ID) long userId) {
        return profileService.profile(userId);
    }
}
