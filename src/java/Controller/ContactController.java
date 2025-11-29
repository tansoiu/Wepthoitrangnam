package Controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import Model.EmailUtility;

import jakarta.mail.MessagingException;
import java.io.IOException;

@WebServlet("/contact")
public class ContactController extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");

        String name = request.getParameter("name");
        String email = request.getParameter("email");
        String phone = request.getParameter("phone");
        String subject = request.getParameter("subject");
        String message = request.getParameter("message");

        String adminEmail = "admin@yourcompany.com"; // Email nhận thông báo
        String msg = "";

        try {
            // 1. Gửi mail thông báo cho ADMIN
            String adminBody = """
                <h3>Có liên hệ mới từ website</h3>
                <p><strong>Họ tên:</strong> %s</p>
                <p><strong>Email:</strong> %s</p>
                <p><strong>Số điện thoại:</strong> %s</p>
                <p><strong>Chủ đề:</strong> %s</p>
                <p><strong>Tin nhắn:</strong></p>
                <blockquote>%s</blockquote>
                """.formatted(name, email, phone, subject != null ? subject : "Không có", message);

            EmailUtility.sendEmail(adminEmail, "Liên hệ mới: " + name, adminBody);

            // 2. Gửi mail cảm ơn tự động cho KHÁCH HÀNG
            String customerBody = """
                <h2>Xin chào %s,</h2>
                <p>Cảm ơn bạn đã liên hệ với chúng tôi!</p>
                <p>Chúng tôi đã nhận được thông tin của bạn và sẽ phản hồi trong vòng <strong>24h</strong>.</p>
                <hr>
                <p><em>Nội dung bạn đã gửi:</em></p>
                <blockquote>%s</blockquote>
                <br>
                <p>Trân trọng,<br><strong>Đội ngũ hỗ trợ</strong></p>
                """.formatted(name, message);

            EmailUtility.sendEmail(email, "Chúng tôi đã nhận được tin nhắn của bạn ✅", customerBody);

            msg = "<div style='color:green; text-align:center;'>Gửi thành công! Chúng tôi sẽ phản hồi bạn sớm nhất. ❤️</div>";

        } catch (MessagingException e) {
            e.printStackTrace();
            msg = "<div style='color:red; text-align:center;'>Có lỗi xảy ra, vui lòng thử lại sau!</div>";
        }

        request.setAttribute("msg", msg);
        request.getRequestDispatcher("/contact.jsp").forward(request, response);
    }
}