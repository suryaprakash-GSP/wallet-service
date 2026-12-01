package com.gsp.wallet_service.controller;

import com.gsp.wallet_service.dto.WalletCreateRequest;
import com.gsp.wallet_service.dto.WalletResponse;
import com.gsp.wallet_service.dto.WalletTransactionRequest;
import com.gsp.wallet_service.dto.WalletTransactionResponse;
import com.gsp.wallet_service.entity.TransferRequest;
import com.gsp.wallet_service.entity.Wallet;
import com.gsp.wallet_service.service.WalletService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/wallets")
public class WalletController {


    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @PostMapping
    public ResponseEntity<WalletResponse> createWallet(@Valid @RequestBody WalletCreateRequest walletCreateRequest) {
        Wallet wallet = walletService.createWallet(walletCreateRequest.getOwnerName());

        WalletResponse response = new WalletResponse(
                wallet.getId(),
                wallet.getOwnerName(),
                wallet.getBalance(),
                wallet.getCreatedAt()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);

    }

    @GetMapping("/{id}")
    public ResponseEntity<WalletResponse> getWallet(@PathVariable Long id) {
        Wallet wallet = walletService.getWallet(id);
        WalletResponse response = new WalletResponse(
                wallet.getId(),
                wallet.getOwnerName(),
                wallet.getBalance(),
                wallet.getCreatedAt()
        );
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/deposit")
    public ResponseEntity<Void> deposit(@PathVariable Long id, @Valid @RequestBody WalletTransactionRequest request) {
        walletService.deposit(id, request.getAmount());
        return ResponseEntity.noContent().build();

    }

    @PostMapping("/{id}/withdraw")
    public ResponseEntity<Void> withdraw(@PathVariable Long id, @Valid @RequestBody WalletTransactionRequest request) {
        walletService.withdraw(id, request.getAmount());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/transfer")
    public ResponseEntity<String> transfer(
            @Valid @RequestBody TransferRequest request) {

        walletService.transfer(
                request.getFromWalletId(),
                request.getToWalletId(),
                request.getAmount()
        );

        return ResponseEntity.ok("Transfer successful");
    }


    @GetMapping("/{walletId}/transactions")
    public ResponseEntity<Page<WalletTransactionResponse>> getTransactions(
            @PathVariable Long walletId,
            @PageableDefault(size=10) Pageable pageable
    ) {
        return ResponseEntity.ok(
                walletService.getTransactions(
                        walletId,
                        pageable
                )
        );
    }

}
