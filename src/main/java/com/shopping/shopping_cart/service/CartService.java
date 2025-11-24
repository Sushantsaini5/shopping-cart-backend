package com.shopping.shopping_cart.service;

import com.shopping.shopping_cart.entity.*;
import com.shopping.shopping_cart.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class CartService {

	@Autowired
	private CartRepository cartRepository;

	@Autowired
	private CartItemRepository cartItemRepository;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private OrderRepository orderRepository;

	@Autowired
	private UserRepository userRepository;

	public Cart getOrCreateCart(User user) {
		Optional<Cart> existingCart = cartRepository.findByUser(user);
		if (existingCart.isPresent()) {
			return existingCart.get();
		}

		Cart cart = new Cart();
		cart.setUser(user);
		cart.setTotalPrice(0.0);
		return cartRepository.save(cart);
	}

	@Transactional
	public Cart addToCart(User user, Long productId, Integer quantity) {
		Cart cart = getOrCreateCart(user);
		Product product = productRepository.findById(productId)
				.orElseThrow(() -> new RuntimeException("Product not found"));

		if (product.getQuantity() < quantity) {
			throw new RuntimeException("Not enough stock available");
		}

		Optional<CartItem> existingItem = cartItemRepository.findByCartAndProduct(cart, product);

		if (existingItem.isPresent()) {
			CartItem item = existingItem.get();
			item.setQuantity(item.getQuantity() + quantity);
			item.setPrice(product.getPrice() * item.getQuantity());
			cartItemRepository.save(item);
		} else {
			CartItem item = new CartItem();
			item.setCart(cart);
			item.setProduct(product);
			item.setQuantity(quantity);
			item.setPrice(product.getPrice() * quantity);
			cartItemRepository.save(item);
		}

		updateCartTotal(cart);
		return cart;
	}

	@Transactional
	public Cart removeFromCart(User user, Long itemId) {
		Cart cart = cartRepository.findByUser(user).orElseThrow(() -> new RuntimeException("Cart not found"));

		CartItem itemToRemove = cartItemRepository.findById(itemId)
				.orElseThrow(() -> new RuntimeException("Item not found in cart"));

		// Verify the item belongs to this user's cart
		if (!itemToRemove.getCart().getId().equals(cart.getId())) {
			throw new RuntimeException("Item does not belong to your cart");
		}

		// Remove the item from the cart's items list FIRST
		cart.getItems().remove(itemToRemove);

		// Delete the cart item
		cartItemRepository.delete(itemToRemove);

		// Recalculate total price
		Double newTotal = cart.getItems().stream().mapToDouble(item -> item.getPrice() * item.getQuantity()).sum();
		cart.setTotalPrice(newTotal);

		// Save the updated cart
		return cartRepository.save(cart);
	}

	public Cart getCart(User user) {
		return getOrCreateCart(user);
	}

	private void updateCartTotal(Cart cart) {
		double total = cart.getItems().stream().mapToDouble(CartItem::getPrice).sum();
		cart.setTotalPrice(total);
		cartRepository.save(cart);
	}

	@Transactional
	public Order checkout(User user) {
		Cart cart = getOrCreateCart(user);

		if (cart.getItems().isEmpty()) {
			throw new RuntimeException("Cart is empty");
		}

		// Check stock availability
		for (CartItem item : cart.getItems()) {
			Product product = item.getProduct();
			if (product.getQuantity() < item.getQuantity()) {
				throw new RuntimeException("Not enough stock for " + product.getName());
			}
		}

		// Update product quantities
		for (CartItem item : cart.getItems()) {
			Product product = item.getProduct();
			product.setQuantity(product.getQuantity() - item.getQuantity());
			productRepository.save(product);
		}

		// Create order
		Order order = new Order();
		order.setUser(user);
		order.setTotalAmount(cart.getTotalPrice());
		order.setStatus("COMPLETED");
		order.setOrderDate(LocalDateTime.now());

		StringBuilder orderDetails = new StringBuilder();
		for (CartItem item : cart.getItems()) {
			orderDetails.append(item.getProduct().getName()).append(" x ").append(item.getQuantity()).append(" = $")
					.append(item.getPrice()).append("; ");
		}
		order.setOrderDetails(orderDetails.toString());

		orderRepository.save(order);

		// Clear cart
		cartItemRepository.deleteAll(cart.getItems());
		cart.getItems().clear();
		cart.setTotalPrice(0.0);
		cartRepository.save(cart);

		return order;
	}
}
