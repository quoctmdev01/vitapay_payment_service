package vn.paytech.provider.gateway.io.emoney;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import com.fasterxml.jackson.annotation.JsonInclude;

@Getter
@Setter
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class QRCodeEMoneyRequest {
	String function;		//	000110
	String mappingId;		//	Username or transactionId in partner system
	String type;			//	[NO | ONLY | MANY]
	Long amount;			//	Option
	String issuerId;		//	[TCB | MSB]
	String memo;			//	Option
	String fullname;		//	Required
	String email;			//	Option 
	String phoneNumber;		//	Option 
	String idNo;			//	Option, CitizenId 
	String beginAt;
	String endAt;
	
	public MultiValueMap<String, String> convertToMultiValueMap() {
        MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
        
        map.add("function", this.function);
        map.add("mappingId", this.mappingId);
        map.add("type", this.type);
        map.add("amount", String.valueOf(this.amount));
        map.add("issuerId", this.issuerId);
        map.add("memo", this.memo);
        map.add("fullname", this.fullname);
        map.add("email", this.email);
        map.add("phoneNumber", this.phoneNumber);
        map.add("idNo", this.idNo);
        map.add("beginAt", this.beginAt);
        map.add("endAt", this.endAt);
        
        return map;
    }
	
//	public String toQueryString() {
//	    StringBuilder sb = new StringBuilder();
//	    try {
//	        sb.append(URLEncoder.encode("bankId", "UTF-8")).append("=").append(URLEncoder.encode(bankId, "UTF-8"));
//	        sb.append("&").append(URLEncoder.encode("accountId", "UTF-8")).append("=").append(URLEncoder.encode(accountId, "UTF-8"));
//	        sb.append("&").append(URLEncoder.encode("amount", "UTF-8")).append("=").append(amount);
//	        sb.append("&").append(URLEncoder.encode("message", "UTF-8")).append("=").append(URLEncoder.encode(message, "UTF-8"));
//	        sb.append("&").append(URLEncoder.encode("guid", "UTF-8")).append("=").append(URLEncoder.encode(guid, "UTF-8"));
//	        sb.append("&").append(URLEncoder.encode("serviceCode", "UTF-8")).append("=").append(URLEncoder.encode(serviceCode, "UTF-8"));
//	        sb.append("&").append(URLEncoder.encode("transactionCurrency", "UTF-8")).append("=").append(URLEncoder.encode(transactionCurrency, "UTF-8"));
//	        sb.append("&").append(URLEncoder.encode("countryCode", "UTF-8")).append("=").append(URLEncoder.encode(countryCode, "UTF-8"));
//	        sb.append("&").append(URLEncoder.encode("barCodeFormat", "UTF-8")).append("=").append(URLEncoder.encode(barCodeFormat, "UTF-8"));
//	        sb.append("&").append(URLEncoder.encode("width", "UTF-8")).append("=").append(URLEncoder.encode(width, "UTF-8"));
//	        sb.append("&").append(URLEncoder.encode("height", "UTF-8")).append("=").append(URLEncoder.encode(height, "UTF-8"));
//	    } catch (UnsupportedEncodingException e) {
//	    	e.printStackTrace();
//	        return null;
//	    }
//	    return sb.toString();
//	}

}
