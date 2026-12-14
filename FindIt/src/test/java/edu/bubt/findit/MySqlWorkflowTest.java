package edu.bubt.findit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import java.time.LocalDate;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
/** Run only against a disposable development database. Creates uniquely named test records. */
@EnabledIfEnvironmentVariable(named="FINDIT_INTEGRATION_TEST",matches="1")
class MySqlWorkflowTest {
 @Test void fullRecoveryWorkflow()throws Exception{
   String suffix=UUID.randomUUID().toString().substring(0,8);char[] pass="test-password-123".toCharArray();
   var auth=new JdbcAuthDao();var reports=new JdbcReportDao();var matches=new JdbcMatchDao();var claims=new JdbcClaimDao();
   String a="admin-"+suffix+"@example.test",b="owner-"+suffix+"@example.test",f="finder-"+suffix+"@example.test";
   JdbcAuthDao.create("Test admin",a,pass,"ADMIN");auth.register("Test owner",b,pass);auth.register("Test finder",f,pass);
   User admin=auth.login(a,pass),owner=auth.login(b,pass),finder=auth.login(f,pass);
   String name="Wallet "+suffix;var day=LocalDate.now();
   long lost=reports.save(owner,null,new ReportInput("LOST",name,"Accessories","Black","Lost wallet",day,"UNKNOWN",null),null,null);
   long found=reports.save(finder,null,new ReportInput("FOUND",name,"Accessories","Black","Found wallet",day,"EXACT","Library"),null,null);
   assertTrue(reports.search(name).isEmpty());assertThrows(IllegalArgumentException.class,()->reports.review(owner,lost,true,"Not permitted"));
   reports.review(admin,lost,true,"Checked");reports.review(admin,found,true,"Checked");
   assertEquals(2,reports.search(name).size());assertTrue(matches.suggestions(owner).stream().anyMatch(m->m.lostId()==lost&&m.foundId()==found));
   long claim=claims.submit(owner,lost,found,"Private identifying mark",null);
   assertTrue(claims.list(finder).stream().noneMatch(c->c.id()==claim));assertThrows(IllegalArgumentException.class,()->claims.evidenceImages(finder,claim));
   assertThrows(IllegalArgumentException.class,()->claims.submit(owner,lost,found,"Duplicate claim",null));
   assertThrows(IllegalArgumentException.class,()->claims.handover(admin,claim,"Too soon"));
   claims.decide(admin,claim,true,"Evidence verified");assertTrue(reports.search(name).isEmpty());
   claims.handover(admin,claim,"Owner received item in person");assertThrows(IllegalArgumentException.class,()->claims.handover(admin,claim,"Duplicate"));
   assertEquals("RETURNED",claims.list(owner).stream().filter(c->c.id()==claim).findFirst().orElseThrow().status());
   assertEquals("RETURNED",reports.mine(finder).stream().filter(r->r.id()==found).findFirst().orElseThrow().status());
   assertTrue(claims.summary(admin).returned()>0);
 }
}
