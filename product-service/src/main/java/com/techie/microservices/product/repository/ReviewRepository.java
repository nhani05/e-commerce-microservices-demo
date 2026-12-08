package com.techie.microservices.product.repository;

import com.techie.microservices.product.model.Review;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface ReviewRepository extends MongoRepository<Review, String> {
    List<Review> findByProductIdOrderByCreatedAtDesc(String productId);
    void deleteByProductId(String productId);
}
