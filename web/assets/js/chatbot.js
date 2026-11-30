/*
 * Chatbot tư vấn cây cảnh – phần giao diện.
 * Gọi POST {contextPath}/api/chatbot. Hội thoại lưu trong sessionStorage nên không mất khi chuyển trang.
 * Mọi nội dung hiển thị đều đi qua textContent (không dùng innerHTML) nên không bị XSS.
 */
(function () {
    'use strict';

    const root = document.getElementById('plantsChat');
    if (!root) return;

    const toggleBtn = document.getElementById('chatbotToggleBtn');
    const win = document.getElementById('chatbotWindow');
    const closeBtn = document.getElementById('chatbotCloseBtn');
    const clearBtn = document.getElementById('chatbotClearBtn');
    const msgs = document.getElementById('chatbotMessages');
    const form = document.getElementById('chatbotForm');
    const input = document.getElementById('chatbotInput');
    const sendBtn = document.getElementById('chatbotSend');
    if (!toggleBtn || !win || !msgs || !form || !input || !sendBtn) return;

    const ctx = root.getAttribute('data-ctx') || '';
    const API = ctx + '/api/chatbot';
    const KEY_MSGS = 'plantsChat.messages.v2';
    const KEY_OPEN = 'plantsChat.open.v2';
    const MAX_STORED = 40;
    const REQUEST_TIMEOUT_MS = 30000;
    const GREETING = 'Xin chào! Mình là Trợ lý Nghệ nhân của Plants_Shop 🌿\n'
            + 'Bạn cần tìm cây để bàn ít nắng, cây phong thủy hay tư vấn trị vàng lá ạ?';
    const FALLBACK_IMG = 'data:image/svg+xml;utf8,' + encodeURIComponent(
            '<svg xmlns="http://www.w3.org/2000/svg" width="44" height="44" viewBox="0 0 44 44">'
            + '<rect width="44" height="44" rx="8" fill="#E8F5E9"/>'
            + '<path d="M22 34V20m0 0c0-6 4-9 10-9 0 6-4 9-10 9zm0 4c0-5-3-7-8-7 0 5 3 7 8 7z" '
            + 'fill="none" stroke="#2D6A4F" stroke-width="2" stroke-linecap="round"/></svg>');

    let messages = loadMessages(); // [{role: 'user'|'bot', text, products?}]
    let busy = false;

    // ---------------------------------------------------------------- lưu trữ

    function readStore(key) {
        try { return sessionStorage.getItem(key); } catch (e) { return null; }
    }

    function writeStore(key, value) {
        try { sessionStorage.setItem(key, value); } catch (e) { /* chế độ riêng tư: bỏ qua */ }
    }

    function loadMessages() {
        try {
            const arr = JSON.parse(readStore(KEY_MSGS) || '[]');
            if (!Array.isArray(arr)) return [];
            return arr
                .filter((m) => m && (m.role === 'user' || m.role === 'bot') && typeof m.text === 'string')
                .slice(-MAX_STORED);
        } catch (e) {
            return [];
        }
    }

    function saveMessages() {
        messages = messages.slice(-MAX_STORED);
        writeStore(KEY_MSGS, JSON.stringify(messages));
    }

    // ---------------------------------------------------------------- dựng giao diện

    function el(tag, className, text) {
        const node = document.createElement(tag);
        if (className) node.className = className;
        if (text !== undefined && text !== null) node.textContent = text;
        return node;
    }

    function formatVND(amount) {
        return new Intl.NumberFormat('vi-VN').format(Number(amount) || 0) + 'đ';
    }

    function scrollToEnd() {
        msgs.scrollTop = msgs.scrollHeight;
    }

    function renderCard(p) {
        const a = el('a', 'chat-product-card');
        a.href = ctx + '/detail?id=' + encodeURIComponent(p.id);

        const img = el('img');
        img.alt = '';
        img.loading = 'lazy';
        img.onerror = function () { img.onerror = null; img.src = FALLBACK_IMG; };
        img.src = p.image ? ctx + '/assets/images/' + encodeURIComponent(p.image) : FALLBACK_IMG;

        const info = el('div', 'chat-product-info');
        info.appendChild(el('div', 'chat-product-name', p.name));
        const price = el('div', 'chat-product-price', formatVND(p.price) + ' →');
        if (p.inStock === false) price.appendChild(el('span', 'chat-badge-out', 'Hết hàng'));
        info.appendChild(price);

        a.appendChild(img);
        a.appendChild(info);
        return a;
    }

    function renderMessage(m) {
        const bubble = el('div', m.role === 'user' ? 'msg-user' : 'msg-bot' + (m.error ? ' error' : ''));
        bubble.appendChild(document.createTextNode(m.text));
        if (m.products && m.products.length) {
            m.products.forEach((p) => bubble.appendChild(renderCard(p)));
        }
        msgs.appendChild(bubble);
        return bubble;
    }

    function renderAll() {
        msgs.textContent = '';
        renderMessage({ role: 'bot', text: GREETING });
        messages.forEach(renderMessage);
        scrollToEnd();
    }

    function showTyping() {
        const t = el('div', 'msg-bot typing');
        t.setAttribute('role', 'status');
        t.setAttribute('aria-label', 'Nghệ nhân đang trả lời');
        for (let i = 0; i < 3; i++) t.appendChild(el('span'));
        msgs.appendChild(t);
        scrollToEnd();
        return t;
    }

    function addMessage(m, persist) {
        renderMessage(m);
        scrollToEnd();
        if (persist) {
            messages.push(m);
            saveMessages();
        }
    }

    function cleanProducts(list) {
        if (!Array.isArray(list)) return [];
        return list.slice(0, 3)
            .filter((p) => p && typeof p.name === 'string' && p.id !== undefined)
            .map((p) => ({
                id: Number(p.id),
                name: p.name,
                price: Number(p.price) || 0,
                image: typeof p.image === 'string' ? p.image : null,
                inStock: p.inStock !== false
            }));
    }

    function setBusy(value) {
        busy = value;
        sendBtn.disabled = value;
        form.setAttribute('aria-busy', value ? 'true' : 'false');
    }

    // ---------------------------------------------------------------- gửi / nhận

    function send(text) {
        text = (text || '').trim();
        if (!text || busy) return;

        // Chỉ lưu cả cặp hỏi–đáp khi gửi thành công (khớp với lịch sử phía máy chủ)
        const userMsg = { role: 'user', text: text };
        addMessage(userMsg, false);
        setBusy(true);
        const typing = showTyping();

        const ctrl = window.AbortController ? new AbortController() : null;
        const timer = setTimeout(() => { if (ctrl) ctrl.abort(); }, REQUEST_TIMEOUT_MS);
        const finish = () => { clearTimeout(timer); typing.remove(); setBusy(false); };

        fetch(API, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8',
                'Accept': 'application/json'
            },
            credentials: 'same-origin',
            body: 'message=' + encodeURIComponent(text),
            signal: ctrl ? ctrl.signal : undefined
        })
            .then((res) => res.json().catch(() => ({})).then((data) => ({ ok: res.ok, data: data })))
            .then((r) => {
                finish();
                if (r.ok && typeof r.data.reply === 'string') {
                    messages.push(userMsg);
                    addMessage({ role: 'bot', text: r.data.reply, products: cleanProducts(r.data.products) }, true);
                } else {
                    const msg = (r.data && typeof r.data.error === 'string' && r.data.error)
                        || 'Chatbot đang bận, bạn thử lại sau giây lát nhé!';
                    addMessage({ role: 'bot', text: msg, error: true }, false);
                }
            })
            .catch((err) => {
                finish();
                const msg = err && err.name === 'AbortError'
                    ? 'Chatbot trả lời hơi lâu, bạn thử lại nhé!'
                    : 'Mất kết nối tới máy chủ, bạn kiểm tra mạng rồi thử lại nhé!';
                addMessage({ role: 'bot', text: msg, error: true }, false);
            });
    }

    function clearChat() {
        messages = [];
        writeStore(KEY_MSGS, '[]');
        renderAll();
        fetch(API, {
            method: 'POST',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8' },
            credentials: 'same-origin',
            body: 'reset=1'
        }).catch(() => { /* không quan trọng */ });
    }

    // ---------------------------------------------------------------- mở / đóng

    function setOpen(open, focus) {
        win.classList.toggle('open', open);
        toggleBtn.setAttribute('aria-expanded', open ? 'true' : 'false');
        writeStore(KEY_OPEN, open ? '1' : '0');
        if (open) {
            scrollToEnd();
            if (focus) input.focus();
        }
    }

    toggleBtn.addEventListener('click', () => setOpen(!win.classList.contains('open'), true));
    if (closeBtn) closeBtn.addEventListener('click', () => { setOpen(false, false); toggleBtn.focus(); });
    if (clearBtn) clearBtn.addEventListener('click', clearChat);
    win.addEventListener('keydown', (e) => {
        if (e.key === 'Escape') { setOpen(false, false); toggleBtn.focus(); }
    });

    form.addEventListener('submit', (e) => {
        e.preventDefault();
        if (busy) return;
        const text = input.value;
        input.value = '';
        send(text);
    });

    Array.prototype.forEach.call(root.querySelectorAll('[data-chat-q]'), (btn) => {
        btn.addEventListener('click', () => {
            setOpen(true, true);
            send(btn.getAttribute('data-chat-q'));
        });
    });

    // ---------------------------------------------------------------- khởi tạo
    renderAll();
    setOpen(readStore(KEY_OPEN) === '1', false); // giữ nguyên trạng thái mở/đóng khi sang trang khác
})();
