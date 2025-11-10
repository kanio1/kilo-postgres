package io.kilo.bss.subscription;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

/**
 * REST API dla Subscription:
 * - tworzenie subskrypcji z walidacją domenową w SubscriptionService,
 * - zmiana statusów (activate/suspend/resume/terminate),
 * - prosty CRUD read/delete.
 */
@RestController
@RequestMapping("/api/subscriptions")
@RequiredArgsConstructor
@Validated
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('BSS_ADMIN','BSS_OPERATOR')")
    public SubscriptionResponse create(@Valid @RequestBody CreateSubscriptionRequest request) {
        SubscriptionService.CreateSubscriptionCommand cmd = new SubscriptionService.CreateSubscriptionCommand(
                request.customerId(),
                request.productId(),
                request.coverageNodeId(),
                request.priceListId(),
                request.startDate()
        );
        Subscription subscription = subscriptionService.create(cmd);
        return SubscriptionResponse.from(subscription);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('BSS_ADMIN','BSS_OPERATOR','SERVICE_PROVIDER','NETWORK_OPERATOR')")
    public SubscriptionResponse getById(@PathVariable UUID id) {
        return SubscriptionResponse.from(subscriptionService.getById(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('BSS_ADMIN','BSS_OPERATOR')")
    public void delete(@PathVariable UUID id) {
        subscriptionService.delete(id);
    }

    // --- Status transitions ---

    @PostMapping("/{id}/activate")
    @PreAuthorize("hasAnyRole('BSS_ADMIN','BSS_OPERATOR')")
    public SubscriptionResponse activate(@PathVariable UUID id) {
        return SubscriptionResponse.from(subscriptionService.activate(id));
    }

    @PostMapping("/{id}/suspend")
    @PreAuthorize("hasAnyRole('BSS_ADMIN','BSS_OPERATOR')")
    public SubscriptionResponse suspend(@PathVariable UUID id) {
        return SubscriptionResponse.from(subscriptionService.suspend(id));
    }

    @PostMapping("/{id}/resume")
    @PreAuthorize("hasAnyRole('BSS_ADMIN','BSS_OPERATOR')")
    public SubscriptionResponse resume(@PathVariable UUID id) {
        return SubscriptionResponse.from(subscriptionService.resume(id));
    }

    @PostMapping("/{id}/terminate")
    @PreAuthorize("hasAnyRole('BSS_ADMIN','BSS_OPERATOR')")
    public SubscriptionResponse terminate(@PathVariable UUID id,
                                          @RequestBody(required = false) TerminateRequest request) {
        LocalDate terminationDate = request != null ? request.terminationDate() : null;
        return SubscriptionResponse.from(subscriptionService.terminate(id, terminationDate));
    }

    // --- DTOs ---

    public record CreateSubscriptionRequest(
            @NotNull UUID customerId,
            @NotNull UUID productId,
            @NotNull UUID coverageNodeId,
            UUID priceListId,
            LocalDate startDate
    ) {
    }

    public record TerminateRequest(
            LocalDate terminationDate
    ) {
    }

    public record SubscriptionResponse(
            UUID id,
            UUID customerId,
            UUID productId,
            UUID coverageNodeId,
            String status,
            LocalDate startDate,
            LocalDate endDate
    ) {
        public static SubscriptionResponse from(Subscription sub) {
            return new SubscriptionResponse(
                    sub.getId(),
                    sub.getCustomer().getId(),
                    sub.getProduct().getId(),
                    sub.getCoverageNode().getId(),
                    sub.getStatus().name(),
                    sub.getStartDate(),
                    sub.getEndDate()
            );
        }
    }
}