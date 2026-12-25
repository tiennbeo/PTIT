package vn.pims.service;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import vn.pims.exception.ApiError;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import static vn.pims.exception.ApiError.require;

/**
 * Lưu tệp đính kèm trên đĩa, ngoài vùng public. Tên lưu do hệ thống sinh; tên gốc chỉ để hiển thị.
 */
@Log4j2
@Component
public class AttachmentStorage {
    private static final Map<String, String> TYPES = new HashMap<>();

    static {
        TYPES.put("pdf", "application/pdf");
        TYPES.put("png", "image/png");
        TYPES.put("jpg", "image/jpeg");
        TYPES.put("jpeg", "image/jpeg");
        TYPES.put("gif", "image/gif");
        TYPES.put("txt", "text/plain");
        TYPES.put("csv", "text/csv");
        TYPES.put("doc", "application/msword");
        TYPES.put("xls", "application/vnd.ms-excel");
        TYPES.put("ppt", "application/vnd.ms-powerpoint");
        TYPES.put("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        TYPES.put("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        TYPES.put("pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation");
        TYPES.put("zip", "application/zip");
    }

    @RequiredArgsConstructor(access = AccessLevel.PACKAGE)
    public static final class Stored {
        public final String storedName, originalName, contentType;
        public final long size;
    }

    private final Path root;
    private final long maxBytes;

    public AttachmentStorage(
            @Value("${app.storage-dir:./data/attachments}") String dir,
            @Value("${app.max-upload-bytes:10485760}") long maxBytes
    ) {
        this.root = Paths.get(dir).toAbsolutePath().normalize();
        this.maxBytes = maxBytes;
        log.info("Thư mục lưu tệp đính kèm: {}, tối đa {} byte/tệp", root, maxBytes);
    }

    /**
     * Kiểm tra rồi ghi tệp. Nơi gọi chịu trách nhiệm xóa tệp nếu ghi metadata thất bại.
     */
    public Stored save(MultipartFile file) {
        require(file != null && !file.isEmpty(), 400, "Cần chọn tệp đính kèm");
        require(file.getSize() <= maxBytes, 413, "Tệp vượt quá dung lượng cho phép (" + maxBytes / 1048576 + " MB)");
        String name = displayName(file.getOriginalFilename());
        String ext = extension(name);
        String type = TYPES.get(ext);
        require(type != null, 400, "Loại tệp không được hỗ trợ");
        String stored = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path target = path(stored);
        try {
            Files.createDirectories(root);
            try (InputStream in = file.getInputStream()) {
                byte[] head = new byte[512];
                int n = readFully(in, head);
                require(n > 0, 400, "Tệp rỗng");
                require(signatureOk(ext, head, n), 400, "Nội dung tệp không khớp với loại tệp");
                // Ghi phần đầu đã đọc, rồi phần còn lại, không vượt quá giới hạn.
                try (java.io.OutputStream out = Files.newOutputStream(target, java.nio.file.StandardOpenOption.CREATE_NEW)) {
                    out.write(head, 0, n);
                    long total = n;
                    byte[] buf = new byte[8192];
                    int r;
                    while ((r = in.read(buf)) > 0) {
                        total += r;
                        require(total <= maxBytes, 413, "Tệp vượt quá dung lượng cho phép (" + maxBytes / 1048576 + " MB)");
                        out.write(buf, 0, r);
                    }
                    log.info("Đã lưu tệp {} ({} byte, {})", stored, total, type);
                    return new Stored(stored, name, type, total);
                }
            }
        } catch (IOException e) {
            log.error("Không ghi được tệp {}", stored, e);
            delete(stored);
            throw new ApiError(500, "Không lưu được tệp, vui lòng thử lại");
        } catch (RuntimeException e) {
            delete(stored);
            throw e;
        }
    }

    public Resource open(String storedName) {
        Path p = path(storedName);
        require(Files.isRegularFile(p), 404, "Không tìm thấy tệp");
        return new FileSystemResource(p);
    }

    public void delete(String storedName) {
        try {
            if (Files.deleteIfExists(path(storedName))) log.info("Đã xóa tệp {}", storedName);
        } catch (IOException | RuntimeException ignored) {
            // Tệp mồ côi không ảnh hưởng dữ liệu nghiệp vụ.
        }
    }

    private Path path(String storedName) {
        Path p = root.resolve(storedName).normalize();
        require(p.startsWith(root) && p.getParent().equals(root), 400, "Tên tệp không hợp lệ");
        return p;
    }

    private static String displayName(String raw) {
        String s = raw == null ? "" : raw;
        s = s.substring(Math.max(s.lastIndexOf('/'), s.lastIndexOf('\\')) + 1);
        s = s.replaceAll("[\\p{Cntrl}]", "").trim();
        require(!s.isEmpty(), 400, "Tên tệp không hợp lệ");
        if (s.length() > 255) {
            String ext = extension(s);
            s = s.substring(0, 255 - ext.length() - 1) + "." + ext;
        }
        return s;
    }

    private static String extension(String name) {
        int i = name.lastIndexOf('.');
        return i < 0 ? "" : name.substring(i + 1).toLowerCase(Locale.ROOT);
    }

    private static int readFully(InputStream in, byte[] b) throws IOException {
        int n = 0, r;
        while (n < b.length && (r = in.read(b, n, b.length - n)) > 0) n += r;
        return n;
    }

    private static boolean startsWith(byte[] b, int n, int... sig) {
        if (n < sig.length) return false;
        for (int i = 0; i < sig.length; i++) if ((b[i] & 0xFF) != sig[i]) return false;
        return true;
    }

    private static boolean signatureOk(String ext, byte[] b, int n) {
        switch (ext) {
            case "pdf":
                return startsWith(b, n, 0x25, 0x50, 0x44, 0x46);
            case "png":
                return startsWith(b, n, 0x89, 0x50, 0x4E, 0x47);
            case "jpg":
            case "jpeg":
                return startsWith(b, n, 0xFF, 0xD8, 0xFF);
            case "gif":
                return startsWith(b, n, 0x47, 0x49, 0x46, 0x38);
            case "zip":
            case "docx":
            case "xlsx":
            case "pptx":
                return startsWith(b, n, 0x50, 0x4B);
            case "doc":
            case "xls":
            case "ppt":
                return startsWith(b, n, 0xD0, 0xCF, 0x11, 0xE0);
            default:
                // txt, csv: không chứa byte NUL.
                for (int i = 0; i < n; i++) if (b[i] == 0) return false;
                return true;
        }
    }
}
