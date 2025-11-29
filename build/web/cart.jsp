<%@ page import="java.util.*, Model.Product, Model.ProductDAO, Model.ProductDetailDAO, Model.ProductDetail" %>
<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="include/header.jsp" %>
<link rel="stylesheet" href="<%= request.getContextPath() %>/css/style.css?v=10">

<div style="padding:20px; max-width:1100px; margin:0 auto;">
  <h2 class="title">Giỏ hàng của bạn</h2>

  <%
    // Lấy giỏ hàng từ Session (kiểu cũ của em)
    @SuppressWarnings("unchecked")
    Map<Integer, Integer> cart = (Map<Integer, Integer>) session.getAttribute("cart");

    if (cart == null || cart.isEmpty()) {
  %>
    <div style="text-align:center; padding:80px; background:#f9f9f9; border-radius:12px;">
      <h3>Giỏ hàng trống!</h3>
      <a href="index.jsp" style="color:#1976d2; font-size:18px;">← Tiếp tục mua sắm</a>
    </div>
  <%
    } else {
      ProductDAO productDAO = new ProductDAO();
      ProductDetailDAO detailDAO = new ProductDetailDAO();
      double total = 0;
  %>

  <form id="cartForm" action="<%= request.getContextPath() %>/cart" method="post">
    <input type="hidden" name="action" value="update"/>
    <table class="cart-table" style="width:100%; border-collapse:collapse;">
      <thead>
        <tr style="background:#f1f1f1;">
          <th>Ảnh</th>
          <th>Sản phẩm</th>
          <th>Biến thể</th>
          <th>Giá</th>
          <th>Số lượng</th>
          <th>Thành tiền</th>
          <th>Hành động</th>
        </tr>
      </thead>
      <tbody>
        <%
          // === FIX LỖI JAVA 8 LAMBDA – DÙNG ITERATOR THAY THẾ ===
          Iterator<Map.Entry<Integer, Integer>> iterator = cart.entrySet().iterator();
          while (iterator.hasNext()) {
            Map.Entry<Integer, Integer> entry = iterator.next();
            if (entry.getValue() <= 0) {
              iterator.remove();
            }
          }
          // =====================================================

          for (Map.Entry<Integer, Integer> entry : cart.entrySet()) {
            int maChiTiet = entry.getKey();
            int qty = entry.getValue();

            ProductDetail detail = detailDAO.getProductDetailByMaChiTiet(maChiTiet);
            if (detail == null) continue;

            Product p = productDAO.getProductById(detail.getMaSanPham());
            if (p == null) continue;

            double lineTotal = p.getGia() * qty;
            total += lineTotal;

            int maxQty = detail.getSoLuong();
            if (qty > maxQty) qty = maxQty; // tự động giảm về tồn kho
        %>
        <tr>
          <td><img src="images/<%= p.getAnh() %>" width="80" height="80" style="object-fit:cover; border-radius:8px;"></td>
          <td><strong><%= p.getTenSanPham() %></strong></td>
          <td style="color:#1976d2; font-weight:bold;">
            <%= detail.getMauSac() %> - <%= detail.getSize() %>
          </td>
          <td><%= String.format("%,.0f", p.getGia()) %> ₫</td>

          <!-- SỐ LƯỢNG + TỰ ĐỘNG XÓA KHI = 0 -->
          <td style="text-align:center;">
            <input type="number"
                   name="qty_<%= maChiTiet %>"
                   value="<%= qty %>"
                   min="0"
                   max="<%= maxQty %>"
                   style="width:70px; padding:8px; text-align:center; border:1px solid #ddd; border-radius:6px;"
                   onchange="if(this.value==0){if(confirm('Xóa sản phẩm này khỏi giỏ hàng?')) this.form.submit(); else this.value=<%= qty %>;}"
                   <%= qty > maxQty ? "style='border:2px solid red;'" : "" %> />
            <% if (qty > maxQty) { %>
              <br><small style="color:red; font-weight:bold;">Chỉ còn <%= maxQty %> sản phẩm</small>
            <% } %>
          </td>

          <td><strong style="color:#d32f2f;"><%= String.format("%,.0f", lineTotal) %> ₫</strong></td>

          <!-- NÚT XÓA RIÊNG -->
          <td>
            <a href="<%= request.getContextPath() %>/cart?action=remove&maChiTiet=<%= maChiTiet %>"
               onclick="return confirm('Xóa sản phẩm này khỏi giỏ hàng?')"
               style="color:red; text-decoration:none; font-weight:bold;">
              Xóa
            </a>
          </td>
        </tr>
        <% } %>
      </tbody>
    </table>

    <!-- TỔNG TIỀN -->
    <div style="margin:30px 0; text-align:right; font-size:24px; color:#d32f2f;">
      <strong>Tổng cộng: <%= String.format("%,.0f", total) %> ₫</strong>
    </div>

    <!-- NÚT HÀNH ĐỘNG -->
    <div style="text-align:center;">
      <button type="submit"
              style="padding:14px 40px; background:#1976d2; color:white; border:none; border-radius:8px; font-size:18px; cursor:pointer; margin:0 10px;">
        Cập nhật giỏ hàng
      </button>
      <a href="checkout.jsp"
         style="padding:14px 40px; background:#d32f2f; color:white; text-decoration:none; border-radius:8px; font-size:18px; display:inline-block;">
        Thanh toán ngay
      </a>
    </div>

    <div style="text-align:center; margin-top:30px;">
      <a href="index.jsp" style="color:#666;">← Tiếp tục mua sắm</a>
    </div>
  </form>

  <% } %>
</div>

<!-- SCRIPT TỰ ĐỘNG XÓA KHI NHẬP 0 -->
<script>
  // Nếu người dùng nhập 0 → confirm xóa → submit luôn
  document.querySelectorAll('input[type=number]').forEach(input => {
    input.addEventListener('change', function() {
      if (this.value == '0') {
        if (confirm('Xóa sản phẩm này khỏi giỏ hàng?')) {
          this.closest('form').submit();
        } else {
          this.value = this.defaultValue; // khôi phục lại giá trị cũ
        }
      }
    });
  });
</script>

<%@ include file="include/footer.jsp" %>