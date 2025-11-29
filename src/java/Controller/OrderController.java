package Controller;

import Model.*;
import jakarta.mail.*;
import jakarta.mail.internet.*;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.*;
import java.util.*;

@WebServlet("/order")
public class OrderController extends HttpServlet {
    private final ProductDetailDAO detailDAO = new ProductDetailDAO();

    @SuppressWarnings("unchecked")
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        System.out.println(">>> ORDER SERVLET ĐƯỢC GỌI LÚC: " + new java.util.Date());

        HttpSession session = req.getSession();
        User user = (User) session.getAttribute("user");
        if (user == null) {
            resp.sendRedirect("login.jsp");
            return;
        }

        Map<Integer, Integer> cart = (Map<Integer, Integer>) session.getAttribute("cart");
        if (cart == null || cart.isEmpty()) {
            resp.sendRedirect("cart.jsp");
            return;
        }

        String hoTen = req.getParameter("hoTen");
        String sdt = req.getParameter("sdt");
        String diaChi = req.getParameter("diaChi");
        String ghiChu = req.getParameter("ghiChu");
        String email = req.getParameter("email");
        if (ghiChu == null) ghiChu = "";
        if (email == null || email.trim().isEmpty()) {
            email = (user.getEmail() != null) ? user.getEmail().trim() : "";
        }
        if (email.isEmpty()) {
            session.setAttribute("errorMsg", "Vui lòng nhập email nhận hóa đơn!");
            resp.sendRedirect("checkout.jsp");
            return;
        }

        Connection con = null;
        int maDonHang = 0;
        try {
            con = DBConnection.getConnection();
            con.setAutoCommit(false);

            double tongTien = 0;
            ProductDAO pDAO = new ProductDAO();
            for (Map.Entry<Integer, Integer> e : cart.entrySet()) {
                ProductDetail d = detailDAO.getProductDetailByMaChiTiet(e.getKey());
                if (d != null) {
                Product p = pDAO.getProductById(d.getMaSanPham());
                if (p != null) tongTien += p.getGia() * e.getValue();
                }
            }

            String sqlDH = "INSERT INTO DonHang (MaTaiKhoan, HoTenNhan, SdtNhan, DiaChiNhan, GhiChu, TongTien, EmailNhan, NgayDat, TrangThai) " +
                           "VALUES (?, ?, ?, ?, ?, ?, ?, GETDATE(), N'Chờ xác nhận')";
            PreparedStatement psDH = con.prepareStatement(sqlDH, PreparedStatement.RETURN_GENERATED_KEYS);
            psDH.setInt(1, user.getMaTaiKhoan());
            psDH.setString(2, hoTen);
            psDH.setString(3, sdt);
            psDH.setString(4, diaChi);
            psDH.setString(5, ghiChu);
            psDH.setDouble(6, tongTien);
            psDH.setString(7, email);
            psDH.executeUpdate();

            ResultSet rs = psDH.getGeneratedKeys();
            if (rs.next()) maDonHang = rs.getInt(1);

            String sqlCT = "INSERT INTO ChiTietDonHang (MaDonHang, MaChiTiet, SoLuong, DonGia) VALUES (?, ?, ?, ?)";
            String sqlTruKho = "UPDATE ChiTietSanPham SET SoLuong = SoLuong - ? WHERE MaChiTiet = ? AND SoLuong >= ?";
            PreparedStatement psCT = con.prepareStatement(sqlCT);
            PreparedStatement psKho = con.prepareStatement(sqlTruKho);

            for (Map.Entry<Integer, Integer> e : cart.entrySet()) {
                int maChiTiet = e.getKey();
                int slDat = e.getValue();
                ProductDetail detail = detailDAO.getProductDetailByMaChiTiet(maChiTiet);
                if (detail == null) {
                    con.rollback();
                    session.setAttribute("errorMsg", "Lỗi: Sản phẩm không tồn tại!");
                    resp.sendRedirect("checkout.jsp");
                    return;
                }
                Product p = pDAO.getProductById(detail.getMaSanPham());
                String tenSP = p != null ? p.getTenSanPham() : "Không xác định";

                if (detail.getSoLuong() < slDat) {
                    con.rollback();
                    session.setAttribute("errorMsg",
                        "Sản phẩm <strong>" + tenSP + " (" + detail.getMauSac() + " - Size " + detail.getSize() +
                        ")</strong> chỉ còn <strong>" + detail.getSoLuong() + "</strong> sản phẩm!");
                    resp.sendRedirect("checkout.jsp");
                    return;
                }

                double donGia = p != null ? p.getGia() : 0;
                psCT.setInt(1, maDonHang);
                psCT.setInt(2, maChiTiet);
                psCT.setInt(3, slDat);
                psCT.setDouble(4, donGia);
                psCT.addBatch();

                psKho.setInt(1, slDat);
                psKho.setInt(2, maChiTiet);
                psKho.setInt(3, slDat);
                psKho.addBatch();
            }
            psCT.executeBatch();
            psKho.executeBatch();
            con.commit();

            sendOrderConfirmationEmail(email, hoTen, maDonHang, tongTien, cart, pDAO, detailDAO);
            // XÓA GIỎ HÀNG
            cart.clear();
            session.removeAttribute("cart");
            new CartDAO().clearCart(user.getMaTaiKhoan());

            session.setAttribute("successMsg",
                "Đặt hàng thành công! Mã đơn hàng: <strong>#" + maDonHang + "</strong><br>" +
                "Tổng tiền: <strong>" + String.format("%,.0f ₫", tongTien) + "</strong><br>" +
                "Email xác nhận đã gửi đến: <strong>" + email + "</strong>");
            resp.sendRedirect("order_success.jsp");

        } catch (Exception e) {
            e.printStackTrace();
            try { if (con != null) con.rollback(); } catch (Exception ignored) {}
            session.setAttribute("errorMsg", "Đặt hàng thất bại. Vui lòng thử lại!");
            resp.sendRedirect("checkout.jsp");
        } finally {
            try { if (con != null) con.close(); } catch (Exception ignored) {}
        }
    }

    // HÀM GỬI EMAIL HOÀN HẢO – CHẠY NGON VỚI jakarta.mail-2.0.1 MÀ KHÔNG CẦN ANGUS-ACTIVATION
    private void sendOrderConfirmationEmail(String toEmail, String hoTen, int maDonHang, double tongTien,
                                            Map<Integer, Integer> cart, ProductDAO pDAO, ProductDetailDAO detailDAO) {
        final String fromEmail = "garenaviolet2@gmail.com";
        final String appPassword = "phft weov bywo ytem"; // App Password của em

        Properties props = new Properties();
        props.put("mail.smtp.host", "smtp.gmail.com");
        props.put("mail.smtp.port", "587");
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");

        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(fromEmail, appPassword);
            }
        });

        try {
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(fromEmail));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(toEmail));
            message.setSubject("TechMenSwear - Xác nhận đơn hàng #" + String.format("%05d", maDonHang));

            StringBuilder body = new StringBuilder();
            body.append("<div style='font-family:Arial;max-width:650px;margin:auto;padding:30px;background:#fff;border:1px solid #ddd;border-radius:12px'>")
                .append("<h2 style='color:#d32f2f;text-align:center'>ĐẶT HÀNG THÀNH CÔNG!</h2>")
                .append("<p>Xin chào <strong>").append(hoTen).append("</strong>,</p>")
                .append("<h3 style='background:#d32f2f;color:white;padding:15px;text-align:center;border-radius:8px'>MÃ ĐƠN HÀNG: #DH")
                .append(String.format("%05d", maDonHang)).append("</h3>")
                .append("<table width='100%' cellpadding='12' cellspacing='0' style='border-collapse:collapse;margin:20px 0'>")
                .append("<tr style='background:#f5f5f5'><th>Sản phẩm</th><th>Biến thể</th><th>SL</th><th>Giá</th><th>Thành tiền</th></tr>");

            for (Map.Entry<Integer, Integer> e : cart.entrySet()) {
                ProductDetail d = detailDAO.getProductDetailByMaChiTiet(e.getKey());
                if (d == null) continue;
                Product p = pDAO.getProductById(d.getMaSanPham());
                if (p == null) continue;
                double tt = p.getGia() * e.getValue();
                body.append("<tr>")
                    .append("<td><strong>").append(p.getTenSanPham()).append("</strong></td>")
                    .append("<td align='center'>").append(d.getMauSac()).append(" - ").append(d.getSize()).append("</td>")
                    .append("<td align='center'>").append(e.getValue()).append("</td>")
                    .append("<td align='right'>").append(String.format("%,.0f", p.getGia())).append(" ₫</td>")
                    .append("<td align='right'><strong>").append(String.format("%,.0f", tt)).append(" ₫</strong></td>")
                    .append("</tr>");
            }
            body.append("<tr style='background:#fff3e0;font-size:18px'>")
                .append("<td colspan='4' align='right'><strong>TỔNG TIỀN</strong></td>")
                .append("<td align='right'><strong style='color:#d32f2f'>").append(String.format("%,.0f", tongTien)).append(" ₫</strong></td>")
                .append("</tr></table>")
                .append("<p style='margin-top:30px'>Chúng tôi sẽ liên hệ xác nhận trong 5-10 phút.<br>")
                .append("Cảm ơn bạn đã tin tưởng <strong>TechMenSwear</strong>!</p>")
                .append("<hr><small>TechMenSwear – Thời trang nam cao cấp</small></div>");

            message.setContent(body.toString(), "text/html; charset=UTF-8");
            Transport.send(message);
            System.out.println("EMAIL GỬI THÀNH CÔNG ĐẾN: " + toEmail);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}