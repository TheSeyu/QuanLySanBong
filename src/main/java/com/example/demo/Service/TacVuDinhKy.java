package com.example.demo.Service;

import org.slf4j.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Chạy nền: mỗi lịch được xử lý trong giao dịch riêng nên một lịch lỗi không ảnh hưởng lịch khác. */
@Component
public class TacVuDinhKy {
    private static final Logger log = LoggerFactory.getLogger(TacVuDinhKy.class);
    private final DatSanService datSan;

    public TacVuDinhKy(DatSanService datSan) { this.datSan = datSan; }

    @Scheduled(fixedDelayString = "${app.chu-ky-xu-ly-ms:30000}", initialDelay = 5000)
    public void chay() {
        for (Long id : datSan.canXuLyTuDong()) {
            try {
                datSan.xuLyTuDong(id);
            } catch (RuntimeException e) {
                log.error("Lỗi khi tự động xử lý lịch đặt {}", id, e);
            }
        }
    }
}
