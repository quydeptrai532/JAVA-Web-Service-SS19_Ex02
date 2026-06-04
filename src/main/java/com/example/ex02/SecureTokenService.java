package com.example.ex02; // Sửa lại package cho khớp project của bạn

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

import java.security.Key;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

public class SecureTokenService {

    // 1. KHẮC PHỤC LỖI THỜI GIAN: Đổi từ 30 ngày sang 15 phút
    private static final long ACCESS_TOKEN_EXPIRATION_MINUTES = 15;

    // 2. KHẮC PHỤC LỖI HARDCODE KEY: Lấy từ biến môi trường
    private Key getSigningKey() {
        String secretKey = System.getenv("JWT_SECRET_KEY");

        // Đoạn check này đảm bảo nếu bạn chưa kịp cài biến môi trường ở máy tính,
        // chương trình vẫn chạy được bằng một key dự phòng đủ mạnh (ít nhất 32 byte).
        if (secretKey == null || secretKey.trim().isEmpty()) {
            System.out.println("[CẢNH BÁO] Không tìm thấy biến môi trường JWT_SECRET_KEY. Đang sử dụng Key dự phòng cho mục đích Test.");
            secretKey = "ThisIsAVeryStrongSecretKeyForJwtAuthentication32Bytes!";
        }
        return Keys.hmacShaKeyFor(secretKey.getBytes());
    }

    public String generateAccessToken(String username) {
        Instant now = Instant.now();
        Instant expiry = now.plus(ACCESS_TOKEN_EXPIRATION_MINUTES, ChronoUnit.MINUTES);

        return Jwts.builder()
                .setSubject(username)
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(expiry))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    public boolean validateToken(String token) {
        try {
            Jwts.parserBuilder().setSigningKey(getSigningKey()).build().parseClaimsJws(token);
            return true;
        } catch (Exception e) {
            System.out.println("Token validation failed: " + e.getMessage());
            return false;
        }
    }

    // Hàm phụ trợ để lấy thời gian hết hạn chứng minh logic
    public Date getExpirationDateFromToken(String token) {
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
        return claims.getExpiration();
    }

    public static void main(String[] args) throws InterruptedException {
        SecureTokenService service = new SecureTokenService();
        String username = "investor_01";

        System.out.println("========== BẮT ĐẦU TEST ==========");

        // 1. Tạo token hợp lệ
        String validToken = service.generateAccessToken(username);
        System.out.println("\n[1] Valid Token sinh ra: " + validToken);
        System.out.println("Trạng thái validate: " + service.validateToken(validToken) + " (Kỳ vọng: true)");

        // 2. Kịch bản tấn công: Kẻ tấn công dùng một Secret Key khác để giả mạo Token
        System.out.println("\n[2] Kịch bản tấn công: Giả mạo token với Key sai...");
        String attackerKeyString = "AttackerFakeKeyThatIsAlso32BytesLong!!";
        Key attackerKey = Keys.hmacShaKeyFor(attackerKeyString.getBytes());

        String forgedToken = Jwts.builder()
                .setSubject("admin")
                .setExpiration(Date.from(Instant.now().plus(1, ChronoUnit.DAYS)))
                .signWith(attackerKey, SignatureAlgorithm.HS256) // Ký bằng key giả
                .compact();

        System.out.println("Hệ thống kiểm tra Token giả mạo: ");
        boolean isForgedValid = service.validateToken(forgedToken);
        System.out.println("Trạng thái validate token giả: " + isForgedValid + " (Kỳ vọng: false)");

        // 3. Chứng minh thời gian hết hạn chính xác 15 phút
        System.out.println("\n[3] Kiểm tra thời gian hết hạn 15 phút...");
        Date expirationDate = service.getExpirationDateFromToken(validToken);
        long diffInMinutes = (expirationDate.getTime() - System.currentTimeMillis()) / (60 * 1000);
        System.out.println("Thời gian token hết hạn được ghi nhận trong Payload là sau: ~" + diffInMinutes + " phút.");

        // TEST MÔ PHỎNG THỜI GIAN CHỜ (Dùng Thread.sleep theo yêu cầu)
        // Lưu ý: Để chứng minh nhanh gọn, mình tạo riêng một token sống 2 giây thay vì bắt bạn chờ 15 phút.
        // Nếu bạn THỰC SỰ muốn chờ 15 phút, thay số 2000 thành (15 * 60 * 1000) tức là 900000.
        System.out.println("\n[4] Mô phỏng Thread.sleep() chờ token hết hạn (Test với token 2 giây để demo)...");
        Instant now = Instant.now();
        String shortLivedToken = Jwts.builder()
                .setSubject(username)
                .setExpiration(Date.from(now.plusSeconds(2))) // Sống đúng 2 giây
                .signWith(service.getSigningKey(), SignatureAlgorithm.HS256)
                .compact();

        System.out.println("Đã tạo token ngắn hạn. Chờ 3 giây...");
        Thread.sleep(3000); // Ngủ 3 giây để đảm bảo token 2 giây bị quá hạn

        System.out.println("Đánh giá lại token sau khi tỉnh dậy:");
        boolean isShortLivedValid = service.validateToken(shortLivedToken);
        System.out.println("Trạng thái validate sau khi hết hạn: " + isShortLivedValid + " (Kỳ vọng: false)");
    }
}