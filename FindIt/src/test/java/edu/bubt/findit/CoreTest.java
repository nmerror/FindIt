package edu.bubt.findit;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
class CoreTest {
    static ItemReport report(String type,String name,String category,String color,LocalDate date,String precision,String location){return new ItemReport(1,1,type,name,category,color,"Description",date,precision,location,"APPROVED");}
    @Test void matchingUsesAvailableLocationAndDate(){var day=LocalDate.of(2026,11,12);var lost=report("LOST","Black wallet","Accessories","Black",day,"UNKNOWN",null);var found=report("FOUND","Black wallet","Accessories","Black",day.plusDays(1),"EXACT","Library");assertEquals(100,Matching.score(lost,found));assertEquals(0,Matching.score(lost,report("FOUND","Black wallet","Accessories","Black",day.minusDays(1),"EXACT","Library")));assertTrue(Matching.score(lost,report("FOUND","Phone","Electronics","White",day.plusDays(4),"UNKNOWN",null))<Matching.THRESHOLD);}
    @Test void passwordsAreSalted()throws Exception{char[] pw="test-password".toCharArray();String a=Passwords.hash(pw),b=Passwords.hash(pw);assertNotEquals(a,b);assertTrue(Passwords.verify(pw,a));assertFalse(Passwords.verify("wrong".toCharArray(),a));assertFalse(Passwords.verify(pw,"invalid"));}
    @Test void validateRejectsMissingLocation(){assertThrows(IllegalArgumentException.class,()->JdbcReportDao.validate(new ReportInput("LOST","Wallet","Accessories","Black","Lost",LocalDate.now(),"EXACT",null)));assertDoesNotThrow(()->JdbcReportDao.validate(new ReportInput("LOST","Wallet","Accessories","Black","Lost",LocalDate.now(),"UNKNOWN",null)));}
}
