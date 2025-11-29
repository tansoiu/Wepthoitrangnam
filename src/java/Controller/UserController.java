package Controller;

import Model.User;
import Model.UserDAO;
import Model.CartDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Map;

@WebServlet("/user")
public class UserController extends HttpServlet {
    private UserDAO dao = new UserDAO();
    private CartDAO cartDAO = new CartDAO();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        req.setCharacterEncoding("UTF-8");
        resp.setCharacterEncoding("UTF-8");
        String action = req.getParameter("action");

        // ==================== ĐĂNG KÝ ====================
        if ("register".equals(action)) {
            String username = req.getParameter("username");
            String fullname = req.getParameter("fullname");
            String email = req.getParameter("email");
            String phone = req.getParameter("phone");
            String address = req.getParameter("address");
            String password = req.getParameter("password");
            String repassword = req.getParameter("repassword");

            // Validation cơ bản
            if (username == null || username.isEmpty() ||
                password == null || password.isEmpty() ||
                !password.equals(repassword)) {

                req.setAttribute("msg", "❌ Dữ liệu không hợp lệ hoặc mật khẩu không khớp!");
                req.getRequestDispatcher("register.jsp").forward(req, resp);
                return;
            }

            // Kiểm tra trùng tên đăng nhập
            if (dao.existsUsername(username)) {
                req.setAttribute("msg", "❌ Tên đăng nhập đã tồn tại!");
                req.getRequestDispatcher("register.jsp").forward(req, resp);
                return;
            }

            // Tạo đối tượng User
            User u = new User();
            u.setTenDangNhap(username);
            u.setMatKhau(password);
            u.setHoTen(fullname);
            u.setEmail(email);
            u.setSoDienThoai(phone);
            u.setDiaChi(address);
            u.setQuyen("user"); // mặc định quyền user

            boolean ok = dao.register(u);
            if (ok) {
                req.setAttribute("msg", " Đăng ký thành công! Vui lòng đăng nhập.");
                req.getRequestDispatcher("login.jsp").forward(req, resp);
            } else {
                req.setAttribute("msg", " Lỗi khi đăng ký!");
                req.getRequestDispatcher("register.jsp").forward(req, resp);
            }

        // ==================== ĐĂNG NHẬP ====================
                } else if ("login".equals(action)) {
            String username = req.getParameter("username");
            String password = req.getParameter("password");
            User u = dao.login(username, password);
            if (u != null) {
                HttpSession session = req.getSession();
                session.setAttribute("user", u);
                
                // BƯỚC 1: LẤY GIỎ HÀNG CỦA KHÁCH TRONG SESSION (nếu có)
                Map<Integer, Integer> guestCart = (Map<Integer, Integer>) session.getAttribute("cart");
                
                // BƯỚC 2: LẤY GIỎ HÀNG TRONG DB CỦA USER
                Map<Integer, Integer> dbCart = cartDAO.loadCart(u.getMaTaiKhoan());
                
                // BƯỚC 3: GỘP 2 GIỎ HÀNG (khách + DB) → ưu tiên số lượng cao hơn
                Map<Integer, Integer> mergedCart = cartDAO.mergeCarts(guestCart, dbCart);
                
                // BƯỚC 4: LƯU LẠI VÀO SESSION VÀ DB
                session.setAttribute("cart", mergedCart);
                cartDAO.saveCart(u.getMaTaiKhoan(), mergedCart); // lưu vào DB luôn
                
                resp.sendRedirect("product?action=list");
            } else {
                req.setAttribute("msg", "Sai tên đăng nhập hoặc mật khẩu!");
                req.getRequestDispatcher("login.jsp").forward(req, resp);
            }
        }
    }

    // ==================== ĐĂNG XUẤT ====================
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        resp.setCharacterEncoding("UTF-8");
        
        String action = req.getParameter("action");
        if ("logout".equals(action)) {
            HttpSession session = req.getSession();
            
            // BƯỚC 1: LẤY GIỎ HÀNG HIỆN TẠI TRONG SESSION (của user đang đăng nhập)
            Map<Integer, Integer> currentCart = (Map<Integer, Integer>) session.getAttribute("cart");
            
            // BƯỚC 2: XÓA THÔNG TIN ĐĂNG NHẬP (NHƯNG KHÔNG XÓA SESSION)
            session.removeAttribute("user");
            // session.removeAttribute("role"); // nếu có
            
            // BƯỚC 3: GIỮ LẠI GIỎ HÀNG TRONG SESSION (để khách vẫn dùng được)
            if (currentCart != null && !currentCart.isEmpty()) {
                session.setAttribute("cart", currentCart);
            }
            
            // BƯỚC 4: XÓA GIỎ HÀNG TRONG DB CỦA USER (vì giờ là khách, không cần lưu trong DB nữa)
            // → Không cần làm gì, vì khi đăng nhập lại mới load từ DB và gộp
            
            resp.sendRedirect("product?action=list");
        }
    }
}
