package vn.paytech.payment.common;

import lombok.Getter;
import vn.paytech.payment.service.tokenization.InternationCardTokenFacade;
import vn.paytech.payment.service.tokenization.NapasTokenFacade;
import vn.paytech.payment.service.tokenization.TokenFacade;

public class JConstants {
	public static final String WATER = "WATER";
	public static final String EVN = "EVN";
	public static final String FINVIET_EVN = "FinvietEvn";
	public static final String EVN_HN = "EVNHaNoi";
	public static final String FINVIET_WATER = "FinvietWater";
	public static final String FINVIET_INTERNET = "FinvietInternet";

	public static final String TOPUP = "TOPUP";
	public static final String TOPUP_DATA = "TOPUPDATA";

	public static final String XPAY = "xpay";
	public static final String IMEDIA = "imedia";

	public static final String EPOINT = "EPOINT";
	public static final String MYPOINT = "MYPOINT";
	public static final String TELLER_V2 = "TELLER_V2";
	public static final String TEST = "TEST";

	public static final Long PAYTECH_USER_ID = 99l;

	public static int HOUR_LOCAL = 7;

	public static final String UTC_FORMAT = "yyyy-MM-dd'T'HH:mm:ss'Z'";
	public static final String GLOBAL_FORMAT = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'";
	public static final String UTC = "yyyyMMdd'T'HHmmss'Z'";
	public static final String MMddHHmm = "MMddHHmm";
	public static final String yyyyMMddHHmmss = "yyyyMMddHHmmss";
	public static final String ssmmHHddMMyyyy = "ssmmHHddMMyyyy";
	// 20210120T092414Z
	public static final String DATE_FORMAT = "yyyy-MM-dd HH:mm:ss";
	public static final String TIME_FORMAT = "dd-MM-yyyy HH:mm:ss";
	public static final String UI_FORMAT = "dd/MM HH:mm";
	public static final String DDMM = "dd-MM";
	public static final String HHmm = "HH:mm";
	public static final String yyMMdd = "yyMMdd";
	public static final String TID = "yyMMddHHmm";
	public static final String YYYYMMDD = "yyyyMMdd";
	public static final String YYMMDDHHmm = "yyMMddHHmm";
	public static final String YYYY_MM_DD = "yyyy-MM-dd";
	public static final String YYYY_MM_DD_HH_mm_ss = "yyyy-MM-dd HH:mm:ss";
	public static final String YYYY_MM = "yyyy-MM";
	public static final String MM_YYYY = "MM-yyyy";
	public static final String YYYYMM = "yyyyMM";
	public static final String YYYYMMDDHHmmss = "yyyy/MM/dd HH:mm:ss";
	public static final String DDMMYYYYHHmmss = "dd/MM/yyyy HH:mm:ss";
	public static final String DDMMYYYY = "dd/MM/yyyy";
	public static final String HHmmYYYYMMDD = "HH:mm yyyy-MM-dd";
	public static final String DD_MM_YYYY = "dd-MM-yyyy";
	public static final String DD_MM_YY = "dd/MM/yy";
	public static final String yyMMddHHmm = "yyMMddHHmm";
	public static final String TIME_ZONE = "yyyy-MM-dd'T'HH:mm:ss";// 2017-07-27T06:43:04.541-07:00
	public static final String HHmmssSSSddMMyyyy = "HHmmssSSSddMMyyyy";
	public static final String MMddHHmmss = "MMddHHmmss";

	public enum TopupAccountType {
		PREPAID, POSTPAID
	}

	public enum Env {
		local, dev, stg, prod,

	}

	public static enum FormatType {
		BILLID, CURRENCY, STRING, NUMBER, DATE, FEE
	}

	public enum Telco {
		Viettel, Vinaphone, Mobifone, Vietnamobile, VNmobile, Gmobile
	}

	public static enum ChannelType {
		EPOINT("EPOINT"), AUTO("AUTO"), DEFAULT("DEFAULT");

		public final String value;

		ChannelType(String value) {
			this.value = value;
		}
	}

	public static enum Regex {
		PHONE_NUMBER("KHỞI TẠO"), FULL_NAME("[^(\\'\\\"@#%^&*=)+{<?>}]{1,}"),
		EMAIL("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$");

		public final String value;

		Regex(String value) {
			this.value = value;
		}
	}

	public static enum OrderStatus {
		CREATED("KHỞI TẠO"), PENDING("KHỞI TẠO"), APPROVED("CHẤP NHẬN"), COMPLETED("HOÀN THÀNH"), FAILED("FAILED"),
		NOT_FOUND("Không tìm thấy order"), TIMEOUT("TIMEOUT"), QRCODE_TIMEOUT("QRCODE_TIMEOUT"),
		CANCEL_BY_WEBVIEW_USER("CANCEL_BY_WEBVIEW_USER");

		public final String value;

		OrderStatus(String value) {
			this.value = value;
		}
	}

	public static enum PaymentStatus {
		CREATED("KHỞI TẠO"), REDIRECT("CHUYỂN TIẾP"), APPROVED("CHẤP NHẬN"), COMPLETED("HOÀN THÀNH"), FAILED("FAILED"),
		PROCESSING("PROCESSING"), PENDING("PENDING"), LINKED("ĐÃ LIÊN KẾT"), INIT_LINK("TẠO LIÊN KẾT"),
		OTP("CONFIRM OTP"), BLOCK("BLOCK"), CONFIRMED("CONFIRMED"), PASSWORD("PASSWORD"), SETTLED("SETTLED"),
		AUTHORIZING("AUTHORIZING"), AUTHORIZED("AUTHORIZED"), REFUNDED("HOÀN TIỀN"), UNLINK("HỦY LIÊN KẾT"),
		REFUND_PENDING("Đang chờ hoàn tiền"), VA_QRCODE_CREATE_PENDING("Đang chờ tạo VA và QRCode"),
		VA_CREATE_FAILED("Lỗi tạo VA"), QRCODE_CREATE_FAILED("Lỗi tạo QRCode"),
		VA_QRCODE_CREATED_SUCCESS("Khởi tạo VA và QRCode thành công"),
		TXN_UPDATE_PENDING_START("Chuẩn bị update Transaction sang Pending"),
		TXN_UPDATE_PENDING_SUCCESS("Update Transaction sang Pending thành công"),
		TXN_UPDATE_PENDING_FAILED("Update Transaction sang Pending thất bại"), TXN_PENDING("Giao dịch đang chờ xử lý"),
		ORDER_PENDING("Đơn hàng đang chờ xử lý"), AMOUNT_INVALID("Số tiền không khớp"),
		DUPLICATE_PAYMENT("Thanh toán trùng"), IPN_ACCOUNT_NUMBER_INVALID("Số tài khoản không hợp lệ"),
		OVERDUE("Quá hạn thanh toán"), ORDER_CANCELLED("ORDER_CANCELLED"), PENDING_MPGS("PENDING_MPGS"), REQUIRE_AUTHORIZE("REQUIRE_AUTHORIZE");

		public final String value;

		PaymentStatus(String value) {
			this.value = value;
		}
	}

	public static enum TransactionType {
		TRANSFER("Chuyển tiền"), WITHDRAW("Rút tiền"), FEE("Phí Rút tiền"), REFUND_FEE("Phí hoàn hủy"),
		REFUND_PARTIAL("REFUND_PARTIAL"), REFUND("Hoàn tiền"), DEPOSIT("Nạp tiền"), NAPAS("NAPAS"),
		PAYMENT("Thanh toán"), TOPUP("Nạp tiền điện thoại"), CASH("GD tiền mặt"), LINK_BANK("Liên kết"),
		UNLINK_BANK("Hủy liên kết"), RELEASE("Nạp toup"), CARD("GD thẻ"), RECEIVE_TRANSFER("Nhận tiền"),
		ALL("Tất cả giao dịch"), REGISTER_PAYMENT_ONLINE("Đăng ký thanh toán trực tuyến"); // danh cho
		// kiểm tra
		// điều kiện
		// thanh toán
		// (hạn mức)

		public final String value;

		TransactionType(String value) {
			this.value = value;
		}
	}

	public static enum TransactionStatus {
		CREATED("KHỞI TẠO"), REDIRECT("CHUYỂN TIẾP"), APPROVED("CHẤP NHẬN"), COMPLETED("HOÀN THÀNH"), FAILED("FAILED"),
		PROCESSING("PROCESSING"), PENDING("PENDING"), LINKED("ĐÃ LIÊN KẾT"), INIT_LINK("TẠO LIÊN KẾT"),
		OTP("CONFIRM OTP"), BLOCK("BLOCK"), CONFIRMED("CONFIRMED"), PASSWORD("PASSWORD"), SETTLED("SETTLED"),
		AUTHORIZING("AUTHORIZING"), AUTHORIZED("AUTHORIZED"), REFUNDED("HOÀN TIỀN"), UNLINK("HỦY LIÊN KẾT"),
		REFUND_PENDING("Đang chờ hoàn tiền"), CANCELED("CANCELED"), REQUIRE_AUTHORIZE("REQUIRE_AUTHORIZE");

		public final String value;

		TransactionStatus(String value) {
			this.value = value;
		}
	}

	public static enum InvoiceStatus {
		CREATED("KHỞI TẠO"), REDIRECT("CHUYỂN TIẾP"), APPROVED("CHẤP NHẬN"), COMPLETED("HOÀN THÀNH"), FAILED("FAILED"),
		PROCESSING("PROCESSING"), PENDING("PENDING"), LINKED("ĐÃ LIÊN KẾT"), INIT_LINK("TẠO LIÊN KẾT"),
		OTP("CONFIRM OTP"), BLOCK("BLOCK"), CONFIRMED("CONFIRMED"), PASSWORD("PASSWORD"), SETTLED("SETTLED"),
		AUTHORIZING("AUTHORIZING"), AUTHORIZED("AUTHORIZED"), REFUNDED("HOÀN TIỀN"), UNLINK("HỦY LIÊN KẾT"),
		REFUND_PENDING("Đang chờ hoàn tiền");

		public final String value;

		InvoiceStatus(String value) {
			this.value = value;
		}
	}

	@Getter
	public static enum Status {
		INIT("INIT"), INACTIVE("CHƯA KÍCH HOẠT"), ACTIVE("ĐANG HOẠT ĐỘNG"), UNVERIFY("CHƯA XÁC THỰC"),
		// WAITINGTOVERIFY("CHỜ XÁC THỰC"),
		VERIFIED("ĐÃ XÁC THỰC"), BLOCK("KHÓA"), SUCCESS("THÀNH CÔNG"), ERROR("LỖI"),

		MAINTAIN("Bảo trì");

		public final String value;

		Status(String value) {
			this.value = value;
		}

		private String key;

		public String getKey() {
			return this.key;
		}

		public String toString() {
			return this.key;
		}

		public String getValue() {
			return this.value;
		}

	}

	public static enum RoutingStatus {
		INACTIVE(0), ACTIVE(1), MAINTAIN(2);

		public final int value;

		RoutingStatus(int value) {
			this.value = value;
		}
	}

	public static enum TransactionRefundStatus {

		/**
		 * Khởi tạo
		 */
		CREATED,

		/**
		 * Đang hủy hóa đơn
		 */
		CONFIRMED,

		/**
		 * Đang hủy với bank
		 */
		PENDING,

		/**
		 * Chờ reject
		 */
		REJECTING,

		/**
		 * Chờ nhận kq hủy gd qua bank
		 */
		WAITING_APPROVE,

		/**
		 * Hoàn thành
		 */
		APPROVED,

		/**
		 * Thất bại
		 */
		FAILED,

		/**
		 * Đã reject
		 */
		REJECTED,

		/**
		 * Kq hủy gd qua bank thất bại
		 */
		REFUSE;

	}

	public static enum Method {
		FORM("Form input"), WEB("WebPay"), WALLET("Wallet"), CARD("CARD"), QRCODE_VA("QRCODE_VA"),
		INTERNATIONAL_CARD("INTERNATIONAL_CARD"), DOMESTIC_BANK_ACCOUNT_NUMBER("DOMESTIC_BANK_ACCOUNT_NUMBER"), ZALOPAY("ZALOPAY");

		public final String value;

		Method(String value) {
			this.value = value;
		}
	}

	public enum TransferType {
		INSTANT, PENDING, BATCH, UNDERGROUND
	}

	public enum FeeType {
		FREE, SENDER, RECEIVER,
	}

	public enum TransactionRefundType {

		/**
		 * Hoàn tiền khách hàng
		 */
		REFUND_ONLY,

		/**
		 * Hoàn tiền kháng hàng & Thu lại tiền hóa đơn
		 */
		REVERT,

		/**
		 * Hoàn tiền kháng hàng & Thu lại một phần tiền hóa đơn
		 */
		PARTIAL_REVERT,
	}

	public enum TransactionRefundScope {

		/**
		 * Hoàn tiền transaction
		 */
		ALL,

		/**
		 * Hoàn tiền & Hủy sang nhà cung cấp
		 */
		PARTIAL

	}

	public enum EMoneyConst {
		FUNCTION_REGISTER_VA_QRCODE("000110"), FUNCTION_INQUIRY_VA_QRCODE("000111"),
		FUNCTION_REFUND_VA_QRCODE("001100"), VA_QRCODE_TYPE_ONCE_LIMIT_TIME("ONLY"), VA_QRCODE_TYPE_NOLIMIT_ALL("NO"),
		VA_QRCODE_TYPE_MANY_LIMIT_TIME("MANY"), FUNCTION_IPN("IPN003");

		public final String value;

		EMoneyConst(String value) {
			this.value = value;
		}
	}

	public enum TransactionFeeConfigStatus {
		ACTIVE, INACTIVE
	}

	public enum BankIssue {
		NAPAS, MPGS, ZALOPAY;
	}

	public enum TokenType {

		DOMESTIC_CARD_TOKEN(NapasTokenFacade.class), INTERNATIONAL_CARD_TOKEN(InternationCardTokenFacade.class);

		private final Class<? extends TokenFacade> facadeClass;

		private TokenType(Class<? extends TokenFacade> facadeClass) {
			this.facadeClass = facadeClass;
		}

		public Class<? extends TokenFacade> getFacadeClass() {
			return facadeClass;
		}
	}

	public enum CardTokenStatus {
		CREATED, LINKED, INACTIVE
	}

	public enum OutboxEventStatus {
		CREATED, PENDING, COMPLETED, APPROVED, CANCELLED
	}

	public enum TransactionRefundOperation {
		VOID, REFUND
	}

	public enum MerchantInitType {
		DEFAULT, CUSTOM
	}

	public enum ProviderPromotionStatus {
		not_exist("not_exist"), generated("generated"), issued("issued"), processing("processing"),
		consumed("consumed"), evicted("evicted"), expired("expired");

		public final String value;

		private ProviderPromotionStatus(String value) {
			this.value = value;
		}
	}

	public enum PromotionStatus {
		NOT_APPLICABLE("NOT_APPLICABLE"), NOT_FOUND("NOT_FOUND"), CREATED("CREATED"), AUTHORIZED("AUTHORIZED"),
		RELOCKED_OK("RELOCKED_OK"), LOCKED("LOCKED"), APPROVED("APPROVED"), REVERTED("REVERTED"), EXPIRED("EXPIRED"),
		UNLOCKED("UNLOCKED");

		public final String value;

		private PromotionStatus(String value) {
			this.value = value;
		}
	}

	public enum Algorithm {
		MD5withRSA, SHA1withRSA,
	}

}
