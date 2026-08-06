package com.shopstream.inventoryservice.service;

public interface InventoryService {
    void deductInventory(Long productId, Integer quantity, String eventId);
}
