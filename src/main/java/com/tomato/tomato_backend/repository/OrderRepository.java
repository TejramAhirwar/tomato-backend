package com.tomato.tomato_backend.repository;
import com.tomato.tomato_backend.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface OrderRepository extends JpaRepository<OrderEntity,String> {
    Optional<OrderEntity> findByIdempotencyKey(String key);
    long countByRiderIdAndStatusIn(String riderId, List<OrderStatus> statuses);
    List<OrderEntity> findByStatus(OrderStatus status);
}