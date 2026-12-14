package edu.bubt.findit;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.FontUIResource;
import java.awt.*;

final class Theme {
    static final Color BG=new Color(0xF2F5F8),WHITE=Color.WHITE,INK=new Color(0x203344),MUTED=new Color(0x566879),ACCENT=new Color(0x294D69),LINE=new Color(0xD2DCE5);
    static void install(){
        try{UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");}catch(Exception ignored){}
        for(Object key:UIManager.getDefaults().keySet().toArray())if(UIManager.get(key) instanceof FontUIResource)UIManager.put(key,new FontUIResource("SansSerif",Font.PLAIN,14));
        UIManager.put("control",BG);UIManager.put("nimbusBase",ACCENT);UIManager.put("nimbusFocus",new Color(0x91ABC0));UIManager.put("text",INK);UIManager.put("Table.background",WHITE);UIManager.put("Table.alternateRowColor",new Color(0xF5F8FB));UIManager.put("Table.selectionBackground",new Color(0xDCE8F2));UIManager.put("Table.selectionForeground",INK);
    }
    static JPanel section(String heading, LayoutManager layout){
        JPanel p=new JPanel(layout);p.setBackground(WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(LINE),heading),new EmptyBorder(8,12,8,12)));return p;
    }
    static JLabel title(String s,int size){JLabel l=new JLabel(s);l.setFont(new Font("SansSerif",Font.BOLD,size));l.setForeground(INK);return l;}
    static JLabel muted(String s){JLabel l=new JLabel(s);l.setForeground(MUTED);return l;}
    static JPanel panel(LayoutManager layout){JPanel p=new JPanel(layout);p.setBackground(BG);return p;}
    static JPanel vertical(){JPanel p=panel(null);p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));return p;}
    static JButton button(String label,Runnable run){JButton b=new JButton(label);b.setUI(new javax.swing.plaf.basic.BasicButtonUI());b.setOpaque(true);b.setBackground(WHITE);b.setForeground(INK);b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE),new EmptyBorder(9,12,9,12)));b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));b.addActionListener(e->run.run());return b;}
    static JButton primary(String label,Runnable run){JButton b=button(label,run);b.setBackground(ACCENT);b.setForeground(WHITE);b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(ACCENT),new EmptyBorder(9,12,9,12)));return b;}
    static void pad(JComponent c,int t,int l,int b,int r){c.setBorder(new EmptyBorder(t,l,b,r));}
    static JTextArea area(String s,int rows){JTextArea a=new JTextArea(s,rows,30);a.setLineWrap(true);a.setWrapStyleWord(true);return a;}
    static JPanel row(Component... components){JPanel p=panel(new FlowLayout(FlowLayout.LEFT,8,4));for(Component c:components)p.add(c);return p;}
}
