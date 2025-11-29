<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Đặt hàng thành công - TechMenSwear</title>
    <style>
        * { margin: 0; padding: 0; box-sizing: border-box; }
        body {
            font-family: 'Segoe UI', Arial, sans-serif;
            background: linear-gradient(135deg, #e3f2fd 0%, #bbdefb 100%);
            min-height: 100vh;
            display: flex;
            align-items: center;
            justify-content: center;
            padding: 20px;
        }
        .card {
            background: white;
            width: 100%;
            max-width: 900px;           /* rộng ngang đẹp */
            border-radius: 20px;
            overflow: hidden;
            box-shadow: 0 15px 45px rgba(33, 150, 243, 0.2);
            display: flex;
            flex-direction: row;
            flex-wrap: wrap;
        }
        .left {
            background: linear-gradient(135deg, #1976d2, #42a5f5);
            color: white;
            padding: 60px 50px;
            flex: 1;
            min-width: 300px;
            text-align: center;
        }
        .left .icon {
            font-size: 100px;
            margin-bottom: 20px;
        }
        .left h1 {
            font-size: 40px;
            margin: 15px 0;
            font-weight: bold;
        }
        .right {
            padding: 60px 50px;
            flex: 1.3;
            min-width: 350px;
            display: flex;
            flex-direction: column;
            justify-content: center;
        }
        .order-code {
            background: #1976d2;
            color: white;
            display: inline-block;
            padding: 14px 40px;
            border-radius: 50px;
            font-size: 32px;
            font-weight: bold;
            letter-spacing: 3px;
            margin: 20px 0;
        }
        .info {
            background: #e3f2fd;
            padding: 25px;
            border-radius: 12px;
            margin: 20px 0;
            font-size: 17px;
            line-height: 1.8;
            color: #1565c0;
        }
        .info strong { color: #1976d2; }
        .btn {
            display: inline-block;
            background: #1976d2;
            color: white;
            padding: 14px 40px;
            border-radius: 50px;
            text-decoration: none;
            font-size: 18px;
            font-weight: bold;
            margin: 15px 8px;
            transition: 0.3s;
        }
        .btn:hover {
            background: #1565c0;
            transform: translateY(-3px);
        }
        .link {
            color: #1976d2;
            text-decoration: none;
            font-weight: bold;
            margin-top: 10px;
            display: inline-block;
        }
        @media (max-width: 768px) {
            .card { flex-direction: column; }
            .left, .right { padding: 40px 30px; }
            .left h1 { font-size: 32px; }
            .order-code { font-size: 26px; }
        }
    </style>
</head>
<body>

    <div class="card">
        <!-- Bên trái: Icon + tiêu đề -->
        <div class="left">
            <div class="icon">Checkmark</div>
            <h1>THÀNH CÔNG!</h1>
            <p style="font-size:18px; opacity:0.9;">Đơn hàng đã được ghi nhận</p>
        </div>

        <!-- Bên phải: Thông tin chi tiết -->
        <div class="right">
            <p style="font-size:20px; color:#1976d2; margin-bottom:10px;">
                Xin chào <strong style="color:#0d47a1;">
                    ${sessionScope.user.hoTen != null ? sessionScope.user.hoTen : 'Khách hàng'}
                </strong>!
            </p>

            <div class="order-code">
                #DH<%= String.format("%05d", session.getAttribute("maDonHang") != null ? session.getAttribute("maDonHang") : 0) %>
            </div>

            <div class="info">
                <p>Checkmark Email xác nhận đã được gửi đến:</p>
                <strong style="font-size:19px;">
                    ${sessionScope.user.email != null ? sessionScope.user.email : 'email của bạn'}
                </strong>
                <br><br>
                <p>Checkmark Chúng tôi sẽ gọi xác nhận trong <strong>5-10 phút</strong></p>
                <p>Checkmark Cảm ơn bạn đã tin tưởng TechMenSwear!</p>
            </div>

            <div style="text-align:center;">
                <a href="product?action=list" class="btn">Checkmark Tiếp tục mua sắm</a>
                <br>
                <a href="order?action=myorders" class="link">Checkmark Xem đơn hàng của tôi</a>
            </div>
        </div>
    </div>

</body>
</html>