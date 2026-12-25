
package com.photostore.photostore.service;

import com.photostore.photostore.dto.CartDto;
import com.photostore.photostore.dto.CartItemDto;
import com.photostore.photostore.entity.Cart;
import com.photostore.photostore.entity.CartItem;
import com.photostore.photostore.entity.Product;
import com.photostore.photostore.entity.User;
import com.photostore.photostore.exception.BusinessException;
import com.photostore.photostore.exception.ResourceNotFoundException;
import com.photostore.photostore.repository.CartItemRepository;
import com.photostore.photostore.repository.CartRepository;
import com.photostore.photostore.repository.ProductRepository;
import com.photostore.photostore.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public CartDto getCart(String email) {
        return calculateCart(getCartEntity(email));
    }

    @Transactional
    public CartDto addProduct(String email, Long productId, Integer quantity) {

        validateQuantity(quantity);

        Cart cart = getCartEntity(email);

        Product product = getActiveProduct(productId);
        validateStock(product, quantity);

        CartItem item = cartItemRepository
                .findByCartIdAndProductId(cart.getId(), productId)
                .orElse(null);

        if (item != null) {
            int newQuantity = item.getQuantity() + quantity;
            validateStock(product, newQuantity);
            item.setQuantity(newQuantity);
        } else {
            item = new CartItem();
            item.setCart(cart);
            item.setProduct(product);
            item.setQuantity(quantity);
        }

        cartItemRepository.save(item);

        return calculateCart(cart);
    }

    @Transactional
    public CartDto updateQuantity(
            String email,
            Long itemId,
            Integer quantity
    ) {
        validateQuantity(quantity);

        Cart cart = getCartEntity(email);

        CartItem item = cartItemRepository.findById(itemId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Позиция корзины не найдена")
                );

        if (!item.getCart().getId().equals(cart.getId())) {
            throw new BusinessException("Нет доступа к этой позиции корзины");
        }

        validateStock(item.getProduct(), quantity);

        item.setQuantity(quantity);
        cartItemRepository.save(item);

        return calculateCart(cart);
    }

    @Transactional
    public CartDto removeProduct(String email, Long itemId) {

        Cart cart = getCartEntity(email);

        CartItem item = cartItemRepository.findById(itemId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Позиция корзины не найдена")
                );

        if (!item.getCart().getId().equals(cart.getId())) {
            throw new BusinessException("Нет доступа к этой позиции корзины");
        }

        cartItemRepository.delete(item);

        return calculateCart(cart);
    }

    @Transactional
    public void clearCart(String email) {
        Cart cart = getCartEntity(email);
        cartItemRepository.deleteByCartId(cart.getId());
    }

    @Transactional(readOnly = true)
    public Cart getCartEntity(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Пользователь не найден")
                );

        return cartRepository.findByUserId(user.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Корзина пользователя не найдена")
                );
    }


    public CartDto createEmptyGuestCart() {
        CartDto cart = new CartDto();
        cart.setItems(new ArrayList<>());
        cart.setTotalQuantity(0);
        cart.setTotalAmount(BigDecimal.ZERO);
        cart.setDiscountAmount(BigDecimal.ZERO);
        cart.setFinalAmount(BigDecimal.ZERO);
        return cart;
    }

    @Transactional(readOnly = true)
    public CartDto refreshGuestCart(CartDto cart) {
        if (cart == null) {
            return createEmptyGuestCart();
        }

        return recalculateGuestCart(cart);
    }


    @Transactional(readOnly = true)
    public CartDto addGuestProduct(
            CartDto cart,
            Long productId,
            Integer quantity
    ) {
        validateQuantity(quantity);

        Product product = getActiveProduct(productId);
        CartDto result = cart != null ? cart : createEmptyGuestCart();

        CartItemDto item = result.getItems().stream()
                .filter(i -> i.getProductId().equals(productId))
                .findFirst()
                .orElse(null);

        int newQuantity = quantity;

        if (item != null) {
            newQuantity += item.getQuantity();
        }

        validateStock(product, newQuantity);

        if (item == null) {
            item = new CartItemDto();
            item.setId(product.getId());
            item.setProductId(product.getId());
            item.setProductName(product.getName());
            item.setProductImage(product.getImageUrl());
            item.setBrand(product.getBrand());
            item.setPrice(product.getPrice());
            item.setStockQuantity(product.getStockQuantity());

            result.getItems().add(item);
        }

        item.setQuantity(newQuantity);
        item.setTotalPrice(
                product.getPrice().multiply(BigDecimal.valueOf(newQuantity))
        );

        return recalculateGuestCart(result);
    }

    @Transactional(readOnly = true)
    public CartDto updateGuestQuantity(
            CartDto cart,
            Long productId,
            Integer quantity
    ) {
        validateQuantity(quantity);

        CartDto result = cart != null ? cart : createEmptyGuestCart();

        CartItemDto item = result.getItems().stream()
                .filter(i -> i.getProductId().equals(productId))
                .findFirst()
                .orElseThrow(() ->
                        new ResourceNotFoundException("Товар не найден в корзине")
                );

        Product product = getActiveProduct(productId);
        validateStock(product, quantity);

        item.setQuantity(quantity);
        item.setStockQuantity(product.getStockQuantity());
        item.setPrice(product.getPrice());
        item.setTotalPrice(
                product.getPrice().multiply(BigDecimal.valueOf(quantity))
        );

        return recalculateGuestCart(result);
    }

    public CartDto removeGuestProduct(CartDto cart, Long productId) {

        CartDto result = cart != null ? cart : createEmptyGuestCart();

        result.getItems().removeIf(
                item -> item.getProductId().equals(productId)
        );

        return recalculateGuestCart(result);
    }

    public CartDto clearGuestCart() {
        return createEmptyGuestCart();
    }

    @Transactional
    public void mergeGuestCart(String email, CartDto guestCart) {

        if (guestCart == null || guestCart.getItems() == null) {
            return;
        }

        for (CartItemDto item : guestCart.getItems()) {
            if (item.getProductId() == null || item.getQuantity() == null) {
                continue;
            }

            try {
                addProduct(
                        email,
                        item.getProductId(),
                        item.getQuantity()
                );
            } catch (BusinessException | ResourceNotFoundException ex) {

            }
        }
    }



    private CartDto recalculateGuestCart(CartDto cart) {

        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal discountAmount = BigDecimal.ZERO;
        int totalQuantity = 0;
        boolean canCheckout = !cart.getItems().isEmpty();

        for (CartItemDto item : cart.getItems()) {

            Product product = item.getProductId() == null
                    ? null
                    : productRepository.findById(item.getProductId())
                    .orElse(null);

            if (product == null) {
                item.setAvailable(false);
                item.setStockQuantity(0);
                item.setAvailabilityMessage("Товар больше не найден.");
                canCheckout = false;
            } else {
                item.setProductName(product.getName());
                item.setProductImage(product.getImageUrl());
                item.setBrand(product.getBrand());
                item.setPrice(product.getPrice());
                item.setStockQuantity(product.getStockQuantity());

                boolean active = Boolean.TRUE.equals(product.getActive());
                boolean inStock = product.getStockQuantity() != null
                        && product.getStockQuantity() > 0;

                item.setAvailable(active && inStock);

                if (!active) {
                    item.setAvailabilityMessage("Товар больше недоступен.");
                } else if (!inStock) {
                    item.setAvailabilityMessage("Товара больше нет на складе.");
                } else if (item.getQuantity() > product.getStockQuantity()) {
                    item.setAvailabilityMessage(
                            "Доступно только " + product.getStockQuantity()
                                    + " шт. Уменьшите количество."
                    );
                } else {
                    item.setAvailabilityMessage("");
                }

                if (!item.isAvailable()
                        || item.getQuantity() > product.getStockQuantity()) {
                    canCheckout = false;
                }

                if (product.getOldPrice() != null
                        && product.getOldPrice().compareTo(product.getPrice()) > 0) {

                    BigDecimal discount = product.getOldPrice()
                            .subtract(product.getPrice())
                            .multiply(BigDecimal.valueOf(item.getQuantity()));

                    discountAmount = discountAmount.add(discount);
                }
            }

            BigDecimal lineTotal = item.getPrice().multiply(
                    BigDecimal.valueOf(item.getQuantity())
            );

            item.setTotalPrice(lineTotal);
            totalAmount = totalAmount.add(lineTotal);
            totalQuantity += item.getQuantity();
        }

        cart.setTotalQuantity(totalQuantity);
        cart.setTotalAmount(totalAmount);
        cart.setDiscountAmount(discountAmount);
        cart.setFinalAmount(totalAmount);
        cart.setCanCheckout(canCheckout);

        return cart;
    }



    private CartDto calculateCart(Cart cart) {

        List<CartItem> items =
                cartItemRepository.findByCartId(cart.getId());

        CartDto dto = new CartDto();
        List<CartItemDto> itemDtos = new ArrayList<>();

        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal discountAmount = BigDecimal.ZERO;
        int totalQuantity = 0;
        boolean canCheckout = !items.isEmpty();

        for (CartItem item : items) {

            Product product = item.getProduct();
            BigDecimal price = product.getPrice();

            boolean active = Boolean.TRUE.equals(product.getActive());
            boolean inStock = product.getStockQuantity() != null
                    && product.getStockQuantity() > 0;

            boolean available = active && inStock;

            String availabilityMessage = "";

            if (!active) {
                availabilityMessage = "Товар больше недоступен.";
            } else if (!inStock) {
                availabilityMessage = "Товара больше нет на складе.";
            } else if (item.getQuantity() > product.getStockQuantity()) {
                availabilityMessage = "Доступно только "
                        + product.getStockQuantity()
                        + " шт. Уменьшите количество.";
            }

            if (!available || item.getQuantity() > product.getStockQuantity()) {
                canCheckout = false;
            }

            BigDecimal lineTotal = price.multiply(
                    BigDecimal.valueOf(item.getQuantity())
            );

            totalAmount = totalAmount.add(lineTotal);
            totalQuantity += item.getQuantity();

            if (product.getOldPrice() != null
                    && product.getOldPrice().compareTo(price) > 0) {

                BigDecimal discount = product.getOldPrice()
                        .subtract(price)
                        .multiply(BigDecimal.valueOf(item.getQuantity()));

                discountAmount = discountAmount.add(discount);
            }

            CartItemDto itemDto = new CartItemDto();

            itemDto.setId(item.getId());
            itemDto.setProductId(product.getId());
            itemDto.setProductName(product.getName());
            itemDto.setProductImage(product.getImageUrl());
            itemDto.setBrand(product.getBrand());
            itemDto.setPrice(price);
            itemDto.setQuantity(item.getQuantity());
            itemDto.setTotalPrice(lineTotal);
            itemDto.setStockQuantity(product.getStockQuantity());

            itemDto.setAvailable(available);
            itemDto.setAvailabilityMessage(availabilityMessage);

            itemDtos.add(itemDto);
        }

        dto.setId(cart.getId());
        dto.setItems(itemDtos);
        dto.setTotalQuantity(totalQuantity);
        dto.setTotalAmount(totalAmount);
        dto.setDiscountAmount(discountAmount);
        dto.setFinalAmount(totalAmount);
        dto.setCanCheckout(canCheckout);

        return dto;
    }


    private Product getActiveProduct(Long productId) {

        Product product = productRepository.findById(productId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Товар не найден")
                );

        if (!Boolean.TRUE.equals(product.getActive())) {
            throw new BusinessException("Товар недоступен для покупки");
        }

        return product;
    }

    private void validateQuantity(Integer quantity) {
        if (quantity == null || quantity < 1) {
            throw new BusinessException(
                    "Количество должно быть не меньше одного"
            );
        }
    }

    private void validateStock(Product product, Integer quantity) {
        if (quantity > product.getStockQuantity()) {
            throw new BusinessException(
                    "Недостаточно товара на складе"
            );
        }
    }
}
