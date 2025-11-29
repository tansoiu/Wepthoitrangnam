<%@ page contentType="text/html; charset=UTF-8" %>
<%@ include file="include/header.jsp" %>
<link rel="stylesheet" href="<%= request.getContextPath() %>/css/style.css">

<div class="full-width-contact-hero">
    
    <div class="contact-form-overlay">
        <h2>Bạn cần hỗ trợ?</h2>
        <p class="contact-desc">
            Chúng tôi rất hân hạnh được hỗ trợ bạn.
            Hãy để lại thông tin, đội ngũ sẽ phản hồi sớm nhất.
        </p>

        <form class="contact-form" action="contact" method="post">
            <input type="text" name="name" placeholder="Họ tên*" required>
            <input type="email" name="email" placeholder="Email*" required>
            <input type="text" name="phone" placeholder="Số điện thoại">
            <input type="text" name="subject" placeholder="Chủ đề">
            <textarea name="message" rows="5" placeholder="Tin nhắn*" required></textarea>

            <button type="submit">Gửi</button>

            <div class="contact-msg">
                <%= request.getAttribute("msg") != null ? request.getAttribute("msg") : "" %>
            </div>
        </form>
    </div>
</div>

<%@ include file="include/footer.jsp" %>