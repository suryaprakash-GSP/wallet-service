package com.gsp.wallet_service.service;


import com.gsp.wallet_service.entity.Wallet;
import com.gsp.wallet_service.exception.WalletNotFoundException;
import com.gsp.wallet_service.repository.WalletRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class WalletServiceTest {

    @Mock
    private WalletRepository walletRepository;
    @InjectMocks
    private WalletService walletService;

    @Test
    void createWallet_shouldReturnSavedWallet() {
        when(walletRepository.save(any(Wallet.class)))
                .thenAnswer(invocation -> {
                    Wallet savedWallet = invocation.getArgument(0);
                    savedWallet.setId(1L);
                    return savedWallet;
                });
        Wallet result = walletService.createWallet("Surya");

        assertNotNull(result);
        assertEquals(1L, result.getId());
    }

    @Test
    void getWallet_shouldReturnWalletWhenFound() {
        when(walletRepository.findById(any(Long.class))).thenAnswer(
                invocation -> {
                    Long id = invocation.getArgument(0);
                    Wallet wallet = new Wallet();
                    wallet.setId(id);
                    wallet.setOwnerName("Surya");
                    return Optional.of(wallet);

                }
        );
        Wallet result = walletService.getWallet(1L);
        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("Surya", result.getOwnerName());


    }

    @Test
    void getWallet_shouldThrowExceptionWhenNotFound() {

        when(walletRepository.findById(any(Long.class)))
                .thenReturn(Optional.empty());

        WalletNotFoundException exception = assertThrows(
                WalletNotFoundException.class,
                () -> walletService.getWallet(1L)
        );

        assertEquals("Wallet not found with id:1", exception.getMessage());

    }

    @Test
    void deposit_shouldIncreaseWalletBalance() {

        Wallet wallet = new Wallet();
        wallet.setId(1L);
        wallet.setOwnerName("Surya");
        wallet.setBalance(new BigDecimal("1000"));
        when(walletRepository.findById(1L)).thenReturn(Optional.of(wallet));
        walletService.deposit(1L, new BigDecimal("500"));
        assertEquals(new BigDecimal("1500"), wallet.getBalance());
        verify(walletRepository).findById(1L);


    }

    @Test
    void deposit_shouldThrowExceptionWhenWalletNotFound() {
        when(walletRepository.findById(any(Long.class)))
                .thenReturn(Optional.empty());

        WalletNotFoundException exception = assertThrows(
                WalletNotFoundException.class,
                () -> walletService.deposit(1L, new BigDecimal("1000"))
        );

        assertEquals("Wallet not found with id:1", exception.getMessage());
    }

    @Test
    void withdraw_shouldDecreaseWalletBalance() {
        Wallet wallet = new Wallet();
        wallet.setId(1L);
        wallet.setOwnerName("Surya");
        wallet.setBalance(new BigDecimal("1000"));
        when(walletRepository.findById(1L)).thenReturn(Optional.of(wallet));
        walletService.withdraw(1L, new BigDecimal("500"));
        assertEquals(new BigDecimal("500"), wallet.getBalance());
        verify(walletRepository).findById(1L);

    }

    @Test
    void withdraw_shouldThrowExceptionWhenWalletNotFound() {
        when(walletRepository.findById(any(Long.class)))
                .thenReturn(Optional.empty());

        WalletNotFoundException exception = assertThrows(
                WalletNotFoundException.class,
                () -> walletService.withdraw(1L, new BigDecimal("1000"))
        );

        assertEquals("Wallet not found with id:1", exception.getMessage());
    }

    @Test
    void withdraw_shouldNotChangeBalanceWhenAmountExceedsBalance() {
        Wallet wallet = new Wallet();
        wallet.setId(1L);
        wallet.setOwnerName("Surya");
        wallet.setBalance(new BigDecimal("1000"));
        when(walletRepository.findById(1L)).thenReturn(Optional.of(wallet));
        assertThrows(IllegalArgumentException.class,
                () -> walletService.withdraw(1L, new BigDecimal("1500")));
        assertEquals(new BigDecimal("1000"), wallet.getBalance());
        verify(walletRepository).findById(1L);

    }

    @Test
    void withdraw_shouldAllowWithdrawalOfExactBalance() {
        Wallet wallet = new Wallet();
        wallet.setId(1L);
        wallet.setOwnerName("Surya");
        wallet.setBalance(new BigDecimal("1000"));
        when(walletRepository.findById(1L)).thenReturn(Optional.of(wallet));
        walletService.withdraw(1L, new BigDecimal("1000"));
        assertEquals(BigDecimal.ZERO, wallet.getBalance());
        verify(walletRepository).findById(1L);

    }

    @Test
    void deposit_shouldThrowExceptionWhenAmountIsZero() {
        Wallet wallet = new Wallet();
        wallet.setId(1L);
        wallet.setOwnerName("Surya");
        wallet.setBalance(new BigDecimal("1000"));
        when(walletRepository.findById(1L)).thenReturn(Optional.of(wallet));
        assertThrows(IllegalArgumentException.class,
                () -> walletService.deposit(1L, new BigDecimal("0")));
        assertEquals(new BigDecimal("1000"), wallet.getBalance());
        verify(walletRepository).findById(1L);

    }

    @Test
    void deposit_shouldThrowExceptionWhenAmountIsNegative() {
        Wallet wallet = new Wallet();
        wallet.setId(1L);
        wallet.setOwnerName("Surya");
        wallet.setBalance(new BigDecimal("1000"));
        when(walletRepository.findById(1L)).thenReturn(Optional.of(wallet));
        assertThrows(IllegalArgumentException.class,
                () -> walletService.deposit(1L, new BigDecimal("-1")));
        assertEquals(new BigDecimal("1000"), wallet.getBalance());
        verify(walletRepository).findById(1L);

    }

    @Test
    void withdraw_shouldThrowExceptionWhenAmountIsZero() {
        Wallet wallet = new Wallet();
        wallet.setId(1L);
        wallet.setOwnerName("Surya");
        wallet.setBalance(new BigDecimal("1000"));
        when(walletRepository.findById(1L)).thenReturn(Optional.of(wallet));
        assertThrows(IllegalArgumentException.class,
                () -> walletService.withdraw(1L, BigDecimal.ZERO));
        assertEquals(new BigDecimal("1000"), wallet.getBalance());
        verify(walletRepository).findById(1L);

    }

    @Test
    void withdraw_shouldThrowExceptionWhenAmountIsNegative() {
        Wallet wallet = new Wallet();
        wallet.setId(1L);
        wallet.setOwnerName("Surya");
        wallet.setBalance(new BigDecimal("1000"));
        when(walletRepository.findById(1L)).thenReturn(Optional.of(wallet));
        assertThrows(IllegalArgumentException.class,
                () -> walletService.withdraw(1L, new BigDecimal("-1")));
        assertEquals(new BigDecimal("1000"), wallet.getBalance());
        verify(walletRepository).findById(1L);

    }


    @Test
    void transfer_shouldRollbackWhenInsufficientBalance() {
        Wallet fromWallet = new Wallet();
        fromWallet.setId(1L);
        fromWallet.setBalance(new BigDecimal("1000"));
        Wallet toWallet = new Wallet();
        toWallet.setId(2L);
        toWallet.setBalance(new BigDecimal("500"));
        BigDecimal amount = new BigDecimal("1500");
        when(walletRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(fromWallet));
        when(walletRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(toWallet));
        assertThrows(IllegalArgumentException.class,
                () -> walletService.transfer(1L, 2L, amount));
        assertEquals(new BigDecimal("1000"), fromWallet.getBalance());
        assertEquals(new BigDecimal("500"), toWallet.getBalance());
        verify(walletRepository).findByIdForUpdate(1L);
        verify(walletRepository).findByIdForUpdate(2L);
    }

    @Test
    public void transfer_shouldTransferAmountSuccessfully() {
        Wallet fromWallet = new Wallet();
        fromWallet.setId(1L);
        fromWallet.setBalance(new BigDecimal("1000"));

        Wallet toWallet = new Wallet();
        toWallet.setId(2L);
        toWallet.setBalance(new BigDecimal("300"));

        BigDecimal amount = new BigDecimal("600");

        when(walletRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(fromWallet));
        when(walletRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(toWallet));

        walletService.transfer(1L, 2L, amount);

        assertEquals(new BigDecimal("400"), fromWallet.getBalance());
        assertEquals(new BigDecimal("900"), toWallet.getBalance());

        verify(walletRepository).findByIdForUpdate(1L);
        verify(walletRepository).findByIdForUpdate(2L);

    }

    @Test
    public void transfer_shouldThrowExceptionWhenSourceAndDestinationAreSame() {


        assertThrows(IllegalArgumentException.class,
                () -> walletService.transfer(1L, 1L, new BigDecimal("100")));
        verifyNoInteractions(walletRepository);
    }

    @Test
    public void transfer_shouldThrowExceptionWhenSourceWalletNotFound() {
        ;
        when(walletRepository.findByIdForUpdate(1L)).thenReturn(Optional.empty());

        assertThrows(
                WalletNotFoundException.class,
                () -> walletService.transfer(1L, 2L, new BigDecimal("100"))
        );

        verify(walletRepository).findByIdForUpdate(1L);
        verify(walletRepository, never()).findByIdForUpdate(2L);

    }


    @Test
    public void transfer_shouldThrowExceptionWhenDestinationWalletNotFound() {
        Wallet fromWallet = new Wallet();
        fromWallet.setId(1L);
        fromWallet.setBalance(new BigDecimal("1000"));
        when(walletRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(fromWallet));
        when(walletRepository.findByIdForUpdate(2L)).thenReturn(Optional.empty());

        assertThrows(
                WalletNotFoundException.class,
                () -> walletService.transfer(1L, 2L, new BigDecimal("100"))
        );

        verify(walletRepository).findByIdForUpdate(1L);
        verify(walletRepository).findByIdForUpdate(2L);
        assertEquals(new BigDecimal("1000"), fromWallet.getBalance());

    }

    @Test
    public void transfer_shouldThrowExceptionWhenAmountIsZero() {
        Wallet fromWallet = new Wallet();
        fromWallet.setId(1L);
        fromWallet.setBalance(new BigDecimal("1000"));

        Wallet toWallet = new Wallet();
        toWallet.setId(2L);
        toWallet.setBalance(new BigDecimal("300"));

        BigDecimal amount = BigDecimal.ZERO;

        when(walletRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(fromWallet));
        when(walletRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(toWallet));


        assertThrows(IllegalArgumentException.class,
                () -> walletService.transfer(1L, 2L, amount));

        assertEquals(new BigDecimal("1000"), fromWallet.getBalance());
        assertEquals(new BigDecimal("300"), toWallet.getBalance());

        verify(walletRepository).findByIdForUpdate(1L);
        verify(walletRepository).findByIdForUpdate(2L);

    }

    @Test
    public void transfer_shouldThrowExceptionWhenAmountIsNegative() {
        Wallet fromWallet = new Wallet();
        fromWallet.setId(1L);
        fromWallet.setBalance(new BigDecimal("1000"));

        Wallet toWallet = new Wallet();
        toWallet.setId(2L);
        toWallet.setBalance(new BigDecimal("300"));

        BigDecimal amount = new BigDecimal("-100");

        when(walletRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(fromWallet));
        when(walletRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(toWallet));


        assertThrows(IllegalArgumentException.class,
                () -> walletService.transfer(1L, 2L, amount));

        assertEquals(new BigDecimal("1000"), fromWallet.getBalance());
        assertEquals(new BigDecimal("300"), toWallet.getBalance());

        verify(walletRepository).findByIdForUpdate(1L);
        verify(walletRepository).findByIdForUpdate(2L);

    }

    @Test
    public void transfer_shouldTransferAmountSuccessfullyInReverseDirection() {
        Wallet fromWallet = new Wallet();
        fromWallet.setId(2L);
        fromWallet.setBalance(new BigDecimal("1000"));

        Wallet toWallet = new Wallet();
        toWallet.setId(1L);
        toWallet.setBalance(new BigDecimal("300"));

        BigDecimal amount = new BigDecimal("600");

        when(walletRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(fromWallet));
        when(walletRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(toWallet));

        walletService.transfer(2L, 1L, amount);

        assertEquals(new BigDecimal("400"), fromWallet.getBalance());
        assertEquals(new BigDecimal("900"), toWallet.getBalance());

        verify(walletRepository).findByIdForUpdate(1L);
        verify(walletRepository).findByIdForUpdate(2L);


    }


}
