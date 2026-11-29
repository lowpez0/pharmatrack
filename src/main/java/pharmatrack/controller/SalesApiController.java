package pharmatrack.controller;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import pharmatrack.dto.SaleDtos.CheckoutRequest;
import pharmatrack.dto.SaleDtos.MedicinePage;
import pharmatrack.dto.SaleDtos.Receipt;
import pharmatrack.dto.SaleDtos.StaffInfo;
import pharmatrack.entity.User;
import pharmatrack.service.SalesCheckoutService;
import pharmatrack.service.UserService;

import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/api/sales")
public class SalesApiController {

    private final SalesCheckoutService checkoutService;
    private final UserService userService;

    public SalesApiController(SalesCheckoutService checkoutService, UserService userService) {
        this.checkoutService = checkoutService;
        this.userService = userService;
    }

    @GetMapping("/medicines")
    public MedicinePage medicines(@RequestParam(defaultValue = "") String q,
                                  @RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "12") int size) {
        return checkoutService.searchAvailableMedicines(q, page, size);
    }

    @GetMapping("/me")
    public StaffInfo me(Principal principal) {
        User staff = userService.getUserByUsername(requireUsername(principal));
        return new StaffInfo(staff.getUsername(), staff.getFullName());
    }

    @PostMapping("/checkout")
    public Receipt checkout(@RequestBody CheckoutRequest request, Principal principal) {
        return checkoutService.checkout(requireUsername(principal), request);
    }

    /**
     * The one place that decides "who is the staff member".
     * Works as-is once Spring Security login is set up (principal name = User.username).
     * Until then, you can temporarily return a real username here to test.
     */
    private String requireUsername(Principal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in first.");
        }
        return principal.getName();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException e) {
        return error(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(EntityNotFoundException e) {
        return error(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> conflict(IllegalStateException e) {
        return error(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> status(ResponseStatusException e) {
        return error(e.getStatusCode(), e.getReason());
    }

    private ResponseEntity<Map<String, String>> error(HttpStatusCode status, String message) {
        return ResponseEntity.status(status)
                .body(Map.of("message", message == null ? "Request failed." : message));
    }
}