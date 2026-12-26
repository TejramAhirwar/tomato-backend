package com.tomato.tomato_backend.repository;
import com.tomato.tomato_backend.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface OfferRepository extends JpaRepository<Offer,String> {
    List<Offer> findByRiderIdAndStatus(String riderId, String status);
    List<Offer> findByOrderIdAndStatus(String orderId, String status);
}