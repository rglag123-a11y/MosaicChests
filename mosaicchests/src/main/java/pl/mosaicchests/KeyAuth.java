package pl.mosaicchests;
import java.nio.file.*;
import java.util.*;
import java.security.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

final class KeyAuth {
    private final byte[] secret;
    KeyAuth(byte[] bytes){if(bytes.length!=32)throw new IllegalArgumentException("key secret");secret=bytes.clone();}
    static KeyAuth load(Path data)throws Exception {
        Path p=data.resolve("key-secret.txt");for(Path a=p;a!=null;a=a.getParent())if(Files.isSymbolicLink(a))throw new java.io.IOException(Messages.get("crates.unsafe",p));
        Path marker=data.resolve(".key-secret-initialized");if(Files.isSymbolicLink(marker))throw new java.io.IOException(Messages.get("crates.unsafe",marker));
        if(!Files.exists(p,LinkOption.NOFOLLOW_LINKS)&&Files.exists(marker,LinkOption.NOFOLLOW_LINKS))throw new java.io.IOException(Messages.get("crates.invalid-secret"));
        if(!Files.exists(p,LinkOption.NOFOLLOW_LINKS)){byte[] b=new byte[32];new SecureRandom().nextBytes(b);SafeFiles.atomicWrite(p,Base64.getEncoder().encodeToString(b)+"\n");}
        if(Files.size(p)>128)throw new java.io.IOException(Messages.get("crates.invalid-secret"));
        var auth=new KeyAuth(Base64.getDecoder().decode(Files.readString(p).trim()));
        if(!Files.exists(marker,LinkOption.NOFOLLOW_LINKS))SafeFiles.atomicWrite(marker,"mosaicchests:key:v1\n");return auth;
    }
    String sign(UUID id)throws Exception {Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(secret,"HmacSHA256"));return Base64.getEncoder().encodeToString(mac.doFinal(("mosaicchests:key:v1:"+id).getBytes(StandardCharsets.UTF_8)));}

    static String tag(String crate){return "skrzynia:"+crate;}
    String sign(String crate)throws Exception {Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(secret,"HmacSHA256"));return Base64.getEncoder().encodeToString(mac.doFinal(("mosaicchests:key:v2:"+crate).getBytes(StandardCharsets.UTF_8)));}
    boolean matches(String crate,String id,String signature)throws Exception {
        if(crate==null||id==null||signature==null||signature.length()>128||!tag(crate).equals(id))return false;
        return MessageDigest.isEqual(sign(crate).getBytes(StandardCharsets.US_ASCII),signature.getBytes(StandardCharsets.US_ASCII));
    }
    boolean matches(UUID expected,String id,String signature)throws Exception {
        if(id==null||signature==null||signature.length()>128||!expected.toString().equals(id))return false;
        return MessageDigest.isEqual(sign(expected).getBytes(StandardCharsets.US_ASCII),signature.getBytes(StandardCharsets.US_ASCII));
    }
}
