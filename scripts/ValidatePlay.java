import java.io.*;
import java.util.*;
import java.util.jar.*;
import java.security.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;

// Run from the project root using Java 17 and a trusted upload certificate fingerprint.
class ValidatePlay {
    static void validateBundle(File bundle, String expected) throws Exception {
        var md=MessageDigest.getInstance("SHA-256");
        var names=new HashSet<String>();
        try (var jar=new JarFile(bundle,true)) {
            var entries=jar.entries();
            while(entries.hasMoreElements()){
                JarEntry e=entries.nextElement();
                if(e.isDirectory()||e.getName().startsWith("META-INF/")) continue;
                if(!names.add(e.getName())) throw new SecurityException("Duplicate entry");
                try(var data=jar.getInputStream(e)) {data.transferTo(OutputStream.nullOutputStream());}
                var certs=e.getCertificates();
                if(certs==null || !HexFormat.of().formatHex(md.digest(certs[0].getEncoded())).equalsIgnoreCase(expected))
                    throw new SecurityException("Unverified entry "+e.getName());
            }
        }
        if(!names.contains("base/manifest/AndroidManifest.xml") || !names.contains("base/dex/classes.dex"))
            throw new IOException("Missing Android module");
        System.out.println("Verified "+names.size()+" non-signature bundle entries against upload fingerprint.");
    }
    static void validateImages(boolean encode) throws Exception {
        var screenshots=new File("play/screenshots").listFiles((dir,n)->n.endsWith(".png"));
        if(screenshots==null || screenshots.length<2 || screenshots.length>8) throw new IOException("Screenshot count");
        for(var f:screenshots){
            BufferedImage src=ImageIO.read(f);
            if(src.getWidth()!=1080 || src.getHeight()!=1920 || f.length()>8*1024*1024)
                throw new IOException("Wrong phone asset dimensions or size "+f);
            if(src.getColorModel().hasAlpha() && encode) {
                // ADB captures opaque RGBA frames. Encode the identical pixels as 24-bit RGB PNG.
                var rgb=new BufferedImage(1080,1920,BufferedImage.TYPE_INT_RGB);
                int[] pixels=src.getRGB(0,0,1080,1920,null,0,1080);
                if(Arrays.stream(pixels).anyMatch(p->(p>>>24)!=255)) throw new IOException("Not opaque");
                rgb.setRGB(0,0,1080,1920,pixels,0,1080);
                var out=new ByteArrayOutputStream();
                ImageIO.write(rgb,"png",out);
                src=ImageIO.read(new ByteArrayInputStream(out.toByteArray()));
                if(!Arrays.equals(pixels,src.getRGB(0,0,1080,1920,null,0,1080))) throw new IOException("Pixel mismatch");
                java.nio.file.Files.write(f.toPath(),out.toByteArray());
            }
            if(src.getColorModel().hasAlpha()) throw new IOException("Provide opaque RGB PNG "+f);
        }
        BufferedImage icon=ImageIO.read(new File("play/icon-512.png"));
        BufferedImage banner=ImageIO.read(new File("play/feature-1024x500.png"));
        if(icon.getWidth()!=512 || icon.getHeight()!=512 || new File("play/icon-512.png").length()>1048576 ||
           banner.getWidth()!=1024 || banner.getHeight()!=500 || banner.getColorModel().hasAlpha())
            throw new IOException("Icon or banner failed validation");
        System.out.println("Verified icon, feature graphic and "+screenshots.length+" portrait PNG captures.");
    }
    public static void main(String[] args) throws Exception {
        validateBundle(new File(args[0]),args[1]);
        validateImages(args.length==3 && args[2].equals("--encode-opaque"));
    }
}
