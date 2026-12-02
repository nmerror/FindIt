package edu.bubt.findit;
import java.sql.*;
import java.time.LocalDate;
import java.nio.file.Path;
import java.util.*;

interface ReportDao {
    List<ItemReport> search(String text,String type,String category)throws Exception;
    List<ItemReport> search(String text)throws Exception;
    List<ItemReport> mine(User user)throws Exception;
    long save(User user,Long id,ReportInput input,Path image,Long linkedLost)throws Exception;
}
final class JdbcReportDao implements ReportDao {
    static ItemReport map(ResultSet r)throws SQLException{return new ItemReport(r.getLong("report_id"),r.getLong("user_id"),r.getString("report_type"),r.getString("item_name"),r.getString("category"),r.getString("color"),r.getString("description"),r.getDate("event_date").toLocalDate(),r.getString("location_precision"),r.getString("location_text"),r.getString("status"));}
    static ItemReport get(Connection c,long id,boolean lock)throws SQLException{return Db.one(Db.query(c,"SELECT * FROM item_reports WHERE report_id=?"+(lock?" FOR UPDATE":""),JdbcReportDao::map,id),"Report no longer exists.");}
    public List<ItemReport> search(String text)throws Exception{return search(text,"ALL","ALL");}
    public List<ItemReport> search(String text,String type,String category)throws Exception{
        String term="%"+text.strip().toLowerCase(Locale.ROOT)+"%";
        return Db.read(c->Db.query(c,"SELECT * FROM item_reports WHERE status='APPROVED' AND (?='ALL' OR report_type=?) AND (?='ALL' OR category=?) AND (LOWER(item_name) LIKE ? OR LOWER(description) LIKE ? OR LOWER(COALESCE(location_text,'')) LIKE ? OR LOWER(color) LIKE ?) ORDER BY created_at DESC",JdbcReportDao::map,type,type,category,category,term,term,term,term));
    }
    public List<ItemReport> mine(User u)throws Exception{return Db.read(c->Db.query(c,"SELECT * FROM item_reports WHERE user_id=? ORDER BY created_at DESC",JdbcReportDao::map,u.id()));}
    List<ItemReport> pending(User u)throws Exception{admin(u);return Db.read(c->Db.query(c,"SELECT * FROM item_reports WHERE status='PENDING' ORDER BY created_at",JdbcReportDao::map));}
    static void admin(User u){Db.require(u.admin(),"Administrator access required.");}
    static void student(User u){Db.require(!u.admin(),"Student access required.");}
    static void validate(ReportInput i){
        Db.require(Set.of("LOST","FOUND").contains(i.type()),"Invalid report type.");
        Db.require(!i.name().isBlank()&&i.name().length()<=120,"Item name is required (max 120).");
        Db.require(!i.category().isBlank()&&i.category().length()<=60&&!i.color().isBlank()&&i.color().length()<=60,"Category and color are required (max 60).");
        Db.require(!i.description().isBlank()&&i.description().length()<=2000,"Description is required (max 2000).");
        Db.require(i.date()!=null&&!i.date().isAfter(LocalDate.now()),"Enter a date that is not in the future.");
        Db.require(Set.of("EXACT","APPROXIMATE","UNKNOWN").contains(i.precision()),"Invalid location precision.");
        Db.require(i.precision().equals("UNKNOWN")?i.location()==null:i.location()!=null&&!i.location().isBlank()&&i.location().length()<=180,"Enter a location (max 180), or choose UNKNOWN.");
    }
    public long save(User u,Long id,ReportInput i,Path image,Long linkedLost)throws Exception{
        student(u);validate(i);String file=ImageStore.save(image);
        try{return Db.tx(c->{long report;
            if(id==null){report=Db.insert(c,"INSERT INTO item_reports(user_id,report_type,item_name,category,color,description,event_date,location_precision,location_text) VALUES (?,?,?,?,?,?,?,?,?)",u.id(),i.type(),i.name(),i.category(),i.color(),i.description(),i.date(),i.precision(),i.location());}
            else{ItemReport old=get(c,id,true);Db.require(old.owner()==u.id()&&old.type().equals(i.type()),"You cannot edit this report.");editable(c,old);report=id;
                Db.update(c,"UPDATE item_reports SET item_name=?,category=?,color=?,description=?,event_date=?,location_precision=?,location_text=?,status='PENDING' WHERE report_id=?",i.name(),i.category(),i.color(),i.description(),i.date(),i.precision(),i.location(),id);}
            if(file!=null)Db.update(c,"INSERT INTO item_images(report_id,file_path) VALUES (?,?)",report,file);
            if(linkedLost!=null){ItemReport lost=get(c,linkedLost,true);Db.require(i.type().equals("FOUND")&&lost.type().equals("LOST")&&lost.status().equals("APPROVED")&&lost.owner()!=u.id(),"Lost report is no longer available.");
                ItemReport found=get(c,report,false);Db.update(c,"INSERT INTO matches(lost_report_id,found_report_id,similarity_score,source) VALUES (?,?,?,'MANUAL') ON DUPLICATE KEY UPDATE source='MANUAL',similarity_score=?",lost.id(),report,Matching.score(lost,found),Matching.score(lost,found));}
            return report;});}catch(Exception e){ImageStore.discard(file);throw e;}
    }
    private static void editable(Connection c,ItemReport r)throws SQLException{
        Db.require(Set.of("PENDING","REJECTED","APPROVED").contains(r.status()),"Only pending, rejected or open approved reports can be changed.");
        long count=Db.one(Db.query(c,"SELECT COUNT(*) FROM claims cl JOIN matches m ON m.match_id=cl.match_id WHERE (m.lost_report_id=? OR m.found_report_id=?) AND cl.status IN ('PENDING','APPROVED')",x->x.getLong(1),r.id(),r.id()),"Count unavailable.");Db.require(count==0,"A pending or verified claim exists. Ask an administrator to resolve it first.");
    }
    void close(User u,long id)throws Exception{student(u);Db.tx(c->{ItemReport r=get(c,id,true);Db.require(r.owner()==u.id(),"Not your report.");editable(c,r);Db.update(c,"UPDATE item_reports SET status='CLOSED' WHERE report_id=?",id);return null;});}
    void review(User u,long id,boolean approve,String note)throws Exception{admin(u);Db.require(!note.isBlank()&&note.length()<=1000,"Enter a review note (max 1000).");Db.tx(c->{ItemReport r=get(c,id,true);Db.require(r.status().equals("PENDING"),"Report has already been reviewed.");String decision=approve?"APPROVED":"REJECTED";Db.update(c,"UPDATE item_reports SET status=? WHERE report_id=?",decision,id);Db.update(c,"INSERT INTO admin_reviews(report_id,admin_id,decision,note) VALUES (?,?,?,?)",id,u.id(),decision,note);if(approve)JdbcMatchDao.refresh(c);return null;});}
    List<String> images(User u,long id)throws Exception{return Db.read(c->{ItemReport r=get(c,id,false);Db.require(u.admin()||r.owner()==u.id()||r.status().equals("APPROVED"),"Report is not visible.");return Db.query(c,"SELECT file_path FROM item_images WHERE report_id=? AND claim_id IS NULL ORDER BY image_id DESC",x->x.getString(1),id);});}
    List<String> reviewHistory(User u,long id)throws Exception{return Db.read(c->{ItemReport r=get(c,id,false);Db.require(u.admin()||r.owner()==u.id(),"Review history is private.");return Db.query(c,"SELECT CONCAT(decision,': ',note,' (',reviewed_at,')') FROM admin_reviews WHERE report_id=? ORDER BY review_id DESC",x->x.getString(1),id);});}
}
