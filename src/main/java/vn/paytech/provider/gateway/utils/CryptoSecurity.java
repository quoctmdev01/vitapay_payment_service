package vn.paytech.provider.gateway.utils;

import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import javax.xml.bind.DatatypeConverter;

public class CryptoSecurity {
    private static final String ALGORITHM = "RSA";
    private static final String ALGORITHM_SHA256_WITH_RSA = "SHA256withRSA";
    
    private String privateKeyPath;
    private String publicKeyPath;
    
    
    public CryptoSecurity(String privateKeyPath, String publicKeyPath) {
    	this.publicKeyPath = publicKeyPath;
    	this.privateKeyPath = privateKeyPath;
    }
    
    public CryptoSecurity() {
		// TODO Auto-generated constructor stub
	}

	public String bytesToHex(byte[] hash) {
        StringBuilder hexString = new StringBuilder(2 * hash.length);
        for (int i = 0; i < hash.length; i++) {
            String hex = Integer.toHexString(0xff & hash[i]);
            if(hex.length() == 1) {
                hexString.append('0');
            }
            hexString.append(hex);
        }
        return hexString.toString();
    }
    
    public String ComputeSha256Hash(String originalString) throws NoSuchAlgorithmException
    {
    	MessageDigest digest = MessageDigest.getInstance("SHA-256");
    	byte[] encodedhash = digest.digest(originalString.getBytes(StandardCharsets.UTF_8));
    	
    	return bytesToHex(encodedhash);
    }
    
    public PrivateKey getPrivateKeyFromFile() throws Exception {
//        FileInputStream keyfis = new FileInputStream(this.privateKeyPath);
        
        InputStream keyfis = CryptoSecurity.class.getClassLoader().getResourceAsStream(this.privateKeyPath);
        
        byte[] encKey = new byte[keyfis.available()];
        keyfis.read(encKey);
        keyfis.close();

        String strKey = new String(encKey);
        strKey = strKey.replace("\r", "").replace("\n", "");
        byte[] byteKey = DatatypeConverter.parseBase64Binary(strKey);// Base64.getDecoder().decode(strKey);
        
        PKCS8EncodedKeySpec pubKeySpec = new PKCS8EncodedKeySpec(byteKey);
        KeyFactory keyFactory = KeyFactory.getInstance(ALGORITHM);
        PrivateKey privateKey = keyFactory.generatePrivate(pubKeySpec);

        return privateKey;
    }
    
    public PublicKey getPublicKeyFromFile() throws Exception {
//        FileInputStream keyfis = new FileInputStream(this.publicKeyPath);
        
        InputStream keyfis = CryptoSecurity.class.getClassLoader().getResourceAsStream(this.publicKeyPath);
        
        byte[] encKey = new byte[keyfis.available()];
        keyfis.read(encKey);
        keyfis.close();

        String strKey = new String(encKey);
        strKey = strKey.replace("\r", "").replace("\n", "");
        byte[] byteKey = Base64.getDecoder().decode(strKey);

        X509EncodedKeySpec pubKeySpec = new X509EncodedKeySpec(byteKey);
        KeyFactory keyFactory = KeyFactory.getInstance(ALGORITHM);
        PublicKey publicKey = keyFactory.generatePublic(pubKeySpec);

        return publicKey;
    }

    public String GetSignature256(String data)
    {
        String strSign = "";
        try
        {
            PrivateKey privateKey = this.getPrivateKeyFromFile();
            java.security.Signature dsa = java.security.Signature.getInstance(ALGORITHM_SHA256_WITH_RSA);
            dsa.initSign(privateKey);

            dsa.update(data.getBytes(Charset.forName("UTF-8")));

            byte[] realSig = dsa.sign();
            strSign = Base64.getEncoder().encodeToString(realSig);
        }
        catch(Exception ex)
        {
            System.out.println(ex.getMessage());;
            ex.printStackTrace();
        }
        return strSign;
    }
    public boolean VerifySignature256(String data, String signature) {
        boolean verifies = false;
        try
        {
            PublicKey publicKey = this.getPublicKeyFromFile();
            java.security.Signature sig = java.security.Signature.getInstance(ALGORITHM_SHA256_WITH_RSA);
            sig.initVerify(publicKey);
            sig.update(data.getBytes(Charset.forName("UTF-8")));

            verifies = sig.verify(Base64.getDecoder().decode(signature));
            
        } catch (Exception ex) {
            System.out.println(ex.getMessage());
            ex.printStackTrace();
        }
        return verifies;
    }
}
