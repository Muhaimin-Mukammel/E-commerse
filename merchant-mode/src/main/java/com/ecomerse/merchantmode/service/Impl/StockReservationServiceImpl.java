package com.ecomerse.merchantmode.service.Impl;

import com.ecomerse.merchantmode.dto.stockReservationdto.ReservationResponse;
import com.ecomerse.merchantmode.entity.Inventory;
import com.ecomerse.merchantmode.entity.Product;
import com.ecomerse.merchantmode.entity.StockReservation;
import com.ecomerse.merchantmode.repository.InventoryRepository;
import com.ecomerse.merchantmode.repository.ProductRepository;
import com.ecomerse.merchantmode.repository.StockReservationRepository;
import com.ecomerse.merchantmode.service.StockReservationService;
import com.ecomerse.merchantmode.status.ReservationStatus;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class StockReservationServiceImpl implements StockReservationService {

    private static final Duration EXPIRATION_TIME = Duration.ofMinutes(20);
    private static final int MAX_RETRIES = 3;

    private final StockReservationRepository stockReservationRepository;
    private final InventoryRepository inventoryRepository;
    private final ProductRepository productRepository;
    private final TransactionTemplate transactionTemplate;

    public StockReservationServiceImpl(StockReservationRepository stockReservationRepository, InventoryRepository inventoryRepository, ProductRepository productRepository, TransactionTemplate transactionTemplate) {
        this.stockReservationRepository = stockReservationRepository;
        this.inventoryRepository = inventoryRepository;
        this.productRepository = productRepository;
        this.transactionTemplate = transactionTemplate;
    }


    @Override
    public ReservationResponse reserve(UUID productId, UUID clientId, Integer quantity) {
        if(quantity == null || quantity <= 0 ){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity should be greater than 0");
        }
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));

        int attempt = 0;
        while (true) {
            try{
                return transactionTemplate.execute(status -> {
                    Inventory inventory = inventoryRepository.findByProductProductId(productId)
                            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_ACCEPTABLE, "Inventory not found"));

                    inventory.reserve(quantity);
                    inventoryRepository.save(inventory);

                    Instant expiredAt = Instant.now().plus(EXPIRATION_TIME);
                    StockReservation reservation = new StockReservation(
                            productId,
                            product.getStore().getPublicStoreId(),
                            clientId,
                            quantity,
                            expiredAt
                    );

                    stockReservationRepository.save(reservation);
                    return mapToReservationResponse(reservation);
                });
            } catch (ObjectOptimisticLockingFailureException e){
                attempt++;
                if(attempt >= MAX_RETRIES){
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "Could not reserve stock due to concurrent updates. Please try again.");
                }
                waitSleep();
            } catch (IllegalStateException e){
                throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage());
            }
        }
    }

    @Override
    public void confirm(UUID reservationId, UUID orderId) {
        int attempt = 0;
        while(true) {
            try {
                transactionTemplate.executeWithoutResult(status -> {
                    StockReservation reservation = stockReservationRepository.findById(reservationId)
                            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reservation not found"));

                    if(reservation.getReservationStatus() != ReservationStatus.ACTIVE){
                        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Reservation is not active.");
                    }

                    if(reservation.isExpired()){
                        throw new ResponseStatusException(HttpStatus.NOT_ACCEPTABLE, "Reservation has expired.");
                    }
                    Inventory inventory = inventoryRepository.findByProductProductId(reservation.getProductId())
                            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Inventory not found"));

                    inventory.confirmReservation(reservation.getQuantity());
                    inventoryRepository.save(inventory);

                    reservation.confirm(orderId);
                    stockReservationRepository.save(reservation);
                });
                return;
            } catch (ObjectOptimisticLockingFailureException e) {
                attempt++;
                if(attempt >= MAX_RETRIES){
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "could not confirm reservation due to concurrent updates.");
                }
                waitSleep();
            } catch (IllegalStateException e){
                throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage());
            }
        }
    }

    @Override
    public void release(UUID reservationId) {
        int attempt = 0;
        while (true){
            try{
                transactionTemplate.executeWithoutResult(status -> {
                    StockReservation reservation = stockReservationRepository.findById(reservationId)
                            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reservation not found"));

                    if(reservation.getReservationStatus() != ReservationStatus.ACTIVE){
                        throw new ResponseStatusException(HttpStatus.NOT_ACCEPTABLE, "Reservation is not active.");
                    }

                    Inventory inventory = inventoryRepository.findByProductProductId(reservation.getProductId())
                            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Inventory not found"));

                    inventory.releaseReservation(reservation.getQuantity());
                    inventoryRepository.save(inventory);

                    reservation.release();
                    stockReservationRepository.save(reservation);
                });
                return;
            } catch (ObjectOptimisticLockingFailureException e){
                attempt++;
                if(attempt >= MAX_RETRIES){
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Could not release reservation due to concurrent updates.");
                }
                waitSleep();
            } catch (IllegalStateException e){
                throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage());
            }
        }
    }

    @Override
    public void expireOldReservations() {
        List<StockReservation> expiredReservations = stockReservationRepository.findByReservationStatusAndExpiredAtBefore(ReservationStatus.ACTIVE, Instant.now());
        for (StockReservation reservation : expiredReservations) {
            expireSingle(reservation.getReservationId());
        }
    }

    private void expireSingle(UUID reservationId){
        int attempt = 0;
        while(true) {
            try {
                transactionTemplate.executeWithoutResult(status -> {
                    StockReservation reservation = stockReservationRepository.findById(reservationId)
                            .orElse(null);

                    if (reservation == null || reservation.getReservationStatus() != ReservationStatus.ACTIVE) {
                        return;
                    }

                    Inventory inventory = inventoryRepository.findByProductProductId(reservation.getProductId())
                            .orElse(null);

                    if (inventory != null) {
                        try {
                            inventory.releaseReservation(reservation.getQuantity());
                            inventoryRepository.save(inventory);
                        } catch (IllegalStateException ex) {
                            // waiting for logging
                        }
                    }
                    reservation.expire();
                    stockReservationRepository.save(reservation);
                });
                return;
            } catch (ObjectOptimisticLockingFailureException e) {
                attempt++;
                if (attempt >= MAX_RETRIES) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Could not release reservation due to concurrent updates.");
                }
                waitSleep();
            }
        }
    }

    private ReservationResponse mapToReservationResponse(StockReservation reservation) {
        return new ReservationResponse(
                reservation.getReservationId(),
                reservation.getProductId(),
                reservation.getQuantity(),
                reservation.getReservationStatus(),
                reservation.getCreatedAt(),
                reservation.getExpiredAt()
        );
    }

    private void waitSleep() {
        try {
            Thread.sleep(30 + ThreadLocalRandom.current().nextInt(50));
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}
