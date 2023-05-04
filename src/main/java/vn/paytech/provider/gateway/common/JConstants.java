package vn.paytech.provider.gateway.common;

import lombok.Getter;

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
	
	public static enum OrderStatus {
		CREATED("KHỞI TẠO"), PENDING("KHỞI TẠO"), APPROVED("CHẤP NHẬN"), COMPLETED("HOÀN THÀNH"), FAILED("FAILED"), NOT_FOUND("Không tìm thấy order");
		
		public final String value;

		OrderStatus(String value) {
			this.value = value;
		}
	}
	
	public static enum TransactionStatus {
		CREATED("KHỞI TẠO"), REDIRECT("CHUYỂN TIẾP"), APPROVED("CHẤP NHẬN"), COMPLETED("HOÀN THÀNH"), FAILED("FAILED"),
		PROCESSING("PROCESSING"), PENDING("PENDING"), LINKED("ĐÃ LIÊN KẾT"), INIT_LINK("TẠO LIÊN KẾT"),
		OTP("CONFIRM OTP"), BLOCK("BLOCK"), CONFIRMED("CONFIRMED"), PASSWORD("PASSWORD"), SETTLED("SETTLED"),
		AUTHORIZING("AUTHORIZING"), AUTHORIZED("AUTHORIZED"), REFUNDED("HOÀN TIỀN"), UNLINK("HỦY LIÊN KẾT"),
		REFUND_PENDING("Đang chờ hoàn tiền");

		public final String value;

		TransactionStatus(String value) {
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
}
