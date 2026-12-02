package edu.bubt.findit;
import java.io.*;
import java.nio.file.*;
import java.awt.image.BufferedImage;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.imageio.*;
import javax.imageio.stream.ImageInputStream;
import java.util.*;

final class ImageStore {
    static final Path ROOT=Path.of(System.getenv().getOrDefault("FINDIT_IMAGE_DIR","findit-data/images")).toAbsolutePath().normalize();
    static String save(Path source)throws IOException{
        if(source==null)return null;
        if(Files.size(source)>10*1024*1024)throw new IOException("Image exceeds 10 MB.");
        BufferedImage input;
        try(ImageInputStream stream=ImageIO.createImageInputStream(source.toFile())){
            if(stream==null)throw new IOException("Cannot open image.");
            Iterator<ImageReader> readers=ImageIO.getImageReaders(stream);if(!readers.hasNext())throw new IOException("Choose a PNG or JPEG image.");
            ImageReader reader=readers.next();try{reader.setInput(stream);String format=reader.getFormatName().toLowerCase(Locale.ROOT);
                if(!Set.of("png","jpeg","jpg").contains(format))throw new IOException("Choose a PNG or JPEG image.");
                if((long)reader.getWidth(0)*reader.getHeight(0)>24_000_000)throw new IOException("Image dimensions are too large.");input=reader.read(0);
            }finally{reader.dispose();}
        }
        double scale=Math.min(1,1600.0/Math.max(input.getWidth(),input.getHeight()));
        BufferedImage clean=new BufferedImage(Math.max(1,(int)(input.getWidth()*scale)),Math.max(1,(int)(input.getHeight()*scale)),BufferedImage.TYPE_INT_RGB);
        Graphics2D g=clean.createGraphics();g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);g.drawImage(input,0,0,clean.getWidth(),clean.getHeight(),null);g.dispose();
        Files.createDirectories(ROOT);String name=UUID.randomUUID()+".jpg";Path dest=ROOT.resolve(name);
        try{if(!ImageIO.write(clean,"jpg",dest.toFile()))throw new IOException("Could not encode image.");}catch(IOException e){Files.deleteIfExists(dest);throw e;}return name;
    }
    static Path path(String name)throws IOException{if(!name.matches("[0-9a-f-]{36}\\.jpg"))throw new IOException("Invalid image path.");Path p=ROOT.resolve(name);if(!Files.isRegularFile(p))throw new IOException("Image file not found. Check FINDIT_IMAGE_DIR.");return p;}
    static void discard(String name){if(name!=null)try{Files.deleteIfExists(ROOT.resolve(name));}catch(IOException ignored){}}
}
