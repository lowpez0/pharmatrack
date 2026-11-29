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
import pharmatrack.dto.SaleDtos.HistoryPage;
import pharmatrack.entity.enums.UserRole;
import pharmatrack.service.SalesTransactionService;

import jakarta.servlet.http.HttpServletRequest;
import pharmatrack.auth.SessionUser;
import java.util.Map;

@RestController
@RequestMapping("/api/sales")
public class SalesApiController {

    private final SalesCheckoutService checkoutService;
    private final UserService userService;
    private final SalesTransactionService salesTransactionService;

    public SalesApiController(SalesCheckoutService checkoutService,
                              UserService userService,
                              SalesTransactionService salesTransactionService) {
        this.checkoutService = checkoutService;
        this.userService = userService;
        this.salesTransactionService = salesTransactionService;
    }

    // Admins get every transaction plus the totals. Employees only get their own, totals stay null.
    @GetMapping("/history")
    public HistoryPage history(@RequestParam(defaultValue = "all") String period,
                               @RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "5") int size,
                               HttpServletRequest httpRequest) {
        SessionUser user = requireUser(httpRequest);
        boolean admin = user.role() == UserRole.ADMIN;
        return salesTransactionService.getHistory(admin ? null : user.userId(), admin, period, page, size);
    }

    @GetMapping("/medicines")
    public MedicinePage medicines(@RequestParam(defaultValue = "") String q,
                                  @RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "12") int size) {
        return checkoutService.searchAvailableMedicines(q, page, size);
    }

    @GetMapping("/me")
    public StaffInfo me(HttpServletRequest httpRequest) {
        User staff = userService.getUserByUsername(requireUsername(httpRequest));
        return new StaffInfo(staff.getUsername(), staff.getFullName());
    }

    @PostMapping("/checkout")
    public Receipt checkout(@RequestBody CheckoutRequest request, HttpServletRequest httpRequest) {
        return checkoutService.checkout(requireUsername(httpRequest), request);
    }

    private SessionUser requireUser(HttpServletRequest httpRequest) {
        SessionUser user = SessionUser.from(httpRequest.getSession(false));
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in first.");
        }
        return user;
    }

    private String requireUsername(HttpServletRequest httpRequest) {
        return requireUser(httpRequest).username();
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