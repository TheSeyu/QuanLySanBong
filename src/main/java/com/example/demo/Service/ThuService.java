package com.example.demo.Service;

import org.slf4j.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Gửi email. Thư chỉ đi sau khi giao dịch đã lưu xong và chạy nền nên không làm chậm trang.
 * Khi chưa cấu hình spring.mail.host, nội dung thư được in ra cửa sổ chạy ứng dụng.
 */
@Service
public class ThuService {
    private static final Logger log = LoggerFactory.getLogger(ThuService.class);

    public record Thu(String den, String tieuDe, String noiDung) {}

    private final ApplicationEventPublisher suKien;
    private final JavaMailSender mail;
    private final String nguoiGui;

    public ThuService(ApplicationEventPublisher suKien, ObjectProvider<JavaMailSender> mail,
                      @Value("${app.email-gui:}") String nguoiGui) {
        this.suKien = suKien;
        this.mail = mail.getIfAvailable();
        this.nguoiGui = nguoiGui;
    }

    public void gui(String den, String tieuDe, String noiDung) {
        suKien.publishEvent(new Thu(den, tieuDe, noiDung));
    }

    @Async
    @TransactionalEventListener(fallbackExecution = true)
    public void chuyenThu(Thu thu) {
        if (mail == null) {
            log.info("\n----- EMAIL (chưa cấu hình máy chủ thư) -----\nĐến: {}\nTiêu đề: {}\n{}\n---------------------------------------------",
                thu.den(), thu.tieuDe(), thu.noiDung());
            return;
        }
        try {
            SimpleMailMessage m = new SimpleMailMessage();
            if (!nguoiGui.isBlank()) m.setFrom(nguoiGui);
            m.setTo(thu.den());
            m.setSubject(thu.tieuDe());
            m.setText(thu.noiDung());
            mail.send(m);
        } catch (RuntimeException e) {
            log.error("Không gửi được email \"{}\"", thu.tieuDe(), e);
        }
    }
}
