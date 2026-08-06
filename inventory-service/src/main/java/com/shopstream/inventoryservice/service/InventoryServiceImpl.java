package com.shopstream.inventoryservice.service;

import com.shopstream.inventoryservice.entity.Inventory;
import com.shopstream.inventoryservice.entity.ProcessedEvent;
import com.shopstream.inventoryservice.exception.InsufficientInventoryException;
import com.shopstream.inventoryservice.exception.ResourceNotFoundException;
import com.shopstream.inventoryservice.repository.InventoryRepository;
import com.shopstream.inventoryservice.repository.ProcessedEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryServiceImpl implements InventoryService {

    private final InventoryRepository inventoryRepository;
    private final ProcessedEventRepository processedEventRepository;

    @Override
    @Transactional
    public void deductInventory(Long productId, Integer quantity, String eventId) {
        log.info("Attempting to deduct stock for product ID: {} (Quantity: {}) for event ID: {}",
                productId, quantity, eventId);

        if (processedEventRepository.existsById(eventId)) {
            log.warn("Event ID: {} has already been processed. Skipping processing to maintain idempotency.", eventId);
            return;
        }

        Inventory inventory = inventoryRepository.findByProductId(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory profile not found for product ID: " + productId));

        if (inventory.getAvailableStock() < quantity) {
            log.warn("Insufficient stock for product ID: {}. Available: {}, Requested: {}",
                    productId, inventory.getAvailableStock(), quantity);
            throw new InsufficientInventoryException("Stock insufficient for product ID: " + productId);
        }

        int updatedStock = inventory.getAvailableStock() - quantity;
        inventory.setAvailableStock(updatedStock);

        inventoryRepository.save(inventory);

        ProcessedEvent processedEvent = new ProcessedEvent(eventId, LocalDateTime.now());
        processedEventRepository.save(processedEvent);

        log.info("Successfully deducted stock for product ID: {}. New stock: {} and registered event ID: {}",
                productId, updatedStock, eventId);
    }
}
