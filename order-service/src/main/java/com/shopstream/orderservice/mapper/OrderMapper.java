package com.shopstream.orderservice.mapper;

import com.shopstream.orderservice.dto.OrderRequest;
import com.shopstream.orderservice.dto.OrderResponse;
import com.shopstream.orderservice.entity.Order;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface OrderMapper {
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    Order toEntity(OrderRequest request);

    OrderResponse toResponse(Order order);
}
