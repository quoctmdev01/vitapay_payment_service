package vn.paytech.provider.gateway.io;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class QRCodeEMoneyRequest {
	String bankId;
	String accountId;
	Long amount;
	String message;
	String guid;
	String serviceCode;
	String transactionCurrency;
	String countryCode;
	String barCodeFormat;
	String width;
	String height;
	
	public QRCodeEMoneyRequest(String bankId, String accountId, Long amount, String message, String guid, String serviceCode, String transactionCurrency, String countryCode, String barCodeFormat, String width, String height) {
        this.bankId = bankId;
        this.accountId = accountId;
        this.amount = amount;
        this.message = message;
        this.guid = guid;
        this.serviceCode = serviceCode;
        this.transactionCurrency = transactionCurrency;
        this.countryCode = countryCode;
        this.barCodeFormat = barCodeFormat;
        this.width = width;
        this.height = height;
    }
	
	public String toQueryString() {
	    StringBuilder sb = new StringBuilder();
	    try {
	        sb.append(URLEncoder.encode("bankId", "UTF-8")).append("=").append(URLEncoder.encode(bankId, "UTF-8"));
	        sb.append("&").append(URLEncoder.encode("accountId", "UTF-8")).append("=").append(URLEncoder.encode(accountId, "UTF-8"));
	        sb.append("&").append(URLEncoder.encode("amount", "UTF-8")).append("=").append(amount);
	        sb.append("&").append(URLEncoder.encode("message", "UTF-8")).append("=").append(URLEncoder.encode(message, "UTF-8"));
	        sb.append("&").append(URLEncoder.encode("guid", "UTF-8")).append("=").append(URLEncoder.encode(guid, "UTF-8"));
	        sb.append("&").append(URLEncoder.encode("serviceCode", "UTF-8")).append("=").append(URLEncoder.encode(serviceCode, "UTF-8"));
	        sb.append("&").append(URLEncoder.encode("transactionCurrency", "UTF-8")).append("=").append(URLEncoder.encode(transactionCurrency, "UTF-8"));
	        sb.append("&").append(URLEncoder.encode("countryCode", "UTF-8")).append("=").append(URLEncoder.encode(countryCode, "UTF-8"));
	        sb.append("&").append(URLEncoder.encode("barCodeFormat", "UTF-8")).append("=").append(URLEncoder.encode(barCodeFormat, "UTF-8"));
	        sb.append("&").append(URLEncoder.encode("width", "UTF-8")).append("=").append(URLEncoder.encode(width, "UTF-8"));
	        sb.append("&").append(URLEncoder.encode("height", "UTF-8")).append("=").append(URLEncoder.encode(height, "UTF-8"));
	    } catch (UnsupportedEncodingException e) {
	    	e.printStackTrace();
	        return null;
	    }
	    return sb.toString();
	}

}
