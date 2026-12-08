package com.techie.microservices.notification.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.mail.javamail.MimeMessagePreparator;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final JavaMailSender javaMailSender;

    @KafkaListener(topics = "order-placed")
    public void listen(com.techie.microservices.order.event.OrderPlacedEvent orderPlacedEvent) {
        log.info("Got Message from order-placed topic {}", orderPlacedEvent);
        MimeMessagePreparator messagePreparator = mimeMessage -> {
            MimeMessageHelper messageHelper = new MimeMessageHelper(mimeMessage, "UTF-8");
            messageHelper.setFrom("cskh@cellphones-demo.vn");
            messageHelper.setTo(orderPlacedEvent.getEmail().toString());
            messageHelper.setSubject(String.format("[CellphoneS] Xác nhận đơn hàng #%s thành công", orderPlacedEvent.getOrderNumber()));
            messageHelper.setText(String.format("""
                            Xin chào %s %s,

                            Cảm ơn Quý khách đã tin tưởng mua sắm tại hệ thống CellphoneS!
                            Đơn hàng #%s của Quý khách đã được tiếp nhận và giữ máy tại kho.

                            Tổng đài CSKH miễn phí: 1800.2097 (7h30 - 22h00).
                            Quý khách có thể theo dõi trạng thái giao nhanh 2h hoặc lịch hẹn nhận tại cửa hàng trong mục "Tra cứu đơn hàng".

                            Trân trọng,
                            Hệ thống bán lẻ CellphoneS & Smember
                            """,
                    orderPlacedEvent.getLastName().toString(),
                    orderPlacedEvent.getFirstName().toString(),
                    orderPlacedEvent.getOrderNumber()));
        };
        try {
            javaMailSender.send(messagePreparator);
            log.info("Order Notification email sent!!");
        } catch (MailException e) {
            log.error("Exception occurred when sending mail", e);
            throw new RuntimeException("Exception occurred when sending mail to customer", e);
        }
    }
}
