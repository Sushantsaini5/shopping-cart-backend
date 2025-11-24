package com.shopping.shopping_cart.controller;


import com.shopping.shopping_cart.entity.Cart;
import com.shopping.shopping_cart.entity.Order;
import com.shopping.shopping_cart.entity.User;
import com.shopping.shopping_cart.service.CartService;
import com.shopping.shopping_cart.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/cart")
@CrossOrigin(origins = "http://localhost:3000")
public class CartController {
    
    @Autowired
    private CartService cartService;
    
    @Autowired
    private UserService userService;
    
    @PostMapping("/add")
    public ResponseEntity<?> addToCart(@RequestHeader("Authorization") String auth,
                                       @RequestBody Map<String, Object> request) {
        try {
            String username = extractUsername(auth);
            User user = userService.findByUsername(username);
            
            Long productId = Long.valueOf(request.get("productId").toString());
            Integer quantity = Integer.valueOf(request.get("quantity").toString());
            
            Cart cart = cartService.addToCart(user, productId, quantity);
            return ResponseEntity.ok(cart);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    @GetMapping("/view")
    public ResponseEntity<?> viewCart(@RequestHeader("Authorization") String auth) {
        try {
            String username = extractUsername(auth);
            User user = userService.findByUsername(username);
            
            Cart cart = cartService.getCart(user);
            return ResponseEntity.ok(cart);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    @DeleteMapping("/remove/{itemId}")
    public ResponseEntity<?> removeFromCart(@RequestHeader("Authorization") String auth,
                                           @PathVariable Long itemId) {
        try {
            String username = extractUsername(auth);
            User user = userService.findByUsername(username);
            
            Cart cart = cartService.removeFromCart(user, itemId);
            return ResponseEntity.ok(cart);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    @PostMapping("/checkout")
    public ResponseEntity<?> checkout(@RequestHeader("Authorization") String auth) {
        try {
            String username = extractUsername(auth);
            User user = userService.findByUsername(username);
            
            Order order = cartService.checkout(user);
            return ResponseEntity.ok(Map.of(
                "message", "Order placed successfully",
                "order", order
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    private String extractUsername(String auth) {
        String base64Credentials = auth.substring("Basic".length()).trim();
        byte[] credDecoded = java.util.Base64.getDecoder().decode(base64Credentials);
        String credentials = new String(credDecoded);
        return credentials.split(":")[0];
    }
}