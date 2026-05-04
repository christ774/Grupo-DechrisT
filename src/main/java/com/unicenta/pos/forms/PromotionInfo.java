package com.unicenta.pos.forms;

public class PromotionInfo {

    public static final String TYPE_PERCENT = "PERCENT";
    public static final String TYPE_FIXED = "FIXED";

    private final String id;
    private final String name;
    private final String type;
    private final double value;
    private final double minAmount;
    private final String productId;
    private final String categoryId;

    public PromotionInfo(String id, String name, String type, double value,
                         double minAmount, String productId, String categoryId) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.value = value;
        this.minAmount = minAmount;
        this.productId = productId;
        this.categoryId = categoryId;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getType() { return type; }
    public double getValue() { return value; }
    public double getMinAmount() { return minAmount; }
    public String getProductId() { return productId; }
    public String getCategoryId() { return categoryId; }

    public double calculateDiscount(double ticketTotal) {
        if (ticketTotal < minAmount) return 0.0;
        if (TYPE_PERCENT.equals(type)) {
            return ticketTotal * value / 100.0;
        } else if (TYPE_FIXED.equals(type)) {
            return Math.min(value, ticketTotal);
        }
        return 0.0;
    }
}
