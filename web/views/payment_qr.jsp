<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>

<jsp:include page="/inc/_header.jsp"/>

<%-- Cấu hình thông tin tài khoản nhận tiền của Shop (Có thể thay bằng STK thật của bạn để test) --%>
<c:set var="bankId" value="MB"/>
<c:set var="accountNo" value="0987654321"/>
<c:set var="accountName" value="PLANTS SHOP GARDEN"/>
<fmt:formatNumber value="${order.totalAmount}" pattern="0" var="rawAmount"/>
<c:set var="transferContent" value="PLANTS${order.id}"/>

<%-- Link API VietQR tự động sinh mã QR kèm sẵn số tiền và nội dung --%>
<c:set var="qrUrl" value="https://img.vietqr.io/image/${bankId}-${accountNo}-compact2.png?amount=${rawAmount}&addInfo=${transferContent}&accountName=${accountName}"/>

<div class="container my-5">
    <div class="row justify-content-center">
        <div class="col-lg-8">
            <div class="card border-0 shadow-sm rounded-4 overflow-hidden">
                <!-- Thanh tiêu đề cổng thanh toán -->
                <div class="p-3 text-white d-flex justify-content-between align-items-center"
                     style="background: linear-gradient(135deg, #1B4332, #2D6A4F);">
                    <div class="fw-bold">
                        <i class="fa-solid fa-qrcode me-2"></i>CỔNG THANH TOÁN TRỰC TUYẾN VIETQR
                    </div>
                    <div class="badge bg-warning text-dark px-3 py-2 rounded-pill">
                        Hết hạn sau: <span id="countdownTimer" class="fw-bold">15:00</span>
                    </div>
                </div>

                <div class="card-body p-4 p-md-5">
                    <div class="row g-4 align-items-center">
                        <!-- Cột trái: Mã QR quét tự động -->
                        <div class="col-md-5 text-center border-end-md">
                            <div class="p-3 bg-light rounded-4 border d-inline-block mb-2">
                                <img src="${qrUrl}" alt="Mã QR Thanh Toán" class="img-fluid rounded-3" style="max-width: 230px;">
                            </div>
                            <div class="small text-muted">
                                Mở App Ngân hàng bất kỳ để quét mã<br>
                                <span class="text-success fw-semibold">Tự động điền số tiền & nội dung</span>
                            </div>
                        </div>

                        <!-- Cột phải: Thông tin chuyển khoản & Nút xác nhận -->
                        <div class="col-md-7">
                            <h5 class="fw-bold text-success mb-3">Đơn hàng #${order.id}</h5>

                            <div class="bg-light p-3 rounded-3 mb-3 small">
                                <div class="d-flex justify-content-between mb-2 pb-2 border-bottom">
                                    <span class="text-muted">Ngân hàng:</span>
                                    <span class="fw-bold">MB Bank (Quân Đội)</span>
                                </div>
                                <div class="d-flex justify-content-between align-items-center mb-2 pb-2 border-bottom">
                                    <span class="text-muted">Số tài khoản:</span>
                                    <div>
                                        <span class="fw-bold text-dark me-1" id="stkText">${accountNo}</span>
                                        <button type="button" class="btn btn-sm btn-outline-secondary py-0 px-2"
                                                onclick="copyText('stkText', this)">Copy</button>
                                    </div>
                                </div>
                                <div class="d-flex justify-content-between mb-2 pb-2 border-bottom">
                                    <span class="text-muted">Chủ tài khoản:</span>
                                    <span class="fw-bold">${accountName}</span>
                                </div>
                                <div class="d-flex justify-content-between mb-2 pb-2 border-bottom">
                                    <span class="text-muted">Số tiền cần thanh toán:</span>
                                    <span class="fw-bold text-danger fs-6">
                                        <fmt:formatNumber value="${order.totalAmount}" type="number" groupingUsed="true"/>đ
                                    </span>
                                </div>
                                <div class="d-flex justify-content-between align-items-center">
                                    <span class="text-muted">Nội dung chuyển khoản:</span>
                                    <div>
                                        <span class="badge bg-success-subtle text-success fs-6 me-1" id="contentText">${transferContent}</span>
                                        <button type="button" class="btn btn-sm btn-outline-secondary py-0 px-2"
                                                onclick="copyText('contentText', this)">Copy</button>
                                    </div>
                                </div>
                            </div>

                            <!-- Form xác nhận hoàn tất thanh toán -->
                            <form action="${pageContext.request.contextPath}/payment-qr" method="post">
                                <input type="hidden" name="orderId" value="${order.id}">
                                <button type="submit" class="btn btn-success w-100 py-2 rounded-pill fw-bold mb-2">
                                    <i class="fa-solid fa-circle-check me-1"></i> Tôi đã chuyển khoản xong
                                </button>
                            </form>

                            <a href="${pageContext.request.contextPath}/orders"
                               class="btn btn-outline-secondary w-100 py-2 rounded-pill small">
                                Thanh toán sau (Xem lịch sử đơn hàng)
                            </a>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>
</div>

<script>
    // Hàm sao chép nhanh Số tài khoản / Nội dung chuyển khoản
    function copyText(elementId, btn) {
        const text = document.getElementById(elementId).innerText;
        navigator.clipboard.writeText(text);
        const oldText = btn.innerText;
        btn.innerText = "Đã chép!";
        btn.classList.replace("btn-outline-secondary", "btn-success");
        setTimeout(() => {
            btn.innerText = oldText;
            btn.classList.replace("btn-success", "btn-outline-secondary");
        }, 1500);
    }

    // Đồng hồ đếm ngược 15 phút giữ đơn
    let timeLeft = 15 * 60;
    const timerEl = document.getElementById("countdownTimer");
    const countdown = setInterval(() => {
        const minutes = Math.floor(timeLeft / 60);
        const seconds = timeLeft % 60;
        
        const mStr = String(minutes).padStart(2, '0');
        const sStr = String(seconds).padStart(2, '0');
        timerEl.innerText = mStr + ":" + sStr;

        if (timeLeft <= 0) {
            clearInterval(countdown);
            timerEl.innerText = "Hết hạn";
        }
        timeLeft--;
    }, 1000);
</script>

<jsp:include page="/inc/_footer.jsp"/>