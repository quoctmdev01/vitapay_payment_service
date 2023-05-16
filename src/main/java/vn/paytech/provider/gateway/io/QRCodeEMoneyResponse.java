package vn.paytech.provider.gateway.io;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class QRCodeEMoneyResponse {
	String imageBase64;
	
	public QRCodeEMoneyResponse(String imageBase64) {
        this.imageBase64 = imageBase64;
    }
}
