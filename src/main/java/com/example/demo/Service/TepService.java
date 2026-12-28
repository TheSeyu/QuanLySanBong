package com.example.demo.Service;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import javax.imageio.*;
import javax.imageio.stream.ImageInputStream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/** Lưu ảnh tải lên. Loại tệp được nhận diện từ nội dung, không dựa vào tên tệp. */
@Service
public class TepService {
    private static final long TOI_DA = 5L * 1024 * 1024;
    private static final Map<String, String> ANH = Map.of("JPEG", "jpg", "png", "png", "gif", "gif");

    private final Path thuMuc;

    public TepService(@Value("${app.thu-muc-tai-len}") String thuMuc) {
        this.thuMuc = Path.of(thuMuc).toAbsolutePath().normalize();
    }

    public Path getThuMucCongKhai() { return thuMuc.resolve("anh"); }

    /** Lưu ảnh công khai, trả về tên tệp; trả về null nếu người dùng không chọn tệp. */
    public String luuAnh(MultipartFile tep) {
        if (trong(tep)) return null;
        String duoi = duoiAnh(tep);
        if (duoi == null) throw new NghiepVuException("Ảnh phải là tệp png, gif, jpg hoặc jpeg");
        return luu(tep, "anh", duoi);
    }

    private boolean trong(MultipartFile tep) {
        if (tep == null || tep.isEmpty()) return true;
        if (tep.getSize() > TOI_DA) throw new NghiepVuException("Tệp quá lớn, tối đa 5MB");
        return false;
    }

    private String duoiAnh(MultipartFile tep) {
        try (InputStream in = tep.getInputStream(); ImageInputStream anh = ImageIO.createImageInputStream(in)) {
            Iterator<ImageReader> doc = ImageIO.getImageReaders(anh);
            return doc.hasNext() ? ANH.get(doc.next().getFormatName()) : null;
        } catch (IOException e) {
            return null;
        }
    }

    private String luu(MultipartFile tep, String nhom, String duoi) {
        String ten = UUID.randomUUID() + "." + duoi;
        try (InputStream in = tep.getInputStream()) {
            Path dich = thuMuc.resolve(nhom);
            Files.createDirectories(dich);
            Files.copy(in, dich.resolve(ten));
            return ten;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
