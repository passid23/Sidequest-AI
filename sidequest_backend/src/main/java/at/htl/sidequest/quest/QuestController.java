package at.htl.sidequest.quest;

import at.htl.sidequest.auth.AuthInterceptor;
import at.htl.sidequest.quest.QuestDtos.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/quests")
public class QuestController {

    private final QuestService questService;

    public QuestController(QuestService questService) {
        this.questService = questService;
    }

    @PostMapping("/generate")
    public QuestDto generate(@RequestAttribute(AuthInterceptor.USER_ID) long userId,
                             @Valid @RequestBody GenerateRequest request) {
        return questService.generate(userId, request);
    }

    @PostMapping("/{id}/reject")
    public RejectResponse reject(@RequestAttribute(AuthInterceptor.USER_ID) long userId, @PathVariable long id,
                                 @RequestBody(required = false) RejectRequest request) {
        return questService.reject(userId, id, request == null ? null : request.reason());
    }

    @PostMapping("/{id}/start")
    public QuestDto start(@RequestAttribute(AuthInterceptor.USER_ID) long userId, @PathVariable long id) {
        return questService.start(userId, id);
    }

    @PatchMapping("/{id}/steps/{nr}")
    public QuestDto setStep(@RequestAttribute(AuthInterceptor.USER_ID) long userId, @PathVariable long id,
                            @PathVariable int nr, @Valid @RequestBody StepRequest request) {
        return questService.setStep(userId, id, nr, request.done());
    }

    @PostMapping("/{id}/cancel")
    public QuestDto cancel(@RequestAttribute(AuthInterceptor.USER_ID) long userId, @PathVariable long id) {
        return questService.cancel(userId, id);
    }

    @PostMapping("/{id}/complete")
    public CompleteResponse complete(@RequestAttribute(AuthInterceptor.USER_ID) long userId, @PathVariable long id,
                                     @Valid @RequestBody CompleteRequest request) {
        return questService.complete(userId, id, request);
    }

    @GetMapping("/active")
    public ActiveResponse active(@RequestAttribute(AuthInterceptor.USER_ID) long userId) {
        return questService.active(userId);
    }

    @GetMapping("/history")
    public HistoryPage history(@RequestAttribute(AuthInterceptor.USER_ID) long userId,
                               @RequestParam(defaultValue = "ALLE") String status,
                               @RequestParam(defaultValue = "0") int page) {
        return questService.history(userId, status, page);
    }

    @GetMapping("/{id}")
    public QuestDto get(@RequestAttribute(AuthInterceptor.USER_ID) long userId, @PathVariable long id) {
        return questService.get(userId, id);
    }
}
