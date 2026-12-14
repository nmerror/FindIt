package edu.bubt.findit;
import java.security.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.util.Base64;

final class Passwords {
    private static final int ITERATIONS=600_000;
    static String hash(char[] password)throws GeneralSecurityException{
        byte[] salt=new byte[16];new SecureRandom().nextBytes(salt);
        return ITERATIONS+":"+Base64.getEncoder().encodeToString(salt)+":"+Base64.getEncoder().encodeToString(derive(password,salt,ITERATIONS));
    }
    static boolean verify(char[] password,String hash)throws GeneralSecurityException{
        try{String[] parts=hash.split(":");int rounds=Integer.parseInt(parts[0]);if(rounds<100_000||rounds>1_000_000)return false;
            return MessageDigest.isEqual(Base64.getDecoder().decode(parts[2]),derive(password,Base64.getDecoder().decode(parts[1]),rounds));
        }catch(IllegalArgumentException|IndexOutOfBoundsException e){return false;}
    }
    private static byte[] derive(char[] pass,byte[] salt,int rounds)throws GeneralSecurityException{
        PBEKeySpec spec=new PBEKeySpec(pass,salt,rounds,256);try{return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();}finally{spec.clearPassword();}
    }
}
