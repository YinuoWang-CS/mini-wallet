package com.miniwallet.web;

import com.miniwallet.security.JwtService;
import com.miniwallet.service.Dtos.TransactionResponse;
import com.miniwallet.service.WalletService;
import com.miniwallet.web.Requests.TransferRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/transfers")
public class TransferController {

    private final WalletService walletService;

    public TransferController(WalletService walletService) {
        this.walletService = walletService;
    }

    @PostMapping
    public TransactionResponse transfer(@AuthenticationPrincipal Jwt jwt,
                                        @RequestHeader("Idempotency-Key") String key,
                                        @Valid @RequestBody TransferRequest req) {
        return walletService.transfer(JwtService.userId(jwt), req.fromAccountId(), req.toAccountId(),
                req.amount(), key);
    }
}
