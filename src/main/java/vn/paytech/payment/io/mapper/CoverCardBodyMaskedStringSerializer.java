package vn.paytech.payment.io.mapper;

import java.io.IOException;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.SerializerProvider;

/**
 * Che mã thẻ ngoại trừ 6 ký tự đầu và 4 ký tự cuối
 */
public class CoverCardBodyMaskedStringSerializer extends MaskedStringSerializer {

	@Override
	public void serialize(String value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
		gen.writeString(String.format("%s%s%s", value.substring(0, 6), getMaskedString(value.length() - 10), value.substring(value.length() - 4)));
	}

	private String getMaskedString(int length) {
		StringBuilder sb = new StringBuilder(length);
		for (int i = 0; i < length; i++) {
			sb.append('*');
		}
		return sb.toString();
	}

}
