package mk.thesishub.web;

import java.util.Map;

import mk.thesishub.repository.AccountRepo;
import mk.thesishub.service.AiService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** One endpoint for both forms. Security allows only students and mentors. */
@RestController
public class AiController {
    private final AiService ai;
    private final AccountRepo accounts;

    AiController(AiService ai, AccountRepo accounts) {
        this.ai = ai;
        this.accounts = accounts;
    }

    @PostMapping("/ai/improve")
    Map<String, String> improve(@RequestParam String text, @RequestParam(defaultValue = "false") boolean consent,
            Authentication auth) {
        long user = Long.parseLong(auth.getName());
        if (accounts.findById(user).filter(a -> a.active).isEmpty()) {
            throw new AccessDeniedException("Неактивна сметка");
        }
        if (!consent) {
            throw new AiService.Refused(400, "Потребна е согласност за испраќање на текстот.");
        }
        return Map.of("text", ai.improve(user, text));
    }

    @ExceptionHandler
    ResponseEntity<Map<String, String>> refused(AiService.Refused e) {
        return ResponseEntity.status(e.status).body(Map.of("message", e.getMessage()));
    }
}
