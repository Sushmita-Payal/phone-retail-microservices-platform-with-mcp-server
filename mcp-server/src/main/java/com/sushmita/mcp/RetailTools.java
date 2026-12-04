package com.sushmita.mcp;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
@Component
public class RetailTools {
    private final RetailClient client;
    private final boolean allowOrders;
    public RetailTools(RetailClient client,@Value("${retail.allow-orders}") boolean allowOrders) {this.client=client;this.allowOrders=allowOrders;}
    @McpTool(name="listProducts",description="List the phone catalog")
    public String listProducts(){return client.get("/api/products",false);}
    @McpTool(name="getProduct",description="Get a product by ID")
    public String getProduct(@McpToolParam(description="Product ID") String productId){return client.get("/api/products/{id}",false,productId);}
    @McpTool(name="checkInventory",description="Check inventory by product ID")
    public String checkInventory(@McpToolParam(description="Product ID") String productId){return client.get("/api/inventory/{id}",true,productId);}
    @McpTool(name="getOrderStatus",description="Get order status by order ID")
    public String getOrderStatus(@McpToolParam(description="Order ID") String orderId){return client.get("/api/orders/{id}",true,orderId);}
    @McpTool(name="getPaymentStatus",description="Get payment status by order ID")
    public String getPaymentStatus(@McpToolParam(description="Order ID") String orderId){return client.get("/api/payments/orders/{id}",true,orderId);}
    @McpTool(name="createOrder",description="Create a real demo order only after explicit user confirmation. Never retry automatically. Returns initial order state.")
    public String createOrder(@McpToolParam(description="Product ID") String productId,@McpToolParam(description="Positive quantity") int quantity){
        if(!allowOrders) throw new IllegalStateException("Order creation disabled; enable RETAIL_ALLOW_ORDERS for local testing");
        if(productId==null || productId.isBlank() || quantity<1) throw new IllegalArgumentException("Product ID and positive quantity required");
        return client.createOrder(productId,quantity);
    }
}
