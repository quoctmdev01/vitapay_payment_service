package vn.paytech.payment.common;

public class JCode {

	public static enum CommonCode implements ServiceResponseCode {
		OK("000"), ACCESS_DENY("001"), REQUEST_INVALID("002"), NOT_FOUND("003"), CONFLICT("004"), PROCESSING("005"),
		SIGN_INVALID("006"), CONTACT_CUSTOMER_SUPPORT("008"), FEATURE_NOT_AVAILABLE("009"), TIMEOUT("098"),
		TRACE_ID_CONFLICT("010"), TRACE_ID_NOT_FOUND("011"), SIGN_EXPIRED("012"), SYSTEM_ERROR("099"),;

		private final String code;

		private CommonCode(String code) {
			this.code = code;
		}

		@Override
		public String getCode() {
			return code;
		}

		@Override
		public String getName() {
			return this.name();
		}

	}

	public static enum PaymentCode implements ServiceResponseCode {
		VA_QRCODE_CREATE_FAILED("2001"), VA_CREATE_FAILED("2002"), QRCODE_CREATE_FAILED("2003"),
		PAYMENT_NOT_FOUND("2004"), PAYMENT_STATUS_APPROVED("2005"), VA_QRCODE_CREATE_PENDING("2006"),
		TXN_UPDATE_PENDING_START("2007"), TXN_UPDATE_PENDING_SUCCESS("2008"), TXN_UPDATE_PENDING_FAILED("2009"),
		TXN_PENDING("2010"), ORDER_PENDING("2011"), AMOUNT_INVALID("2012"), PAYMENT_STATUS_INVALID("2013"),
		PAYMENT_UPDATE_STATUS_FAILED("2014"), IPN_ACCOUNT_NUMBER_INVALID("2015"), OVERDUE_PAYMENT("2016"),
		ORDER_CANCELLED("2017");

		private final String code;

		private PaymentCode(String code) {
			this.code = code;
		}

		@Override
		public String getCode() {
			return code;
		}

		@Override
		public String getName() {
			return this.name();
		}

	}

	public static enum TransactionCode implements ServiceResponseCode {
		TRANSACTION_NOT_FOUND("3001"), TRANSACTION_UPDATE_STATUS_FAILED("3002"), TRANSACTION_NOT_APPROVED("3003"),
		TRANSACTION_STATUS_INVALID("3004");

		private final String code;

		private TransactionCode(String code) {
			this.code = code;
		}

		@Override
		public String getCode() {
			return code;
		}

		@Override
		public String getName() {
			return this.name();
		}

	}

	// 3xx
	public static enum BankCode implements ServiceResponseCode {
		BANK_CODE_INVALD("301"), BANK_NOT_SUPPORT("302"), BANK_ERROR("303"), BANK_MSG("304"), CARD_BANK_INVALID("305"),
		CARD_NOT_DOMESTIC("306"), CARD_LENGTH_INVALID("307"), CARD_DATE_INVALID("308"), OTP_RETYPE("309"),
		CARD_HOLDER_NAME_CONTAINS_SPECIAL_CHARACTERS("310"), CARD_INFO_INVALID("311"), BANK_INACTIVE_DEPOSIT("312"),
		CARD_TIN_DUNG_QUOC_TE_NOT_SUPPORT("313"),

		OTP_INVALID_BACK_TO_CREATE_TRANSACTION("399");

		public final String code;

		BankCode(String code) {
			this.code = code;
		}

		@Override
		public String getCode() {
			return this.code;
		}

		@Override
		public String getName() {
			return this.name();
		}
	}

	public static enum MerchantCode implements ServiceResponseCode {
		MERCHANT_NAME_INVALID("401"), MERCHANT_CODE_INVALID("402"), INVOICE_PAID("403"), MERCHANT_ERROR("404"),
		PHONE_INVALID("405"), TRANSACTION_STATUS_INVALID("406"), GIFTCODE_LOCKED("407"), GIFTCODE_NOTFOUND("408"),
		EVN_HN_OVER_PAYMENT_LIMIT("409"), IMEDIA_TOPUP_ERROR("410"), SYSTEM_MAINTAIN("411"), TELCO_MAINTAIN("412"),
		INVOICE_EXPIRED("413"), TRANSACTION_NOT_PROCESS("414"), TRANSACTION_DUPLICATE("415"), MERCHANT_TIMEOUT("416"),
		BALANCE_NOT_ENOUGH("417"), SERVICE_NOT_SUPPORT("418"), TRANSACTION_FAILED("419"),
		MERCHANT_CUSTOMER_NOT_FOUND("420"), MERCHANT_PENDING("421"), INVOICE_NOTFOUND("422"),
		MERCHANT_CUSTOMER_INVALID("423"), GIFTCODE_NOT_VALID("424"),

		BACK_TO_CREATE_TRANSACTION("499");

		private final String code;

		private MerchantCode(String code) {
			this.code = code;
		}

		@Override
		public String getCode() {
			return code;
		}

		@Override
		public String getName() {
			return this.name();
		}
	}

	public static enum EvnSpcProviderCode implements ServiceResponseCode {
		CANCEL_FAILED_BY_TIME_INVALID("701"),;

		private final String code;

		private EvnSpcProviderCode(String code) {
			this.code = code;
		}

		@Override
		public String getCode() {
			return code;
		}

		@Override
		public String getName() {
			return this.name();
		}

	}

	public static enum EvnCode implements ServiceResponseCode {
		EVN_ONLY_CANCEL_ELECTRIC("1001"), EVN_MGR_CODE_DOES_NOT_MATCH("1002"),
		EVN_INVOICE_PAID_BY_OTHER_PROVIDER("1003"), EVN_INVOICE_DEBT_CANCELED("1004"),;

		private final String code;

		private EvnCode(String code) {
			this.code = code;
		}

		@Override
		public String getCode() {
			return code;
		}

		@Override
		public String getName() {
			return this.name();
		}

	}

	// @formatter:off
	public static enum ProviderCode implements ServiceResponseCode {
		PROVIDER_NOT_FOUND("601"), PROVIDER_RESPONSE_ERROR("602"), PROVIDER_FAILED_RESULT("603"),
		PROVIDER_INVOICE_NOT_FOUND("604"), PROVIDER_AMOUNT_INVALID("605"), PROVIDER_PENDING_RESULT("606"),
		PROVIDER_FAILED_CAN_RETRY("607"), PROVIDER_FAILED_OVER_BALANCE_LIMIT("608"),
		PROVIDER_THUE_BAO_KHOA_NAP_THE("609"), PROVIDER_CONNECT_TIMEOUT("610"), PROVIDER_TELCO_ERROR("611"), // Lỗi nhà mạng, nạp tiền thất bại
		PROVIDER_ERROR_CAUSE_POSTPAID("612"), // thuê bao trả sau, nạp tiền thất bại
		PROVIDER_ERROR_CAUSE_NEW_THUE_BAO("613"), // Thuê bao mới kích hoạt, nạp tiền thất bại
		PROVIDER_ERROR_CAUSE_LOCKED_THUE_BAO("614"), // Thuê bao bị khóa, nạp tiền thất bại
		PROVIDER_ERROR_CAUSE_INVALID_THUE_BAO("615"), // Thuê bao không hợp lệ, nạp tiền thất bại
		;

		private final String code;

		private ProviderCode(String code) {
			this.code = code;
		}

		@Override
		public String getCode() {
			return code;
		}

		@Override
		public String getName() {
			return this.name();
		}

	}
	// @formatter:on

	public static enum OrderType {
		PAYMENT, AUTO_PAYMENT;

		private OrderType() {
		}
	}

	public static enum OrderCode implements ServiceResponseCode {
		ORDER_STATUS_APPROVED("501"), ORDER_NOT_FOUND("504"), BILL_NOT_FOUND("505"), ORDER_STATUS_INVALID("506");

		private final String code;

		private OrderCode(String code) {
			this.code = code;
		}

		@Override
		public String getCode() {
			return code;
		}

		@Override
		public String getName() {
			return this.name();
		}

	}

	public static enum InvoiceCode implements ServiceResponseCode {
		INVOICE_STATUS_NOT_APPROVED("801");

		private final String code;

		private InvoiceCode(String code) {
			this.code = code;
		}

		@Override
		public String getCode() {
			return code;
		}

		@Override
		public String getName() {
			return this.name();
		}

	}

	public static enum TraceCode implements ServiceResponseCode {
		TRACE_NOT_FOUND("901"),;

		private final String code;

		private TraceCode(String code) {
			this.code = code;
		}

		@Override
		public String getCode() {
			return code;
		}

		@Override
		public String getName() {
			return this.name();
		}

	}

	public static enum WalletCode implements ServiceResponseCode {
		NOT_ENOUGHT_BALANCE("201"), EXCEED_LIMIT("202"), AMOUNT_MIN_INVALID("203"),
		DEPOSIT_OR_WITHDRAW_EXCEED_LIMIT_AMOUNT_PER_TRANSACTION("205"),
		DEPOSIT_OR_WITHDRAW_EXCEED_LIMIT_AMOUNT_PER_TRANSACTION_INTIME("206"),
		DEPOSIT_EXCEED_LIMIT_COUNTER_PER_TRANSACTION("207"), TOTAL_DEPOSIT_EXCEED_LIMIT_AMOUNT_PER_DAY("208"),
		TOTAL_DEPOSIT_EXCEED_LIMIT_AMOUNT_INTIME("209"), WITHDRAW_EXCEED_LIMIT_COUNTER_PER_TRANSACTION("210"),
		MINIUM_AMOUNT_PER_TRANSACTION("211"), USER_NOT_LINK_BANK("212"), TRANSACTION_PENDING("213"),
		TRANSACTION_TYPE_INVALID("214"), TRANSACTION_TRANSFER_TO_PAYTECH_ERROR("215"),
		TRANSACTION_AMOUNT_INVALID("216"), TRANSACTION_STATUS_APPROVED("217"), TRANSFER_UNKNOWN_PHONE("218"),
		USER_NOT_AUTH("219"), REQUEST_INVALID("220"), TRANSACTION_ERROR("221"), TRANSACTION_STATUS_INVALID("222"),
		TRANSACTION_NOT_FOUND("223"), TRANSACTION_PIN_INVALID("224"), TRANSACTION_PIN_INVALID_WARNING("225"),
		TRANSACTION_PIN_INVALID_LOECKED("226"), TOTAL_WITHDRAW_EXCEED_LIMIT_AMOUNT_PER_DAY("227"),
		TOTAL_WITHDRAW_EXCEED_LIMIT_AMOUNT_INTIME("228"), TRANSFER_EXCEED_LIMIT_COUNTER_PER_TRANSACTION("229"),
		TOTAL_TRANSFER_EXCEED_LIMIT_AMOUNT_PER_DAY("230"), TOTAL_TRANSFER_EXCEED_LIMIT_AMOUNT_INTIME("231"),
		PAYMENT_EXCEED_LIMIT_AMOUNT_PER_TRANSACTION("232"), PAYMENT_EXCEED_LIMIT_AMOUNT_PER_DAY("233"),
		TOTAL_ALL_TRANSACTION_EXCEED_LIMIT_AMOUNT_PER_DAY("234"),
		TOTAL_ALL_TRANSACTION_EXCEED_LIMIT_AMOUNT_INTIME("235"),
		TOTAL_ALL_TRANSACTION_EXCEED_LIMIT_AMOUNT_PER_MONTHLY("236"),
		DEPOSIT_OR_WITHDRAW_EXCEED_LIMIT_AMOUNT_IN_24HOURS("237"), TOTAL_DEPOSIT_EXCEED_LIMIT_AMOUNT_IN_24HOURS("238"),
		TOTAL_WITHDRAW_EXCEED_LIMIT_AMOUNT_IN_24HOURS("239"), TOTAL_TRANSFER_EXCEED_LIMIT_AMOUNT_IN_24HOURS("240"),
		TOTAL_PAYMENT_EXCEED_LIMIT_AMOUNT_IN_24HOURS("241"),
		TOTAL_ALL_TRANSACTION_EXCEED_LIMIT_AMOUNT_IN_24HOURS("242"), ORDER_NOT_FOUND("243"),
		DEPOSIT_EXCEED_LIMIT_COUNTER_PER_DAY_TRANSACTION("245"),
		TOTAL_WITHDRAW_TRANSACTION_EXCEED_LIMIT_AMOUNT_PER_MONTHLY("246"), VOUCHER_LOCKED("247"),

		INVOICE_SERVICE_CONNECTION_TIMEOUT("250"), INVOICE_SERVICE_PENDING_RESULT("251"),
		INVOICE_SERVICE_FAILED_RESULT("252"), INVOICE_SERVICE_UNDEFINED_RESULT("252"),

		DUPLICATE_REQUEST("253"), DUPLICATE_PAYMENT("254"),

		BACK_TO_CREATE_TRANSACTION("299");

		private final String code;

		private WalletCode(String code) {
			this.code = code;
		}

		@Override
		public String getCode() {
			return code;
		}

		@Override
		public String getName() {
			return this.name();
		}

	}

	public static enum PaymentResultCode implements ServiceResponseCode {
		OK("000", "Thanh toán thành công."), PENDING("001", "Giao dịch đang được xử lý."), FAILED("002", "Giao dịch thất bại."), AMOUNT_INVALID("003", "Giao dịch sai số tiền."), OVERDUE_PAYMENT("006", "Giao dịch thanh toán quá hạn.");

		private final String code;
		private final String description;

		private PaymentResultCode(String code, String description) {
			this.code = code;
			this.description = description;
		}

		@Override
		public String getCode() {
			return code;
		}

		@Override
		public String getName() {
			return this.name();
		}
		
		public String getDescription() {
			return description;
		}
	}

	public static enum PromotionCode implements ServiceResponseCode {
		CANNOT_LOCK_VOUCHER("2000"), VOUCHER_NOT_LOCKED("2001"), VOUCHER_ALREADY_CONSUMED("2002"),
		TRANS_ID_NOT_CORRECT("2003"), TRANS_IS_PROCESSING("2004"), VOUCHER_NOT_ISSUED("2005"),
		VOUCHER_IS_EVICTED("2006"), UUID_EXISTS("2007"), UUID_NOT_FOUND("2008"), VOUCHER_IN_USED("2009"),
		TRANSACTION_HAS_NO_VOUCHER("2010"), VOUCHER_IS_NOT_GENERATED("2011"), PARTNER_IS_NOT_CORRECT("2012"),
		VOUCHER_EXPIRED("2013"), EXPIRED_TIME_NOT_VALID("2014"), UUID_ALREADY_DONE("2015"), PAYER_ID_NOT_MATCH("2016"),
		VOUCHER_CODE_NOT_MATCH("2699"), DATA_NULL("2799"), DATA_INVALID("2899"), STATUS_UNKNOWN("2999"),;

		public final String code;

		PromotionCode(String code) {
			this.code = code;
		}

		@Override
		public String getCode() {
			return null;
		}

		@Override
		public String getName() {
			// TODO Auto-generated method stub
			return null;
		}
	}

}