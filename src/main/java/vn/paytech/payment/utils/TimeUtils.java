package vn.paytech.payment.utils;

import java.util.Calendar;
import java.util.Date;

public class TimeUtils {

	/**
	 * Trả về Date đã được làm tròn xuống mốc 15 phút (0, 15, 30, 45)
	 */
	public static Date floorToQuarter(Date date) {
		Calendar cal = Calendar.getInstance();
		cal.setTime(date);

		int minute = cal.get(Calendar.MINUTE);
		int newMinute = (minute / 15) * 15;

		cal.set(Calendar.MINUTE, newMinute);
		cal.set(Calendar.SECOND, 0);
		cal.set(Calendar.MILLISECOND, 0);

		return cal.getTime();
	}
	
    public static boolean isExactTime(Date date, int hourOfDay, int minute) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        return cal.get(Calendar.HOUR_OF_DAY) == hourOfDay
            && cal.get(Calendar.MINUTE)     == minute;
    }
	
}
