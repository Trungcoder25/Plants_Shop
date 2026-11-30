-- phpMyAdmin SQL Dump
-- version 5.2.0
-- https://www.phpmyadmin.net/
--
-- Máy chủ: mysql-1dc9cc37-plants-shop.h.aivencloud.com:28766
-- Thời gian đã tạo: Th10 30, 2026 lúc 03:34 AM
-- Phiên bản máy phục vụ: 8.4.11
-- Phiên bản PHP: 7.4.33

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Cơ sở dữ liệu: `plants_shop`
--

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `categories`
--

CREATE TABLE `categories` (
  `id` int NOT NULL,
  `NAME` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `slug` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `icon` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT 'fa-leaf',
  `description` text COLLATE utf8mb4_unicode_ci
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Đang đổ dữ liệu cho bảng `categories`
--

INSERT INTO `categories` (`id`, `NAME`, `slug`, `icon`, `description`) VALUES
(1, 'Cây Để Bàn', 'cay-de-ban', 'fa-seedling', 'Cây nhỏ gọn đặt bàn làm việc, giảm căng thẳng mắt'),
(2, 'Cây Lọc Không Khí', 'cay-loc-khong-khi', 'fa-wind', 'Hấp thụ bụi mịn và khí độc trong phòng kín'),
(3, 'Sen Đá & Xương Rồng', 'sen-da-xuong-rong', 'fa-sun', 'Sức sống bền bỉ, ít tốn công tưới nước'),
(4, 'Cây Phong Thủy', 'cay-phong-thuy', 'fa-spa', 'Mang lại tài lộc, vượng khí cho gia chủ'),
(5, 'Chậu & Dinh Dưỡng', 'chau-va-dinh-duong', 'fa-prescription-bottle', 'Chậu gốm, đất trộn và thuốc trị bệnh cho cây');

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `orders`
--

CREATE TABLE `orders` (
  `id` int NOT NULL,
  `user_id` int DEFAULT NULL,
  `customer_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `customer_phone` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `shipping_address` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `note` text COLLATE utf8mb4_unicode_ci,
  `total_amount` decimal(12,0) NOT NULL,
  `STATUS` enum('PENDING','CONFIRMED','SHIPPING','DELIVERED','CANCELLED') COLLATE utf8mb4_unicode_ci DEFAULT 'PENDING',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Đang đổ dữ liệu cho bảng `orders`
--

INSERT INTO `orders` (`id`, `user_id`, `customer_name`, `customer_phone`, `shipping_address`, `note`, `total_amount`, `STATUS`, `created_at`) VALUES
(1, NULL, 'Nguyễn Đức Trung', '0977975852', '15 Lương Văn Can', '[COD] ', '150000', 'SHIPPING', '2026-11-17 17:00:51'),
(2, 2, 'Nguyễn Minh Anh', '0987654321', '45 Lê Lợi, TP. Huế', '[COD] ', '150000', 'CONFIRMED', '2026-11-17 17:02:42'),
(3, NULL, 'Nguyễn Đức Trung', '0977975852', '15 Lương Văn Can', '[COD] ', '290000', 'CANCELLED', '2026-11-17 17:03:40'),
(4, 3, 'Trần Huyền Yến Vy', '0936455096', '15 Lương Văn Can, thành phố Huế', '[Chuyển khoản] ', '260000', 'PENDING', '2026-11-20 03:48:06'),
(9, 3, 'Trần Huyền Yến Vy', '0936455096', '15 Lương Văn Can, thành phố Huế', '[Chuyển khoản] ', '360000', 'PENDING', '2026-11-20 04:24:50'),
(10, 2, 'Nguyễn Minh Anh', '0987654321', '45 Lê Lợi, TP. Huế', '[Chuyển khoản] ', '370000', 'DELIVERED', '2026-11-23 02:22:15'),
(11, 2, 'Nguyễn Minh Anh', '0987654321', '45 Lê Lợi, TP. Huế', '[COD] ', '95000', 'DELIVERED', '2026-11-23 03:52:44');

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `order_details`
--

CREATE TABLE `order_details` (
  `id` int NOT NULL,
  `order_id` int NOT NULL,
  `product_id` int NOT NULL,
  `quantity` int NOT NULL,
  `price` decimal(12,0) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Đang đổ dữ liệu cho bảng `order_details`
--

INSERT INTO `order_details` (`id`, `order_id`, `product_id`, `quantity`, `price`) VALUES
(1, 1, 4, 1, '120000'),
(2, 2, 4, 1, '120000'),
(3, 3, 3, 1, '260000'),
(4, 4, 7, 1, '230000'),
(9, 9, 4, 3, '120000'),
(10, 10, 1, 2, '185000'),
(11, 11, 6, 1, '65000');

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `products`
--

CREATE TABLE `products` (
  `id` int NOT NULL,
  `category_id` int NOT NULL,
  `NAME` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `price` decimal(12,0) NOT NULL,
  `old_price` decimal(12,0) DEFAULT NULL,
  `stock` int NOT NULL DEFAULT '10',
  `image` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `plant_height` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'Ví dụ: 25 - 35 cm',
  `light_level` enum('Nắng gắt','Bán râm','Trong nhà') COLLATE utf8mb4_unicode_ci DEFAULT 'Trong nhà',
  `water_frequency` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'Ví dụ: 2 lần/tuần',
  `care_difficulty` enum('Dễ chăm','Trung bình','Chuyên sâu') COLLATE utf8mb4_unicode_ci DEFAULT 'Dễ chăm',
  `description` text COLLATE utf8mb4_unicode_ci,
  `care_guide` text COLLATE utf8mb4_unicode_ci COMMENT 'Cẩm nang chăm sóc & phòng bệnh kiểu Long Châu',
  `is_featured` tinyint(1) DEFAULT '0',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Đang đổ dữ liệu cho bảng `products`
--

INSERT INTO `products` (`id`, `category_id`, `NAME`, `price`, `old_price`, `stock`, `image`, `plant_height`, `light_level`, `water_frequency`, `care_difficulty`, `description`, `care_guide`, `is_featured`, `created_at`) VALUES
(1, 1, 'Cây Kim Tiền Mini Chậu Gốm Trắng', '185000', '220000', 23, 'kim-tien.png', '25 - 30 cm', 'Trong nhà', '1 lần/tuần', 'Dễ chăm', 'Cây Kim Tiền tượng trưng cho sự thịnh vượng, lá xanh bóng dày dặn rất hợp đặt bàn làm việc hoặc quầy thu ngân.', '<b>Ánh sáng:</b> Đặt nơi có ánh sáng đèn huỳnh quang hoặc gần cửa sổ.<br><b>Tưới nước:</b> Chỉ tưới 100ml nước khi mặt đất khô hoàn toàn.<br><b>Dấu hiệu bệnh:</b> Vàng lá gốc thường do úng nước, cần ngưng tưới 10 ngày.', 1, '2026-11-16 03:39:22'),
(2, 2, 'Cây Lưỡi Hổ Thái Vằn Vàng', '150000', '180000', 40, 'luoi-ho.jpg', '30 - 40 cm', 'Trong nhà', '1 lần/10 ngày', 'Dễ chăm', 'Nhà máy lọc không khí ban đêm, hấp thụ formaldehyde và benzen hiệu quả cho phòng ngủ.', '<b>Ánh sáng:</b> Chịu bóng bán phần cực tốt.<br><b>Tưới nước:</b> Tránh tưới trực tiếp vào nõn lá gây thối nhũn.<br><b>Dinh dưỡng:</b> Bón phân tan chậm 2 tháng/lần.', 1, '2026-11-16 03:39:22'),
(3, 2, 'Cây Trầu Bà Đế Vương Xanh', '260000', '310000', 2, 'trau-ba-de-vuong.jpg', '35 - 45 cm', 'Bán râm', '2 lần/tuần', 'Dễ chăm', 'Tán lá rộng sang trọng, thể hiện uy quyền và giúp điều hòa độ ẩm không khí trong văn phòng máy lạnh.', '<b>Ánh sáng:</b> Ưa sáng gián tiếp, tránh nắng trưa làm cháy mép lá.<br><b>Chăm sóc:</b> Lau bụi trên mặt lá bằng khăn ẩm mỗi tuần để cây quang hợp tốt.', 1, '2026-11-16 03:39:22'),
(4, 3, 'Combo 3 Chậu Sen Đá Đế Vương & Nâu', '120000', '150000', 45, 'sen-da-combo.jpg', '10 - 15 cm', 'Nắng gắt', '1 lần/tuần', 'Trung bình', 'Bộ 3 sen đá lên màu chuẩn đẹp kèm chậu đất nung thoát nước tốt.', '<b>Ánh sáng:</b> Cần nắng nhẹ buổi sáng từ 3-4 tiếng/ngày để giữ form và màu sắc.<br><b>Phòng bệnh:</b> Kiểm tra rệp sáp dưới kẽ lá định kỳ.', 1, '2026-11-16 03:39:22'),
(5, 4, 'Cây Bàng Singapore Cỡ Trung', '450000', '520000', 12, 'bang-singapore.jpg', '70 - 90 cm', 'Bán râm', '2 lần/tuần', 'Trung bình', 'Dáng cây thẳng đứng, tán lá lớn hiện đại phù hợp trang trí phòng khách, studio hoặc quán cà phê.', '<b>Ánh sáng:</b> Đặt cạnh ban công hoặc cửa kính lớn.<br><b>Lưu ý:</b> Xoay chậu mỗi tuần để tán cây phát triển đều hai bên.', 0, '2026-11-16 03:39:22'),
(6, 5, 'Phân Bón Nhả Chậm & Kích Rễ Hữu Cơ (Hũ 200g)', '65000', '80000', 99, 'phan-bon-huu-co.jpg', 'Hũ 200g', 'Trong nhà', 'Bón 1 tháng/lần', 'Dễ chăm', 'Giải pháp dinh dưỡng an toàn không mùi cho cây trồng trong nhà, phục hồi cây vàng lá suy yếu.', '<b>Liều dùng:</b> Rải 1 thìa cà phê quanh gốc cây đường kính chậu 15cm, tưới nước nhẹ sau khi bón.', 0, '2026-11-16 03:39:22'),
(7, 2, 'Cây Lan Chi', '230000', '350000', 16, '1795401976024_lan-chi.jpg', '25 cm', 'Bán râm', '3 lần / tuần', 'Dễ chăm', 'Cây Lan Chi (tên khoa học: Chlorophytum comosum) nổi bật với dáng bụi nhỏ nhắn, lá mọc sát đất, thon dài hình dải mềm mại với hai dải màu xanh mướt ở viền và trắng ngà ở giữa (hoặc ngược lại). Khi trưởng thành, cây vươn ra các nhánh dài mang theo cây con như những chú nhện nhỏ xinh xắn.', 'Ánh sáng: Đặt cây ở nơi có ánh sáng tự nhiên khuếch tán (gần cửa sổ, bàn làm việc, hành lang). Nếu đặt trong phòng kín thiếu sáng, nên cho cây phơi nắng sớm (trước 9h sáng) khoảng 1–2 lần/tuần.\r\n\r\nNước tưới: Tưới khoảng 2–3 lần/tuần khi thấy bề mặt đất se khô. Nên dùng bình phun sương tưới lên lá để tăng độ ẩm và làm sạch bụi.\r\n\r\nĐất trồng & Dinh dưỡng: Sử dụng đất tơi xốp, thoát nước tốt. Bổ sung phân bón hữu cơ hoặc NPK pha loãng định kỳ 1 lần/tháng vào mùa sinh trưởng.\r\n\r\nXử lý bệnh thường gặp:\r\n\r\nCháy đầu lá / Vàng lá: Thường do nắng quá gắt, không khí quá khô hoặc nước tưới chứa nhiều clo/flo. Hãy cắt tỉa phần đầu lá khô, chuyển cây vào chỗ mát và dùng nước máy đã để qua đêm để tưới.\r\n\r\nThối nhũn gốc: Do tưới quá nhiều gây úng nước. Cần giảm lượng nước tưới, kiểm tra lỗ thoát nước của chậu và cắt bỏ phần rễ hư.', 0, '2026-11-18 06:13:54'),
(8, 1, 'Cây Trầu Bà Vàng Để Bàn Chậu Sứ', '135000', '160000', 30, 'trau-ba-vang.jpg', '20 - 25 cm', 'Trong nhà', '2 lần/tuần', 'Dễ chăm', 'Cây Trầu Bà Vàng lá tim xanh pha đốm vàng rực rỡ, dễ thích nghi môi trường máy lạnh văn phòng.', '<b>Ánh sáng:</b> Ưa sáng gián tiếp hoặc ánh đèn văn phòng.<br><b>Tưới nước:</b> Tưới 2 lần/tuần, giữ đất ẩm nhẹ.<br><b>Dinh dưỡng:</b> Bón phân tan chậm 1 tháng/lần.', 1, '2026-11-28 08:00:00'),
(9, 1, 'Cây Cẩm Nhung Xanh Mini', '85000', '100000', 45, 'cam-nhung-xanh.jpg', '10 - 15 cm', 'Trong nhà', '3 lần/tuần', 'Trung bình', 'Lá nhỏ xinh với đường gân trắng nổi bật, rất được ưa chuộng làm quà tặng bàn làm việc.', '<b>Ánh sáng:</b> Tránh nắng trực tiếp.<br><b>Tưới nước:</b> Cây ưa ẩm, phun sương nhẹ mỗi ngày nếu ngồi phòng điều hòa.', 0, '2026-11-28 08:00:00'),
(10, 1, 'Cây Cẩm Nhung Đỏ Hồng', '90000', '110000', 38, 'cam-nhung-do.jpg', '10 - 15 cm', 'Trong nhà', '3 lần/tuần', 'Trung bình', 'Sắc lá hồng đỏ bắt mắt giúp tạo điểm nhấn sinh động cho góc học tập và làm việc.', '<b>Ánh sáng:</b> Đặt gần cửa sổ có rèm che.<br><b>Lưu ý:</b> Khi cây rũ lá là dấu hiệu thiếu nước, tưới đẫm cây sẽ tươi lại sau 1 giờ.', 0, '2026-11-28 08:00:00'),
(11, 1, 'Cây Tùng Bồng Lai Mini Chậu Gốm', '240000', '280000', 18, 'tung-bong-lai.jpg', '25 - 35 cm', 'Bán râm', '2 lần/tuần', 'Trung bình', 'Dáng bonsai cổ thụ thu nhỏ với tán lá kim xanh mướt, mang lại cảm giác thư thái.', '<b>Ánh sáng:</b> Cần ánh sáng tự nhiên nhẹ 2-3 tiếng/ngày.<br><b>Tưới nước:</b> Tưới vào gốc khi mặt đất se khô.', 1, '2026-11-28 08:00:00'),
(12, 1, 'Cây Hạnh Phúc Mini Để Bàn', '195000', '230000', 22, 'hanh-phuc-mini.jpg', '30 - 35 cm', 'Trong nhà', '2 lần/tuần', 'Dễ chăm', 'Tán lá xanh bóng mượt xum xuê, tượng trưng cho sự gắn kết và niềm vui gia đình.', '<b>Ánh sáng:</b> Sáng tán xạ.<br><b>Chăm sóc:</b> Cắt tỉa lá già định kỳ để kích thích chồi non.', 1, '2026-11-28 08:00:00'),
(13, 1, 'Cây Ngũ Gia Bì Xanh Mini', '145000', '175000', 27, 'ngu-gia-bi-mini.jpg', '25 - 30 cm', 'Trong nhà', '2 lần/tuần', 'Dễ chăm', 'Vừa trang trí bàn làm việc vừa có khả năng xua đuổi muỗi tự nhiên hiệu quả.', '<b>Ánh sáng:</b> Chịu bóng tốt.<br><b>Tưới nước:</b> Khoảng 150ml mỗi lần, tránh đọng nước đáy chậu.', 0, '2026-11-28 08:00:00'),
(14, 1, 'Cây Cau Tiểu Trâm Thủy Sinh', '160000', '190000', 20, 'cau-tieu-tram-thuy-sinh.jpg', '20 - 25 cm', 'Trong nhà', 'Thay nước 1 lần/tuần', 'Dễ chăm', 'Trồng trong bình thủy tinh trong suốt khoe bộ rễ trắng muốt, sạch sẽ và sang trọng.', '<b>Chăm sóc:</b> Thay nước sạch 1 lần/tuần, nhỏ 2 giọt dung dịch thủy sinh mỗi lần thay.', 0, '2026-11-28 08:00:00'),
(15, 1, 'Cây Hồng Môn Mini Hoa Đỏ', '210000', '250000', 15, 'hong-mon-mini.jpg', '25 - 30 cm', 'Bán râm', '2 lần/tuần', 'Trung bình', 'Hoa hình trái tim đỏ rực bền màu quanh năm, tượng trưng cho sự nhiệt huyết.', '<b>Ánh sáng:</b> Ưa sáng gián tiếp để giữ màu hoa đậm.<br><b>Tưới nước:</b> Giữ ẩm đều nhưng không sũng nước.', 1, '2026-11-28 08:00:00'),
(16, 1, 'Cây Bướm Đêm (Cỏ Chua Me Tím)', '110000', '135000', 25, 'buom-dem.jpg', '15 - 20 cm', 'Bán râm', '2 lần/tuần', 'Dễ chăm', 'Lá màu tím than hình cánh bướm độc đáo, tự động khép lại vào ban đêm và xòe ra khi có nắng.', '<b>Ánh sáng:</b> Đặt cạnh cửa sổ hướng Đông.<br><b>Tưới nước:</b> Tưới vừa đủ ẩm đất.', 0, '2026-11-28 08:00:00'),
(17, 1, 'Cây Nhất Mạt Hương', '95000', '120000', 40, 'nhat-mat-huong.jpg', '15 - 20 cm', 'Bán râm', '2 lần/tuần', 'Dễ chăm', 'Lá phủ lớp lông tơ mịn màng, tỏa hương bạc hà dịu nhẹ khi chạm tay vào.', '<b>Ánh sáng:</b> Cần nơi thoáng gió và có ánh sáng nhẹ.<br><b>Tưới nước:</b> Chỉ tưới khi đất khô hẳn để tránh thối thân.', 0, '2026-11-28 08:00:00'),
(18, 2, 'Cây Trầu Bà Thanh Xuân', '320000', '380000', 14, 'trau-ba-thanh-xuan.jpg', '50 - 65 cm', 'Bán râm', '2 lần/tuần', 'Dễ chăm', 'Tán lá xẻ thùy lớn mang phong cách nhiệt đới, lọc sạch khí độc và bụi mịn trong phòng khách.', '<b>Ánh sáng:</b> Sáng tán xạ.<br><b>Tưới nước:</b> 2 lần/tuần, lau sạch bụi trên lá định kỳ.', 1, '2026-11-28 08:05:00'),
(19, 2, 'Cây Trầu Bà Nam Mỹ (Monstera Deliciosa)', '480000', '550000', 10, 'monstera-deliciosa.jpg', '60 - 75 cm', 'Bán râm', '2 lần/tuần', 'Trung bình', 'Biểu tượng của nội thất hiện đại với những chiếc lá xẻ lỗ nghệ thuật độc đáo.', '<b>Ánh sáng:</b> Tránh nắng gắt trực tiếp.<br><b>Độ ẩm:</b> Phun sương lên lá 2-3 lần/tuần.', 1, '2026-11-28 08:05:00'),
(20, 2, 'Cây Thường Xuân Leo Rủ', '140000', '170000', 28, 'thuong-xuan.jpg', '30 - 40 cm', 'Bán râm', '3 lần/tuần', 'Trung bình', 'Được NASA chứng nhận khả năng loại bỏ nấm mốc và formaldehyde trong không khí cực tốt.', '<b>Ánh sáng:</b> Nơi râm mát, thoáng gió.<br><b>Tưới nước:</b> Giữ đất luôn có độ ẩm nhẹ.', 0, '2026-11-28 08:05:00'),
(21, 2, 'Cây Lan Ý (Huệ Hòa Bình)', '180000', '215000', 24, 'lan-y.jpg', '35 - 45 cm', 'Trong nhà', '2 lần/tuần', 'Dễ chăm', 'Hoa trắng thanh khiết, hấp thụ tốt bức xạ từ máy tính, tivi và các thiết bị điện tử.', '<b>Ánh sáng:</b> Sống tốt dưới ánh đèn huỳnh quang.<br><b>Tưới nước:</b> Tưới 2 lần/tuần.', 1, '2026-11-28 08:05:00'),
(22, 2, 'Cây Dương Xỉ Nhiệt Đới', '130000', '155000', 32, 'duong-xi.jpg', '30 - 40 cm', 'Bán râm', '3 lần/tuần', 'Dễ chăm', 'Hoạt động như máy tạo ẩm tự nhiên, làm dịu không khí khô hanh trong phòng điều hòa.', '<b>Ánh sáng:</b> Bóng râm hoặc sáng nhẹ.<br><b>Tưới nước:</b> Ưa ẩm cao, tưới đều 3 lần/tuần.', 0, '2026-11-28 08:05:00'),
(23, 2, 'Cây Nha Đam (Lô Hội) Chậu Sứ', '115000', '140000', 35, 'nha-dam.jpg', '25 - 30 cm', 'Bán râm', '1 lần/tuần', 'Dễ chăm', 'Nhả oxy vào ban đêm rất tốt cho phòng ngủ, đồng thời có thể dùng gel tươi chăm sóc da.', '<b>Ánh sáng:</b> Đặt gần cửa sổ có nắng nhẹ.<br><b>Tưới nước:</b> Chịu hạn tốt, chỉ tưới khi đất khô.', 0, '2026-11-28 08:05:00'),
(24, 2, 'Cây Lưỡi Hổ Cọp (Snake Plant Laurentii)', '220000', '260000', 19, 'luoi-ho-cop.jpg', '50 - 60 cm', 'Trong nhà', '1 lần/10 ngày', 'Dễ chăm', 'Phiên bản cỡ trung đặt sàn phòng ngủ hoặc góc làm việc, bền bỉ gần như không bao giờ chết.', '<b>Ánh sáng:</b> Mọi điều kiện ánh sáng trong nhà.<br><b>Tưới nước:</b> Tưới ít, tránh đọng nước ở kẽ lá.', 0, '2026-11-28 08:05:00'),
(25, 2, 'Cây Cau Vàng Cảnh Nội Thất', '390000', '450000', 11, 'cau-vang.jpg', '80 - 100 cm', 'Bán râm', '2 lần/tuần', 'Dễ chăm', 'Bụi cau xanh mướt thanh thoát giúp thanh lọc khí độc và tạo không gian xanh mát rộng lớn.', '<b>Ánh sáng:</b> Cạnh cửa kính lớn hoặc ban công.<br><b>Chăm sóc:</b> Tỉa bỏ các bẹ lá khô ở gốc.', 1, '2026-11-28 08:05:00'),
(26, 2, 'Cây Vạn Niên Thanh Leo Cột', '350000', '410000', 13, 'van-nien-thanh-cot.jpg', '75 - 90 cm', 'Trong nhà', '2 lần/tuần', 'Dễ chăm', 'Thân leo bám cột xơ dừa vững chãi, lá to xanh đậm giúp điều hòa không khí văn phòng.', '<b>Ánh sáng:</b> Trong nhà hoặc bán râm.<br><b>Tưới nước:</b> Giữ ẩm cho cả trụ xơ dừa.', 0, '2026-11-28 08:05:00'),
(27, 2, 'Cây Phú Quý Thủy Sinh', '175000', '200000', 21, 'phu-quy-thuy-sinh.jpg', '25 - 30 cm', 'Trong nhà', 'Thay nước 1 lần/tuần', 'Dễ chăm', 'Lá xanh viền đỏ hồng nổi bật, lọc bụi mịn và mang lại năng lượng tích cực cho bàn làm việc.', '<b>Chăm sóc:</b> Thay nước sạch mỗi tuần, rửa nhẹ rễ dưới vòi nước.', 0, '2026-11-28 08:05:00'),
(28, 3, 'Sen Đá Kim Cương Xanh', '65000', '80000', 50, 'sen-da-kim-cuong.jpg', '8 - 10 cm', 'Nắng gắt', '1 lần/tuần', 'Trung bình', 'Đầu lá mọng nước trong suốt như pha lê lấp lánh dưới ánh nắng mặt trời.', '<b>Ánh sáng:</b> Cần nắng sáng 3-4 tiếng/ngày.<br><b>Tưới nước:</b> Tưới quanh gốc khi đất khô hoàn toàn.', 1, '2026-11-28 08:10:00'),
(29, 3, 'Sen Đá Phật Bà', '55000', '70000', 60, 'sen-da-phat-ba.jpg', '10 - 12 cm', 'Nắng gắt', '1 lần/tuần', 'Dễ chăm', 'Các lớp lá xếp đối xứng đều đặn như đài sen, dễ nhân giống từ cây con mọc quanh gốc.', '<b>Ánh sáng:</b> Ưa nắng.<br><b>Đất trồng:</b> Đất thoát nước nhanh nhiều đá Perlite/Pumice.', 0, '2026-11-28 08:10:00'),
(30, 3, 'Sen Đá Chuỗi Ngọc Bi', '75000', '90000', 35, 'sen-da-chuoi-ngoc.jpg', '15 - 20 cm', 'Bán râm', '1 lần/tuần', 'Trung bình', 'Những hạt ngọc xanh mướt mọng nước rủ dài duyên dáng, hợp chậu treo ban công.', '<b>Ánh sáng:</b> Nắng nhẹ buổi sáng, tránh nắng gắt buổi trưa.<br><b>Tưới nước:</b> Chỉ tưới khi thấy hạt ngọc hơi nhăn.', 1, '2026-11-28 08:10:00'),
(31, 3, 'Sen Đá Móng Rồng', '60000', '75000', 48, 'sen-da-mong-rong.jpg', '10 - 12 cm', 'Bán râm', '1 lần/10 ngày', 'Dễ chăm', 'Lá cứng cáp có vân trắng ngang độc đáo, chịu bóng tốt hơn các dòng sen đá khác.', '<b>Ánh sáng:</b> Đặt gần cửa sổ sáng.<br><b>Tưới nước:</b> Rất chịu hạn, 10 ngày tưới 1 lần.', 0, '2026-11-28 08:10:00'),
(32, 3, 'Sen Đá Sedum Hoa Hồng', '70000', '85000', 42, 'sen-da-sedum.jpg', '10 - 15 cm', 'Nắng gắt', '1 lần/tuần', 'Dễ chăm', 'Nhiều nhánh nhỏ xếp thành từng bông hoa hồng mini xinh xắn, dễ lên màu cam đỏ khi đủ nắng.', '<b>Ánh sáng:</b> Phơi nắng trực tiếp buổi sáng.<br><b>Tưới nước:</b> Tưới đẫm rồi để khô hẳn mới tưới lại.', 0, '2026-11-28 08:10:00'),
(33, 3, 'Xương Rồng Tai Thỏ Chậu Đất Nung', '80000', '95000', 40, 'xuong-rong-tai-tho.jpg', '12 - 18 cm', 'Nắng gắt', '1 lần/2 tuần', 'Dễ chăm', 'Hình dáng ngộ nghĩnh như đôi tai thỏ với các chấm gai mịn vàng nhạt.', '<b>Ánh sáng:</b> Ưa nắng nhiều.<br><b>Lưu ý:</b> Cẩn thận gai tơ li ti khi chạm vào cây.', 1, '2026-11-28 08:10:00'),
(34, 3, 'Xương Rồng Thanh Sơn Mini', '75000', '90000', 33, 'xuong-rong-thanh-son.jpg', '12 - 15 cm', 'Nắng gắt', '1 lần/2 tuần', 'Dễ chăm', 'Thân mọc thành nhiều nhánh nhấp nhô như dãy núi xanh hùng vĩ thu nhỏ.', '<b>Ánh sáng:</b> Nắng trực tiếp.<br><b>Tưới nước:</b> 2 tuần/lần vào gốc cây.', 0, '2026-11-28 08:10:00'),
(35, 3, 'Xương Rồng Bánh Sinh Nhật', '90000', '110000', 29, 'xuong-rong-banh-sinh-nhat.jpg', '10 - 12 cm', 'Nắng gắt', '1 lần/2 tuần', 'Dễ chăm', 'Thân tròn trịa với những đường múi đều tăm tắp, thường nở hoa nhỏ xinh trên đỉnh.', '<b>Ánh sáng:</b> Càng nhiều nắng cây càng tròn đẹp.<br><b>Tưới nước:</b> Tránh tưới lên đỉnh thân cây.', 0, '2026-11-28 08:10:00'),
(36, 3, 'Xương Rồng Astro Đốm Trắng', '150000', '180000', 16, 'xuong-rong-astro.jpg', '8 - 10 cm', 'Nắng gắt', '1 lần/2 tuần', 'Chuyên sâu', 'Dòng xương rồng sưu tầm cao cấp không gai, bề mặt phủ đốm sao trắng nghệ thuật.', '<b>Ánh sáng:</b> Nắng sáng 4-5 tiếng.<br><b>Đất trồng:</b> 80% giá thể khoáng thoát nước cực nhanh.', 1, '2026-11-28 08:10:00'),
(37, 3, 'Tiểu Cảnh Sen Đá Mix 5 Loại Chậu Gỗ', '260000', '310000', 12, 'tieu-canh-sen-da.jpg', '18 - 22 cm', 'Nắng gắt', '1 lần/tuần', 'Trung bình', 'Kết hợp 5 loại sen đá đa sắc màu trong chậu gỗ vintage kèm phụ kiện trang trí.', '<b>Ánh sáng:</b> Đặt nơi thoáng gió, nhiều nắng sáng.<br><b>Tưới nước:</b> Dùng bình vòi nhọn tưới vào khe gốc.', 1, '2026-11-28 08:10:00'),
(38, 4, 'Cây Kim Ngân Thắt Bím Chậu Sứ', '290000', '340000', 20, 'kim-ngan-that-bim.jpg', '40 - 50 cm', 'Trong nhà', '1 lần/tuần', 'Dễ chăm', 'Thân bện 3 hoặc 5 gốc tượng trưng cho sự đoàn kết và giữ vững tài lộc cho gia chủ.', '<b>Ánh sáng:</b> Trong nhà hoặc gần cửa sổ.<br><b>Tưới nước:</b> Tưới 1 lần/tuần, tránh úng gốc.', 1, '2026-11-28 08:15:00'),
(39, 4, 'Cây Phát Tài Núi Cỡ Trung', '550000', '650000', 8, 'phat-tai-nui.jpg', '90 - 110 cm', 'Bán râm', '1 lần/tuần', 'Dễ chăm', 'Dáng uy nghi bề thế, mang lại vượng khí và thăng tiến trong sự nghiệp, hợp sảnh công ty.', '<b>Ánh sáng:</b> Sáng tán xạ.<br><b>Tưới nước:</b> Cây trữ nước trong thân nên chỉ tưới khi đất khô.', 1, '2026-11-28 08:15:00'),
(40, 4, 'Cây Thiết Mộc Lan Ghép Gốc', '480000', '560000', 10, 'thiet-moc-lan.jpg', '80 - 95 cm', 'Bán râm', '2 lần/tuần', 'Dễ chăm', 'Lá sọc vàng xanh rực rỡ, mang ý nghĩa may mắn và thuận lợi trong kinh doanh.', '<b>Ánh sáng:</b> Tránh nắng gắt trực tiếp.<br><b>Tưới nước:</b> Phun ẩm thân gỗ và tưới gốc 2 lần/tuần.', 0, '2026-11-28 08:15:00'),
(41, 4, 'Cây Trúc Phú Quý 3 Tầng', '165000', '195000', 25, 'truc-phu-quy.jpg', '30 - 35 cm', 'Trong nhà', 'Thay nước 1 lần/tuần', 'Dễ chăm', 'Tháp trúc xanh mướt tượng trưng cho sự thăng tiến từng bước vững chắc và bình an.', '<b>Chăm sóc:</b> Giữ mực nước ngập 3-5cm phần gốc, thay nước sạch mỗi tuần.', 0, '2026-11-28 08:15:00'),
(42, 4, 'Cây Vạn Lộc Đỏ May Mắn', '190000', '225000', 22, 'van-loc-do.jpg', '25 - 35 cm', 'Trong nhà', '2 lần/tuần', 'Dễ chăm', 'Sắc lá đỏ hồng rực rỡ tượng trưng cho tài lộc dồi dào, rất hợp người mệnh Hỏa và Thổ.', '<b>Ánh sáng:</b> Ánh sáng gián tiếp giúp lá giữ màu đỏ tươi.<br><b>Tưới nước:</b> 2 lần/tuần.', 1, '2026-11-28 08:15:00'),
(43, 4, 'Cây Ngọc Ngân (Cây Valentine)', '170000', '200000', 26, 'ngoc-ngan.jpg', '30 - 35 cm', 'Trong nhà', '2 lần/tuần', 'Dễ chăm', 'Lá đốm trắng xanh hài hòa, mang lại sự bổng lộc và hòa thuận trong tình cảm.', '<b>Ánh sáng:</b> Chịu bóng tốt.<br><b>Tưới nước:</b> Giữ ẩm nhẹ cho đất.', 0, '2026-11-28 08:15:00'),
(44, 4, 'Cây Đa Búp Đỏ Cỡ Trung', '420000', '490000', 11, 'da-bup-do.jpg', '75 - 90 cm', 'Bán râm', '2 lần/tuần', 'Dễ chăm', 'Lá dày bóng màu xanh thẫm pha đỏ trầm sang trọng, biểu tượng của sự trường tồn và che chở.', '<b>Ánh sáng:</b> Cạnh cửa sổ sáng.<br><b>Chăm sóc:</b> Lau sạch lá định kỳ để giữ độ bóng đẹp.', 1, '2026-11-28 08:15:00'),
(45, 4, 'Cây Bạch Mã Hoàng Tử', '280000', '330000', 17, 'bach-ma-hoang-tu.jpg', '45 - 55 cm', 'Trong nhà', '2 lần/tuần', 'Dễ chăm', 'Thân trắng muốt thanh lịch, tượng trưng cho sự thuận buồm xuôi gió và thăng tiến.', '<b>Ánh sáng:</b> Trong nhà hoặc bán râm.<br><b>Tưới nước:</b> 2 lần/tuần.', 0, '2026-11-28 08:15:00'),
(46, 4, 'Cây Lưỡi Hổ Vàng Mini Chậu Sứ', '135000', '160000', 34, 'luoi-ho-vang-mini.jpg', '20 - 25 cm', 'Trong nhà', '1 lần/10 ngày', 'Dễ chăm', 'Xua đuổi tà khí và mang lại sự quyết đoán, mạnh mẽ cho chủ nhân bàn làm việc.', '<b>Ánh sáng:</b> Mọi vị trí trong nhà.<br><b>Tưới nước:</b> 10 ngày/lần.', 0, '2026-11-28 08:15:00'),
(47, 4, 'Cây Tùng La Hán Bonsai Mini', '520000', '600000', 7, 'tung-la-han-bonsai.jpg', '35 - 45 cm', 'Bán râm', '2 lần/tuần', 'Chuyên sâu', 'Thế cây uốn lượn nghệ thuật, biểu trưng cho khí phách quân tử và trường thọ.', '<b>Ánh sáng:</b> Cần nắng nhẹ buổi sáng 3 tiếng.<br><b>Cắt tỉa:</b> Tỉa ngọn định kỳ để giữ dáng bonsai.', 1, '2026-11-28 08:15:00'),
(48, 5, 'Chậu Gốm Sứ Trắng Trụ Tròn (Size 15x15cm)', '75000', '90000', 80, 'chau-su-trang-tron.jpg', '15 x 15 cm', 'Trong nhà', 'Không áp dụng', 'Dễ chăm', 'Chậu gốm men trắng mịn hiện đại, có sẵn lỗ thoát nước dưới đáy và đĩa lót đồng bộ.', '<b>Sử dụng:</b> Phù hợp cho các dòng cây để bàn cao 20-35cm.<br><b>Vệ sinh:</b> Lau sạch bằng khăn ẩm.', 1, '2026-11-28 08:20:00'),
(49, 5, 'Chậu Đất Nung Thoáng Khí Kèm Đĩa Lót (Size 12cm)', '45000', '55000', 120, 'chau-dat-nung-12.jpg', '12 x 12 cm', 'Nắng gắt', 'Không áp dụng', 'Dễ chăm', 'Chất liệu đất nung tự nhiên giúp rễ cây hô hấp tốt, chống úng tuyệt đối cho sen đá và xương rồng.', '<b>Lưu ý:</b> Nên ngâm chậu qua nước 15 phút trước khi trồng cây mới.', 0, '2026-11-28 08:20:00'),
(50, 5, 'Chậu Xi Măng Đá Mài Trụ Đứng (Size 25x45cm)', '195000', '230000', 35, 'chau-da-mai-tru.jpg', '25 x 45 cm', 'Bán râm', 'Không áp dụng', 'Dễ chăm', 'Thiết kế tối giản sang trọng, chịu lực và chịu thời tiết tốt cho cây nội thất cỡ trung.', '<b>Sử dụng:</b> Lót thêm lớp sỏi nhẹ dưới đáy chậu để tối ưu thoát nước.', 1, '2026-11-28 08:20:00'),
(51, 5, 'Đất Trộn Sẵn Chuyên Dụng Cây Trong Nhà (Bao 5dm3)', '45000', '55000', 150, 'dat-tron-trong-nha.jpg', 'Bao 5dm3 (~2.5kg)', 'Trong nhà', 'Không áp dụng', 'Dễ chăm', 'Phối trộn từ mụn dừa xử lý chát, trấu hun, phân trùn quế và đá Perlite giúp đất tơi xốp sạch mầm bệnh.', '<b>Cách dùng:</b> Đổ trực tiếp vào chậu trồng mà không cần phối trộn thêm.', 1, '2026-11-28 08:20:00'),
(52, 5, 'Giá Thể Trộn Sẵn Cho Sen Đá & Xương Rồng (Túi 2kg)', '50000', '65000', 110, 'gia-the-sen-da.jpg', 'Túi 2kg', 'Nắng gắt', 'Không áp dụng', 'Dễ chăm', 'Gồm đá Pumice, Perlite, Akadama, xỉ than xử lý và phân tan chậm giúp thoát nước tức thì.', '<b>Cách dùng:</b> Dùng trồng mới hoặc thay chậu cho toàn bộ các dòng mọng nước.', 0, '2026-11-28 08:20:00'),
(53, 5, 'Phân Trùn Quế Viên Nén Cao Cấp (Túi 1kg)', '55000', '70000', 95, 'phan-trun-que-vien.jpg', 'Túi 1kg', 'Trong nhà', 'Bón 1 tháng/lần', 'Dễ chăm', 'Dạng viên nén tan chậm không tan rã gây bết đất, không mùi hôi, an toàn cho phòng kín.', '<b>Liều lượng:</b> Rải 15-20g quanh gốc chậu đường kính 20cm mỗi tháng.', 0, '2026-11-28 08:20:00'),
(54, 5, 'Dung Dịch Thủy Sinh Kích Rễ & Dưỡng Lá (Chai 100ml)', '40000', '50000', 85, 'dung-dich-thuy-sinh.jpg', 'Chai 100ml', 'Trong nhà', '1 lần/tuần', 'Dễ chăm', 'Cung cấp đầy đủ vi lượng khoáng chất giúp cây trồng nước luôn xanh lá và ra rễ trắng khỏe.', '<b>Liều dùng:</b> Pha 5-7 giọt vào 500ml nước sạch mỗi lần thay nước bình.', 0, '2026-11-28 08:20:00'),
(55, 5, 'Thuốc Trị Rệp Sáp & Nấm Lá Sinh Học (Chai Xịt 250ml)', '65000', '80000', 70, 'thuoc-tri-rep-sap.jpg', 'Chai xịt 250ml', 'Trong nhà', 'Xịt khi có bệnh', 'Dễ chăm', 'Chiết xuất thảo mộc an toàn cho người và thú cưng, đặc trị rệp sáp, nhện đỏ và đốm lá.', '<b>Cách dùng:</b> Lắc đều, xịt trực tiếp lên mặt trên và dưới lá vào chiều mát, lặp lại sau 3 ngày.', 1, '2026-11-28 08:20:00'),
(56, 5, 'Bộ Dụng Cụ Làm Vườn Mini 3 Món Cán Gỗ', '45000', '60000', 90, 'bo-dung-cu-mini.jpg', 'Dài 18 - 22 cm', 'Trong nhà', 'Không áp dụng', 'Dễ chăm', 'Gồm xẻng xúc đất, xẻng cào và xới đất nhỏ gọn, tiện lợi để chăm sóc cây để bàn và sen đá.', '<b>Bảo quản:</b> Lau khô đầu kim loại sau khi sử dụng để tránh gỉ sét.', 0, '2026-11-28 08:20:00'),
(57, 5, 'Bình Xịt Phun Sương Tưới Cây Inox Mạ Đồng (300ml)', '85000', '105000', 55, 'binh-xit-phun-suong.jpg', 'Dung tích 300ml', 'Trong nhà', 'Không áp dụng', 'Dễ chăm', 'Tia sương siêu mịn giúp tăng độ ẩm lá mà không làm đọng nước gây úng, kiểu dáng cổ điển sang trọng.', '<b>Sử dụng:</b> Phù hợp phun ẩm cho trầu bà, dương xỉ, lan chi trong phòng máy lạnh.', 0, '2026-11-28 08:20:00');

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `users`
--

CREATE TABLE `users` (
  `id` int NOT NULL,
  `full_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `email` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `PASSWORD` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `phone` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `address` text COLLATE utf8mb4_unicode_ci,
  `role` enum('CUSTOMER','ADMIN') COLLATE utf8mb4_unicode_ci DEFAULT 'CUSTOMER',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Đang đổ dữ liệu cho bảng `users`
--

INSERT INTO `users` (`id`, `full_name`, `email`, `PASSWORD`, `phone`, `address`, `role`, `created_at`) VALUES
(1, 'Admin Plants', 'admin@plantsshop.vn', '123456', '0977975852', '15 Lương Văn Can, TP. Huế', 'ADMIN', '2026-11-16 03:39:22'),
(2, 'Nguyễn Minh Anh', 'khachhang@gmail.com', '123456', '0987654321', '45 Lê Lợi, TP. Huế', 'CUSTOMER', '2026-11-16 03:39:22'),
(3, 'Trần Huyền Yến Vy', 'vytran112@gmail.com', 'vytran112', '0936455096', '15 Lương Văn Can, thành phố Huế', 'CUSTOMER', '2026-11-20 03:46:44'),
(4, 'mi Micro', 'hhotrung739@gmail.com', 'trungdk1324', '0977975852', '15 Lương Văn Can, TP Huế', 'CUSTOMER', '2026-11-28 14:47:42');

--
-- Chỉ mục cho các bảng đã đổ
--

--
-- Chỉ mục cho bảng `categories`
--
ALTER TABLE `categories`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `slug` (`slug`);

--
-- Chỉ mục cho bảng `orders`
--
ALTER TABLE `orders`
  ADD PRIMARY KEY (`id`),
  ADD KEY `user_id` (`user_id`);

--
-- Chỉ mục cho bảng `order_details`
--
ALTER TABLE `order_details`
  ADD PRIMARY KEY (`id`),
  ADD KEY `order_id` (`order_id`),
  ADD KEY `product_id` (`product_id`);

--
-- Chỉ mục cho bảng `products`
--
ALTER TABLE `products`
  ADD PRIMARY KEY (`id`),
  ADD KEY `category_id` (`category_id`);

--
-- Chỉ mục cho bảng `users`
--
ALTER TABLE `users`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `email` (`email`);

--
-- AUTO_INCREMENT cho các bảng đã đổ
--

--
-- AUTO_INCREMENT cho bảng `categories`
--
ALTER TABLE `categories`
  MODIFY `id` int NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=6;

--
-- AUTO_INCREMENT cho bảng `orders`
--
ALTER TABLE `orders`
  MODIFY `id` int NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=12;

--
-- AUTO_INCREMENT cho bảng `order_details`
--
ALTER TABLE `order_details`
  MODIFY `id` int NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=12;

--
-- AUTO_INCREMENT cho bảng `products`
--
ALTER TABLE `products`
  MODIFY `id` int NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=58;

--
-- AUTO_INCREMENT cho bảng `users`
--
ALTER TABLE `users`
  MODIFY `id` int NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=5;

--
-- Các ràng buộc cho các bảng đã đổ
--

--
-- Các ràng buộc cho bảng `orders`
--
ALTER TABLE `orders`
  ADD CONSTRAINT `orders_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE SET NULL;

--
-- Các ràng buộc cho bảng `order_details`
--
ALTER TABLE `order_details`
  ADD CONSTRAINT `order_details_ibfk_1` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`) ON DELETE CASCADE,
  ADD CONSTRAINT `order_details_ibfk_2` FOREIGN KEY (`product_id`) REFERENCES `products` (`id`) ON DELETE CASCADE;

--
-- Các ràng buộc cho bảng `products`
--
ALTER TABLE `products`
  ADD CONSTRAINT `products_ibfk_1` FOREIGN KEY (`category_id`) REFERENCES `categories` (`id`) ON DELETE CASCADE;
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
