package edu.bubt.findit;
import java.time.temporal.ChronoUnit;
import java.util.*;

final class Matching {
    static final double THRESHOLD=45;
    static double score(ItemReport lost,ItemReport found){
        if(!lost.type().equals("LOST")||!found.type().equals("FOUND"))throw new IllegalArgumentException("Expected lost and found reports");
        long days=ChronoUnit.DAYS.between(lost.date(),found.date());
        if(days<0)return 0;
        double total=40*similarity(lost.name(),found.name())+25*similarity(lost.category(),found.category())+15*similarity(lost.color(),found.color());
        total+=days<=3?15:days<=14?10:days<=30?5:0;
        double available=95;
        if(!lost.precision().equals("UNKNOWN")&&!found.precision().equals("UNKNOWN")){total+=5*similarity(lost.location(),found.location());available+=5;}
        return Math.round(total/available*10000.0)/100.0;
    }
    private static Set<String> tokens(String s){if(s==null||s.isBlank())return Set.of();Set<String> result=new HashSet<>(Arrays.asList(s.toLowerCase(Locale.ROOT).trim().split("[^\\p{L}\\p{N}]+")));result.remove("");return result;}
    static double similarity(String a,String b){Set<String>x=tokens(a),y=tokens(b);if(x.isEmpty()||y.isEmpty())return 0;Set<String>u=new HashSet<>(x);u.addAll(y);Set<String>i=new HashSet<>(x);i.retainAll(y);return (double)i.size()/u.size();}
}
