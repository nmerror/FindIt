package edu.bubt.findit;
import java.sql.*;
import java.util.*;

interface MatchDao {List<Match> suggestions(User u)throws Exception;}
final class JdbcMatchDao implements MatchDao {
    static void refresh(Connection c)throws SQLException{
        List<ItemReport> reports=Db.query(c,"SELECT * FROM item_reports WHERE status='APPROVED'",JdbcReportDao::map);
        List<ItemReport> lost=new ArrayList<>(),found=new ArrayList<>();for(ItemReport r:reports)(r.type().equals("LOST")?lost:found).add(r);
        for(ItemReport l:lost){Map<Long,Double> scores=new HashMap<>();for(ItemReport f:found)if(l.owner()!=f.owner())scores.put(f.id(),Matching.score(l,f));
            for(var e:scores.entrySet()){double score=e.getValue();if(score>=Matching.THRESHOLD)Db.update(c,"INSERT INTO matches(lost_report_id,found_report_id,similarity_score,source) VALUES (?,?,?,'AUTO') ON DUPLICATE KEY UPDATE similarity_score=?",l.id(),e.getKey(),score,score);else Db.update(c,"UPDATE matches SET similarity_score=? WHERE lost_report_id=? AND found_report_id=?",score,l.id(),e.getKey());}}
    }
    private static Match map(ResultSet r)throws SQLException{return new Match(r.getLong("match_id"),r.getLong("lost_report_id"),r.getLong("found_report_id"),r.getString("lost_name"),r.getString("found_name"),r.getDouble("similarity_score"),r.getString("source"));}
    public List<Match> suggestions(User u)throws Exception{return Db.tx(c->{refresh(c);return Db.query(c,"SELECT m.*, l.item_name AS lost_name, f.item_name AS found_name FROM matches m JOIN item_reports l ON l.report_id=m.lost_report_id JOIN item_reports f ON f.report_id=m.found_report_id WHERE l.status='APPROVED' AND f.status='APPROVED' AND (m.source='MANUAL' OR m.similarity_score>=?) AND (? OR l.user_id=? OR f.user_id=?) ORDER BY m.similarity_score DESC,m.match_id DESC",JdbcMatchDao::map,Matching.THRESHOLD,u.admin(),u.id(),u.id());});}
    List<ItemReport> ownedLost(User u)throws Exception{return Db.read(c->Db.query(c,"SELECT * FROM item_reports WHERE user_id=? AND report_type='LOST' AND status='APPROVED' ORDER BY report_id DESC",JdbcReportDao::map,u.id()));}
    static Match pair(Connection c,long id)throws SQLException{return Db.one(Db.query(c,"SELECT m.*, l.item_name AS lost_name,f.item_name AS found_name FROM matches m JOIN item_reports l ON l.report_id=m.lost_report_id JOIN item_reports f ON f.report_id=m.found_report_id WHERE match_id=?",JdbcMatchDao::map,id),"Match no longer exists.");}
    static long manual(Connection c,ItemReport l,ItemReport f)throws SQLException{double score=Matching.score(l,f);Db.update(c,"INSERT INTO matches(lost_report_id,found_report_id,similarity_score,source) VALUES (?,?,?,'MANUAL') ON DUPLICATE KEY UPDATE source='MANUAL',similarity_score=?",l.id(),f.id(),score,score);return Db.one(Db.query(c,"SELECT match_id FROM matches WHERE lost_report_id=? AND found_report_id=?",r->r.getLong(1),l.id(),f.id()),"Pair missing.");}
}
