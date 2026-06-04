Phần 1 - Phân tích logic
Dưới đây là phần phân tích chi tiết về 2 lỗ hổng nghiêm trọng trong đoạn code InsecureTokenService:

1. Lỗ hổng 1: Hardcode Secret Key (HARDCODED_SECRET_KEY)

Phân tích: Việc lưu trữ khóa bí mật dưới dạng văn bản rõ (plain text) trực tiếp trong mã nguồn là một vi phạm nghiêm trọng nguyên tắc bảo mật. Khóa bí mật (Secret Key) đóng vai trò là "chữ ký" duy nhất để server xác nhận token có phải do chính hệ thống sinh ra hay không.

Hậu quả & Kịch bản khai thác: * Kẻ tấn công có thể dễ dàng lấy được khóa này thông qua nhiều cách: dịch ngược (reverse-engineering) file thực thi .jar/.class, truy cập vào kho chứa mã nguồn (Git), hoặc do nhân viên nội bộ rò rỉ.

Một khi có được Secret Key, kẻ tấn công hoàn toàn nắm quyền sinh sát. Chúng có thể sử dụng thư viện JWT để tự tạo ra các Access Token giả mạo hợp lệ, tự cấp cho mình quyền quản trị viên ("sub": "admin"). Khi gửi token này lên server, hàm validateToken sẽ parse thành công vì chữ ký khớp hoàn toàn. Hậu quả là kẻ tấn công chiếm quyền điều khiển hệ thống, trộm cắp dữ liệu chứng khoán hoặc thực hiện các giao dịch trái phép.

2. Lỗ hổng 2: Thời gian sống của Token quá dài (ACCESS_TOKEN_EXPIRATION_DAYS = 30)

Phân tích: Access Token được thiết kế theo cơ chế Stateless (phi trạng thái), nghĩa là một khi token đã được phát hành, server thường không lưu lại trạng thái của nó và sẽ tin tưởng nó cho đến khi nó tự hết hạn. Việc cấu hình thời gian hết hạn lên tới 30 ngày là tạo ra một cửa sổ rủi ro (window of vulnerability) quá lớn.

Hậu quả & Kịch bản khai thác:

Giả sử người dùng đăng nhập tại một mạng Wi-Fi công cộng hoặc máy tính của họ bị nhiễm mã độc, kẻ tấn công đánh cắp được chuỗi Access Token này (thông qua XSS hoặc Man-in-the-Middle).

Vì token sống tới 30 ngày, kẻ tấn công có thể mang token này về máy của chúng và thản nhiên gọi API để thực hiện các lệnh mua/bán chứng khoán trong suốt 1 tháng mà hệ thống không hề hay biết. Ngay cả khi người dùng nhận ra sự bất thường và đổi mật khẩu, token cũ kia vẫn còn hiệu lực (nếu hệ thống không có cơ chế Blacklist phức tạp).