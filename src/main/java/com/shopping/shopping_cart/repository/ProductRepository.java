package com.shopping.shopping_cart.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.shopping.shopping_cart.entity.Product;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
}
