package com.miniwallet.web;

import com.miniwallet.security.JwtService;
import com.miniwallet.service.AccountService;
import com.miniwallet.service.Dtos.AccountResponse;
import com.miniwallet.service.Dtos.ReconciliationResponse;
import com.miniwallet.service.Dtos.TransactionResponse;
import com.miniwallet.service.WalletService;
import com.miniwallet.web.Requests.AmountRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService accountService;
    private final WalletService walletService;

    public AccountController(AccountService accountService, WalletService walletService) {
        this.accountService = accountService;
        this.walletService = walletService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse create(@AuthenticationPrincipal Jwt jwt) {  // jwt = 当前登录用户的通行证
        return accountService.create(JwtService.userId(jwt));
    }

    @GetMapping
    public List<AccountResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return accountService.list(JwtService.userId(jwt));
    }

    @GetMapping("/{id}")  // {id} 是路径里的变量，比如 /api/accounts/5
    public AccountResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return accountService.get(JwtService.userId(jwt), id);
    }

    @GetMapping("/{id}/transactions")
    public List<TransactionResponse> history(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return accountService.history(JwtService.userId(jwt), id);
    }

    @GetMapping("/{id}/reconciliation")
    public ReconciliationResponse reconcile(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return accountService.reconcile(JwtService.userId(jwt), id);
    }

    @PostMapping("/{id}/deposit")
    public TransactionResponse deposit(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                       @RequestHeader("Idempotency-Key") String key,
                                       @Valid @RequestBody AmountRequest req) {
        return walletService.deposit(JwtService.userId(jwt), id, req.amount(), key);
    }

    @PostMapping("/{id}/withdraw")
    public TransactionResponse withdraw(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                        @RequestHeader("Idempotency-Key") String key,
                                        @Valid @RequestBody AmountRequest req) {
        return walletService.withdraw(JwtService.userId(jwt), id, req.amount(), key);
    }
}
