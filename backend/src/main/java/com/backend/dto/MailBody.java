package com.backend.dto;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.math.BigDecimal;
import java.util.List;

import com.backend.entity.Order;
import com.backend.entity.OrderItem;
import com.backend.entity.Refund;
import lombok.Builder;

@Builder
public record MailBody(
        String to,
        String subject,
        String text,
        boolean html) {

    public static MailBody forgotPassword(String email, Integer otp) {
            String content = loadTemplate("mails/ForgotPassword.html")
                .replace("{{otp}}", otp.toString());

        return new MailBody(
                email,
                "OTP for Forgot Password request",
                content,
                true
        );
    }

    public static MailBody orderConfirmation(Order order, List<OrderItem> items) {
        String itemRows = items.stream()
                .map(item -> """
                        <tr>
                          <td>%s x %d</td>
                          <td style="text-align: right;">%s %s</td>
                        </tr>
                        """.formatted(
                        escapeHtml(item.getProductName()),
                        item.getQuantity(),
                        escapeHtml(order.getCurrency()),
                        formatAmount(item.getLineTotal())))
                .reduce("", String::concat);

        String content = loadTemplate("mails/OrderConfirmation.html")
                .replace("{{orderId}}", order.getId().toString())
                .replace("{{customerName}}", escapeHtml(order.getShippingFirstName()))
                .replace("{{itemRows}}", itemRows)
                .replace("{{currency}}", escapeHtml(order.getCurrency()))
                .replace("{{total}}", formatAmount(order.getTotal()))
                .replace("{{shippingName}}", escapeHtml(
                        order.getShippingFirstName() + " " + order.getShippingLastName()))
                .replace("{{shippingAddress}}", escapeHtml(order.getShippingAddressLine1()))
                .replace("{{shippingCity}}", escapeHtml(
                        order.getShippingCity() + ", " + order.getShippingPostalCode()))
                .replace("{{shippingCountry}}", escapeHtml(order.getShippingCountryCode()));

        return new MailBody(
                order.getContactEmail(),
                "Order #" + order.getId() + " confirmation",
                content,
                true);
    }

    public static MailBody paymentFailed(Order order) {
        String content = loadTemplate("mails/PaymentFailed.html")
                .replace("{{orderId}}", order.getId().toString())
                .replace("{{customerName}}", escapeHtml(order.getShippingFirstName()));

        return new MailBody(
                order.getContactEmail(),
                "Payment failed for order #" + order.getId(),
                content,
                true);
    }

    public static MailBody orderCancelled(Order order) {
        String content = loadTemplate("mails/OrderCancelled.html")
                .replace("{{orderId}}", order.getId().toString())
                .replace("{{customerName}}", escapeHtml(order.getShippingFirstName()));

        return new MailBody(
                order.getContactEmail(),
                "Order #" + order.getId() + " canceled",
                content,
                true);
    }

    public static MailBody refundConfirmation(Order order, Refund refund) {
        String content = loadTemplate("mails/RefundProcessed.html")
                .replace("{{orderId}}", order.getId().toString())
                .replace("{{customerName}}", escapeHtml(order.getShippingFirstName()))
                .replace("{{currency}}", escapeHtml(order.getCurrency()))
                .replace("{{amount}}", formatAmount(refund.getAmount()));

        return new MailBody(
                order.getContactEmail(),
                "Refund processed for order #" + order.getId(),
                content,
                true);
    }

    private static String loadTemplate(String templatePath) {
        try (InputStream inputStream = MailBody.class
                .getClassLoader()
                .getResourceAsStream(templatePath)) {

            if (inputStream == null) {
                throw new IllegalStateException("Email template not found");
            }

            return new String(
                    inputStream.readAllBytes(),
                    StandardCharsets.UTF_8
            );
            
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Could not load email template", exception);
        }
    }

    private static String formatAmount(BigDecimal amount) {
        return amount.setScale(2).toPlainString();
    }

    private static String escapeHtml(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}