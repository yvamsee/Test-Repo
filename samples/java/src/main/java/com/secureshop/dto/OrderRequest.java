package com.secureshop.dto;

import java.math.BigDecimal;

/**
 * Order request DTO
 */
public class OrderRequest {
    
    // ⚠️ Issue: No validation
    private Long customerId;
    private Long productId;
    private int quantity;
    private String shippingAddress;
    private String paymentMethod;
    
    // ⚠️ Issue: Accepting card details directly
    private String cardNumber;
    private String cvv;
    
    public OrderRequest() {}
    
    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }
    
    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }
    
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    
    public String getShippingAddress() { return shippingAddress; }
    public void setShippingAddress(String shippingAddress) { this.shippingAddress = shippingAddress; }
    
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    
    public String getCardNumber() { return cardNumber; }
    public void setCardNumber(String cardNumber) { this.cardNumber = cardNumber; }
    
    public String getCvv() { return cvv; }
    public void setCvv(String cvv) { this.cvv = cvv; }
}
