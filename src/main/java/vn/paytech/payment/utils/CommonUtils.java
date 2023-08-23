package vn.paytech.payment.utils;

import java.util.UUID;

public class CommonUtils {

	public static String getNumericUUID() {
		UUID uuid = UUID.randomUUID();
        long mostSigBits = uuid.getMostSignificantBits();
        long leastSigBits = uuid.getLeastSignificantBits();
        long numericValue = (mostSigBits & Long.MAX_VALUE) ^ (leastSigBits & Long.MAX_VALUE);
        return String.valueOf(numericValue);
	}
	
}
