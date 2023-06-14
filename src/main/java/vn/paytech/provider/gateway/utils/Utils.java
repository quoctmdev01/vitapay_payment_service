package vn.paytech.provider.gateway.utils;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.text.DecimalFormat;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;

import vn.paytech.provider.gateway.common.JConstants;

public class Utils {
	protected static Logger log = LoggerFactory.getLogger(Utils.class.getName());
	
	public static boolean checkByRegex(String regex, String str) {
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(str);

        return matcher.matches();
    }
	
	public static boolean isFullname(String fullName) {
		boolean rs = false;
		String reg	=	"[^(\\'\\\"@#%^&*=)+{<?>}]{1,}";
		try{
			Pattern part = Pattern.compile(reg);
			Matcher match = part.matcher(fullName);
			rs	=	match.matches();
			if(fullName.length() < 2 || fullName.length() > 100)
				rs = false;
		}catch (Exception e) {
			rs = false;
		}
		return rs;
	}
	
	public static boolean isPhone(String inputString) {
		boolean rs = false;
		String reg	=	"^[0-9]{10}$";
		try{
			Pattern part = Pattern.compile(reg);
			Matcher match = part.matcher(inputString);
			rs	=	match.matches();
		}catch (Exception e) {
			rs = false;
		}
		return rs;
	}

	public static boolean isNotEmpty(Object str) {
		if (str == null || str.toString().trim().length() == 0 || str.toString().trim().equalsIgnoreCase("null")) {
			return false;
		} else {
			return true;
		}
	}
	
	final static String Action = "Action";
	
	public static String getBeanAction(String name) {
        name = name.toLowerCase();
        return Character.toLowerCase(name.charAt(0)) + name.substring(1) + Action;
    }

	public static String getBeanName(Class clazz) {
		String className = clazz.getSimpleName();
		return Character.toLowerCase(className.charAt(0)) + className.substring(1);
	}

	final static String Provider = "Provider";

	public static String getBeanProvider(String name) {
		name = name.toLowerCase();
		String temp = Character.toLowerCase(name.charAt(0)) + name.substring(1) + Provider;
		return temp;
	}
	
	public static String getTransactionType(Class className) {
        return className.getSimpleName().replace(Action, "").toUpperCase();
    }

	public static boolean isLocal(String env) {
		return env.contains(JConstants.Env.local.name());
	}

	public static boolean isDev(String env) {
		return env.contains(JConstants.Env.dev.name());

	}

	public static boolean isProduct(String env) {
		return env.contains(JConstants.Env.prod.name());

	}

	public static boolean isLocal(Environment env) {
		return isLocal(env.getActiveProfiles()[0]);
	}

	public static boolean isProduct(Environment env) {
		return isProduct(env.getActiveProfiles()[0]);
	}

	public static boolean isNotProduct(Environment env) {
		return !isProduct(env.getActiveProfiles()[0]);
	}

	public static boolean isDev(Environment env) {
		return isDev(env.getActiveProfiles()[0]);
	}

	public static List<String> removeDuplicateString(List<String> listWithDuplicates) {
		List<String> listWithoutDuplicates = new ArrayList<String>();
		for (String item : listWithDuplicates) {
			if (!listWithoutDuplicates.contains(item))
				listWithoutDuplicates.add(item);
		}

		return listWithoutDuplicates;
	}
	
	public static String uniqueNumeric(int pow) {
        int limit = (int) Math.pow(10, pow - 1);
        SecureRandom secureRandom;
        try {
            secureRandom = SecureRandom.getInstance("SHA1PRNG");
            int secureNumber = secureRandom.nextInt(9 * limit) + limit;
            return String.valueOf(secureNumber);
        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
            return null;
        }
    }
	
	private static final Object lock = new Object();
    private static boolean generating = false;
	public static String generateTransactionCode() throws NoSuchAlgorithmException {
        synchronized (lock) {
            while (generating) {
                try {
                    lock.wait();
                } catch (InterruptedException e) {
                    // Xử lý ngoại lệ
                    // ...
                }
            }

            generating = true;

            // Tạo chuỗi salt ngẫu nhiên
            String salt = Long.toString(Instant.now().toEpochMilli());

            // Tạo đối tượng MessageDigest với thuật toán SHA-256
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            // Tính toán mã băm từ thời gian hiện tại và salt
            byte[] hash = digest.digest((Instant.now().toString() + salt).getBytes());

            // Chuyển đổi mã băm thành chuỗi transCode có 10 ký tự bằng cách sử dụng Base64 encoding
            String transCode = Base64.getEncoder().encodeToString(hash);
            transCode = transCode.replaceAll("[^A-Za-z0-9]", ""); // Loại bỏ các ký tự đặc biệt
            transCode = transCode.substring(0, 10); // Lấy 10 ký tự đầu tiên

            generating = false;
            lock.notifyAll();

            return transCode;
        }
    }
	
	public static String generateTransactionCode(int charNum) throws NoSuchAlgorithmException {
        synchronized (lock) {
            while (generating) {
                try {
                    lock.wait();
                } catch (InterruptedException e) {
                    // Xử lý ngoại lệ
                    // ...
                }
            }

            generating = true;

            // Tạo chuỗi salt ngẫu nhiên
            String salt = Long.toString(Instant.now().toEpochMilli());

            // Tạo đối tượng MessageDigest với thuật toán SHA-256
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            // Tính toán mã băm từ thời gian hiện tại và salt
            byte[] hash = digest.digest((Instant.now().toString() + salt).getBytes());

            // Chuyển đổi mã băm thành chuỗi transCode có 10 ký tự bằng cách sử dụng Base64 encoding
            String transCode = Base64.getEncoder().encodeToString(hash);
            transCode = transCode.replaceAll("[^A-Za-z0-9]", ""); // Loại bỏ các ký tự đặc biệt
            
//            transCode = transCode.substring(0, 10); // Lấy 10 ký tự đầu tiên

            generating = false;
            lock.notifyAll();

            return transCode;
        }
    }

	public static String generateTID() {
		Long random = Long.valueOf(Utils.uniqueNumeric(5));
		return DateUtils.toDateString(JConstants.TID).substring(1) + random;
	}

	public static boolean isEmpty(CharSequence cs) {
        return cs == null || cs.length() == 0;
    }
	
	final static String Refund = "RF";
    public static String getRefundId(String id) {
        return Refund + id;
    }
    
    /**
     * Return VND: 15,000,000 đ
     *
     * @param number
     * @return
     */
    public static String VND(Long number) {
        return vnd(number) + " đ";
    }
    public static String vnd(Long number) {
        DecimalFormat df = new DecimalFormat("###,###,###");
        return df.format(number);
    }
    
    final static String Channel = "Channel";
    
    public static String getBeanChannel(String name) {
        name = name.toLowerCase();
        String channel = Character.toLowerCase(name.charAt(0)) + name.substring(1) + Channel;
        return channel;
    }

    public static String genUuid() {
		UUID uuid = UUID.randomUUID();
		return uuid.toString();
		
	}

	public static String sortByKeyData(Map<String, Object> map) {

        LinkedHashMap<String, Object> sortedMap = new LinkedHashMap<>();
        map.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .forEachOrdered(x -> sortedMap.put(x.getKey(), x.getValue()));
        String data = "";

        for (Map.Entry<String, Object> entry : sortedMap.entrySet()) {
            Object value = entry.getValue();
            if (isNotEmpty(value)) {
                data = data + value;
            }
        }

        return data;
    }
}
