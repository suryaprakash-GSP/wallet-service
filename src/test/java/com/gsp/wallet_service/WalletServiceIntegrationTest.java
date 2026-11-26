package com.gsp.wallet_service;

import com.gsp.wallet_service.entity.Wallet;
import com.gsp.wallet_service.repository.WalletRepository;
import com.gsp.wallet_service.service.WalletService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
@SpringBootTest
class WalletServiceIntegrationTest {

    @Container
    static final PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16");
    @Autowired
    private WalletService walletService;
    @Autowired
    private WalletRepository walletRepository;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Test
    void contextLoads() {
    }

    @Test
    void transfer_shouldLeaveBothWalletsUnchangedWhenBalanceIsInsufficient() {
        Wallet source = new Wallet();
        source.setOwnerName("Source");
        source.setBalance(new BigDecimal("500"));
        source = walletRepository.save(source);

        Wallet destination = new Wallet();
        destination.setOwnerName("Destination");
        destination.setBalance(new BigDecimal("200"));
        destination = walletRepository.save(destination);

        Long sourceId = source.getId();
        Long destinationId = destination.getId();

        assertThrows(IllegalArgumentException.class,
                () -> walletService.transfer(sourceId, destinationId, new BigDecimal("700")));
        Wallet updatedSource = walletRepository.findById(sourceId).orElseThrow();
        Wallet updatedDestination = walletRepository.findById(destinationId).orElseThrow();
        assertEquals(new BigDecimal("500.00"), updatedSource.getBalance());
        assertEquals(new BigDecimal("200.00"), updatedDestination.getBalance());

    }

    @Test
    void transfer_shouldRollbackSourceDebitWhenDestinationUpdateFails() {

        // Arrange: Create source wallet
        Wallet source = new Wallet();
        source.setOwnerName("Source");
        source.setBalance(new BigDecimal("100.00"));
        source = walletRepository.save(source);

        // Arrange: Create destination wallet with maximum balance
        Wallet destination = new Wallet();
        destination.setOwnerName("Destination");
        destination.setBalance(
                new BigDecimal("99999999999999999.99")
        );
        destination = walletRepository.save(destination);

        Long sourceId = source.getId();
        Long destinationId = destination.getId();

        // Act: Destination update should fail
        assertThrows(RuntimeException.class, () ->
                walletService.transfer(
                        sourceId,
                        destinationId,
                        new BigDecimal("0.01")
                )
        );

        // Assert: Reload both wallets from PostgreSQL
        Wallet updatedSource =
                walletRepository.findById(sourceId).orElseThrow();

        Wallet updatedDestination =
                walletRepository.findById(destinationId).orElseThrow();

        // Both balances should remain unchanged
        assertEquals(
                new BigDecimal("100.00"),
                updatedSource.getBalance()
        );

        assertEquals(
                new BigDecimal("99999999999999999.99"),
                updatedDestination.getBalance()
        );
    }


    @Test
    void transfer_shouldHandleConcurrentRequestsCorrectly() throws Exception {

        // 1. Create source wallet with 10,000 balance
        Wallet source = new Wallet();
        source.setOwnerName("Source");
        source.setBalance(new BigDecimal("10000.00"));
        source = walletRepository.save(source);

        // 2. Create 20 destination wallets
        List<Wallet> destinations = new ArrayList<>();

        for (int i = 1; i <= 20; i++) {
            Wallet destination = new Wallet();
            destination.setOwnerName("Destination-" + i);
            destination.setBalance(BigDecimal.ZERO);

            destinations.add(walletRepository.save(destination));
        }

        Long sourceId = source.getId();

        // 3. Prepare concurrency controls
        int numberOfThreads = 20;

        CountDownLatch readyLatch = new CountDownLatch(numberOfThreads);
        CountDownLatch startLatch = new CountDownLatch(1);

        ExecutorService executor =
                Executors.newFixedThreadPool(numberOfThreads);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        List<Future<?>> futures = new ArrayList<>();

        // 4. Submit 20 concurrent transfer tasks
        for (int i = 0; i < numberOfThreads; i++) {

            final Long destinationId = destinations.get(i).getId();

            Future<?> future = executor.submit(() -> {

                readyLatch.countDown();

                try {
                    startLatch.await();

                    walletService.transfer(
                            sourceId,
                            destinationId,
                            new BigDecimal("1000.00")
                    );

                    successCount.incrementAndGet();

                } catch (IllegalArgumentException e) {
                    failureCount.incrementAndGet();

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException(e);
                }
            });

            futures.add(future);
        }

        // 5. Wait until all threads are ready
        assertTrue(
                readyLatch.await(10, TimeUnit.SECONDS),
                "All threads should be ready"
        );

        // 6. Release all threads together
        startLatch.countDown();

        // 7. Wait for all transfer operations to finish
        try {
            for (Future<?> future : futures) {
                future.get(30, TimeUnit.SECONDS);
            }
        } finally {
            executor.shutdownNow();
        }

        assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS));

        // 8. Verify successful and failed transfers
        assertEquals(10, successCount.get());
        assertEquals(10, failureCount.get());

        // 9. Reload source wallet from database
        Wallet updatedSource =
                walletRepository.findById(sourceId).orElseThrow();

        assertEquals(
                new BigDecimal("0.00"),
                updatedSource.getBalance()
        );

        // 10. Verify all destination balances
        BigDecimal totalBalance = updatedSource.getBalance();

        for (Wallet destination : destinations) {

            Wallet updatedDestination =
                    walletRepository.findById(destination.getId()).orElseThrow();

            assertTrue(
                    updatedDestination.getBalance()
                            .compareTo(BigDecimal.ZERO) >= 0,
                    "Wallet balance must never be negative"
            );

            totalBalance = totalBalance.add(updatedDestination.getBalance());
        }

        // 11. Verify total money is conserved
        assertEquals(
                new BigDecimal("10000.00"),
                totalBalance
        );
    }

}
