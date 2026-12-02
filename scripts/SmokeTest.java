package edu.bubt.findit;
import java.time.LocalDate;
import java.nio.file.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import javax.swing.*;
public final class SmokeTest {
 static void check(boolean test,String label){if(!test)throw new AssertionError(label);System.out.println("PASS: "+label);}
 public static void main(String[] args)throws Exception{
   char[] password="example-password".toCharArray();String hash=Passwords.hash(password);
   check(Passwords.verify(password,hash),"password hash verification");check(!Passwords.verify("wrong".toCharArray(),hash),"incorrect password rejected");check(!hash.equals(Passwords.hash(password)),"random salt");
   LocalDate day=LocalDate.of(2026,11,12);ItemReport lost=new ItemReport(1,1,"LOST","Black wallet","Accessories","Black","Description",day,"UNKNOWN",null,"APPROVED");
   ItemReport found=new ItemReport(2,2,"FOUND","Black wallet","Accessories","Black","Description",day.plusDays(1),"EXACT","Library","APPROVED");
   check(Matching.score(lost,found)==100,"matching with unknown location");check(Matching.similarity("Black wallet","wallet black")==1,"token matching");check(Matching.similarity("!!!","!!!")==0,"punctuation-only values");
   JdbcReportDao.validate(new ReportInput("LOST","Wallet","Accessories","Black","Lost",day,"UNKNOWN",null));check(true,"valid unknown-location report");
   try{JdbcReportDao.validate(new ReportInput("LOST","Wallet","Accessories","Black","Lost",day,"EXACT",null));throw new AssertionError("Invalid location accepted");}catch(IllegalArgumentException e){check(true,"invalid exact location rejected");}
   Path temp=Files.createTempFile("findit-smoke-",".png");ImageIO.write(new BufferedImage(100,80,BufferedImage.TYPE_INT_RGB),"png",temp.toFile());String image=ImageStore.save(temp);check(Files.isRegularFile(ImageStore.path(image)),"image storage and readback");ImageStore.discard(image);Files.delete(temp);
   if(args.length>0&&args[0].equals("--gui")){
     SwingUtilities.invokeAndWait(()->{Theme.install();FindItFrame frame=new FindItFrame();frame.setVisible(true);check(frame.isShowing(),"Swing login screen launches");try{if(args.length>1){BufferedImage shot=new BufferedImage(frame.getWidth(),frame.getHeight(),BufferedImage.TYPE_INT_RGB);var graphics=shot.createGraphics();frame.paintAll(graphics);graphics.dispose();ImageIO.write(shot,"png",Path.of(args[1]).toFile());}}catch(Exception e){throw new RuntimeException(e);}finally{frame.dispose();}});
   }
 }
}
