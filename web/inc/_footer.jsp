<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>

<footer>
    <div class="container py-5">
        <div class="row g-4">
            <div class="col-lg-4">
                <h5 class="text-white fw-bold mb-3">
                    <i class="fa-solid fa-leaf text-warning me-2"></i>Plants_shop Garden
                </h5>
                <p class="small opacity-75">
                    Hệ thống cung cấp cây cảnh nội thất, cây phong thủy và giải pháp chăm sóc cây xanh chuẩn khoa học. 
                    Mỗi chậu cây đều đi kèm hồ sơ sinh trưởng và hướng dẫn chăm sóc trọn đời.
                </p>
            </div>
            <div class="col-lg-4">
                <h6 class="text-white fw-bold mb-3">Góc Chăm Sóc & Hỗ Trợ</h6>
                <ul class="list-unstyled small opacity-75">
                    <li class="mb-2"><i class="fa-solid fa-check me-2 text-warning"></i>Tra cứu nguyên nhân cây vàng lá, úng rễ</li>
                    <li class="mb-2"><i class="fa-solid fa-check me-2 text-warning"></i>Chính sách đổi trả cây trong 14 ngày</li>
                    <li class="mb-2"><i class="fa-solid fa-check me-2 text-warning"></i>Giao cây hỏa tốc 2H nội thành</li>
                </ul>
            </div>
            <div class="col-lg-4">
                <h6 class="text-white fw-bold mb-3">Kết Nối Với Nghệ Nhân</h6>
                <p class="small opacity-75 mb-1"><i class="fa-solid fa-location-dot me-2"></i>15 Lương Văn Can, TP. Huế</p>
                <p class="small opacity-75 mb-1"><i class="fa-solid fa-phone me-2"></i>Tư vấn miễn phí: 1800 6868</p>
                <p class="small opacity-75"><i class="fa-solid fa-envelope me-2"></i>hotro@plantsshop.vn</p>
            </div>
        </div>
        <hr class="border-light opacity-25 my-4">
        <div class="text-center small opacity-75">
            &copy; 2026 Plants_shop. Phát triển theo mô hình Java Web MVC.
        </div>
    </div>
</footer>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.2/dist/js/bootstrap.bundle.min.js"></script>
<script src="${pageContext.request.contextPath}/assets/js/main.js"></script>

<%-- ================= CHATBOT TƯ VẤN CÂY CẢNH (giao diện: assets/css/chatbot.css + assets/js/chatbot.js) ================= --%>
<div id="plantsChat" data-ctx="${pageContext.request.contextPath}">
    <button type="button" class="chatbot-toggler" id="chatbotToggleBtn"
            aria-label="Mở trợ lý tư vấn cây cảnh" aria-controls="chatbotWindow" aria-expanded="false"
            title="Tư vấn chọn cây cùng trợ lý AI">
        <i class="fa-solid fa-robot" aria-hidden="true"></i>
    </button>

    <section class="chatbot-window" id="chatbotWindow" role="dialog" aria-label="Trợ lý Nghệ nhân AI">
        <div class="chatbot-header">
            <div class="d-flex align-items-center gap-2">
                <div class="chatbot-avatar"><i class="fa-solid fa-seedling" aria-hidden="true"></i></div>
                <div>
                    <div class="chatbot-title">Trợ Lý Nghệ Nhân AI</div>
                    <div class="chatbot-status">&bull; Trực tuyến 24/7</div>
                </div>
            </div>
            <div class="chatbot-actions">
                <button type="button" class="chatbot-icon-btn" id="chatbotClearBtn" aria-label="Xóa cuộc trò chuyện" title="Xóa cuộc trò chuyện">
                    <i class="fa-solid fa-trash-can" aria-hidden="true"></i>
                </button>
                <button type="button" class="chatbot-icon-btn" id="chatbotCloseBtn" aria-label="Đóng khung chat" title="Đóng">
                    <i class="fa-solid fa-xmark" aria-hidden="true"></i>
                </button>
            </div>
        </div>

        <div class="chatbot-messages" id="chatbotMessages" role="log" aria-live="polite"></div>

        <div class="chatbot-chips">
            <button type="button" class="chatbot-chip" data-chat-q="Cây để bàn ít nắng">Cây để bàn</button>
            <button type="button" class="chatbot-chip" data-chat-q="Cây bị vàng lá phải làm sao?">Trị vàng lá</button>
            <button type="button" class="chatbot-chip" data-chat-q="Cây phong thủy tài lộc">Phong thủy</button>
            <button type="button" class="chatbot-chip" data-chat-q="Chính sách giao hàng và đổi trả">Giao hàng &amp; đổi trả</button>
        </div>

        <form class="chatbot-form" id="chatbotForm" autocomplete="off">
            <input type="text" id="chatbotInput" class="chatbot-input" maxlength="500"
                   placeholder="Nhập câu hỏi về cây cảnh..." aria-label="Câu hỏi của bạn" required>
            <button type="submit" class="chatbot-send" id="chatbotSend" aria-label="Gửi câu hỏi">
                <i class="fa-solid fa-paper-plane" aria-hidden="true"></i>
            </button>
        </form>
    </section>
</div>
<script src="${pageContext.request.contextPath}/assets/js/chatbot.js" defer></script>

<script>
    // 1. Lưu vị trí cuộn hiện tại mỗi khi người dùng bấm vào link hoặc gửi form
    window.addEventListener("beforeunload", function () {
        sessionStorage.setItem("scrollPos_" + window.location.pathname, window.scrollY);
    });

    // 2. Khôi phục đúng vị trí màn hình ngay khi trang tải lại xong
    document.addEventListener("DOMContentLoaded", function () {
        const savedPos = sessionStorage.getItem("scrollPos_" + window.location.pathname);
        if (savedPos !== null) {
            window.scrollTo({
                top: parseInt(savedPos, 10),
                behavior: "instant" // Nhảy tức thì về đúng chỗ cũ, không tạo cảm giác bị trượt
            });
            sessionStorage.removeItem("scrollPos_" + window.location.pathname);
        }
    });
</script>

</body>
</html>