package vn.paytech.payment.io.mpgs;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(Include.NON_NULL)
public class BrowserDetailsDto {

	@JsonProperty("3DSecureChallengeWindowSize")
	private String D3SecureChallengeWindowSize;
	private String acceptHeaders;
	private int colorDepth;
	private boolean javaEnabled;
	private String language;
	private int screenHeight;
	private int screenWidth;
	private int timeZone;
}
