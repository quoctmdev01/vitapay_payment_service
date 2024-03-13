package vn.paytech.payment.io.mpgs;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(Include.NON_NULL)
public class SessionDto {

	String aes256Key;
	String authenticationLimit;
	String id;
	String updateStatus;
	String version;

	public SessionDto(String id) {
		this.id = id;
	}

}
