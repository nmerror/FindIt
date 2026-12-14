package edu.bubt.findit;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import javax.imageio.ImageIO;
import java.nio.file.Path;
import java.time.LocalDate;

abstract class ReportForm extends JPanel {
    static final String[] CATEGORIES={"Electronics","ID & Documents","Bags","Books & Stationery","Clothing","Keys","Accessories","Other"};
    final JTextField name=new JTextField(25),color=new JTextField(25),date=new JTextField(LocalDate.now().toString(),25),location=new JTextField(25);
    final JComboBox<String> category=new JComboBox<>(CATEGORIES),precision=new JComboBox<>(new String[]{"EXACT","APPROXIMATE","UNKNOWN"});
    final JTextArea description=Theme.area("",4); final JLabel fileLabel=Theme.muted("No new photo selected"); Path image;
    final JLabel preview=new JLabel("No photo selected",SwingConstants.CENTER);
    ReportForm(ItemReport existing,ItemReport hint){
        setLayout(new GridBagLayout());setBackground(Theme.WHITE);Theme.pad(this,12,18,12,18);int row=0;
        section("Item information",row++);
        field("Item name",name,row++);field("Category",category,row++);field("Color",color,row++);section("Date and location",row++);field("Date (YYYY-MM-DD)",date,row++);field("Location precision",precision,row++);field("Location",location,row++);section("Description and photograph",row++);field("Public description",new JScrollPane(description),row++);
        field("Photo (optional)",Theme.row(Theme.button("Choose image",()->{Path f=choose(this);if(f!=null){image=f;fileLabel.setText(f.getFileName().toString());showPreview(f);}}),fileLabel),row++);
        preview.setPreferredSize(new Dimension(180,100));preview.setBorder(BorderFactory.createLineBorder(Theme.LINE));field("Preview",preview,row++);
        precision.addActionListener(e->location.setEnabled(!precision.getSelectedItem().equals("UNKNOWN")));
        if(existing!=null){name.setText(existing.name());category.setSelectedItem(existing.category());color.setText(existing.color());date.setText(existing.date().toString());precision.setSelectedItem(existing.precision());location.setText(existing.location());description.setText(existing.description());}
        else if(hint!=null){name.setText(hint.name());category.setSelectedItem(hint.category());color.setText(hint.color());precision.setSelectedItem("UNKNOWN");}
    }
    private void section(String text,int row){GridBagConstraints g=new GridBagConstraints();g.gridx=0;g.gridy=row;g.gridwidth=2;g.anchor=GridBagConstraints.WEST;g.insets=new Insets(9,4,3,4);add(Theme.title(text,16),g);}
    private void showPreview(Path file){try{var img=ImageIO.read(file.toFile());if(img==null)throw new java.io.IOException("Unsupported image");double scale=Math.min(170.0/img.getWidth(),90.0/img.getHeight());preview.setIcon(new ImageIcon(img.getScaledInstance(Math.max(1,(int)(img.getWidth()*scale)),Math.max(1,(int)(img.getHeight()*scale)),Image.SCALE_SMOOTH)));preview.setText("");}catch(Exception e){preview.setIcon(null);preview.setText("Preview unavailable");}}
    private void field(String label,Component c,int row){GridBagConstraints g=new GridBagConstraints();g.gridy=row;g.gridx=0;g.anchor=GridBagConstraints.NORTHWEST;g.insets=new Insets(5,4,5,12);add(new JLabel(label),g);g.gridx=1;g.weightx=1;g.fill=GridBagConstraints.HORIZONTAL;add(c,g);}
    abstract String type();
    ReportInput input(){String p=(String)precision.getSelectedItem();LocalDate d;try{d=LocalDate.parse(date.getText().strip());}catch(Exception e){throw new IllegalArgumentException("Use date format YYYY-MM-DD.");}ReportInput i=new ReportInput(type(),name.getText().strip(),(String)category.getSelectedItem(),color.getText().strip(),description.getText().strip(),d,p,p.equals("UNKNOWN")?null:location.getText().strip());validateInput(i);return i;}
    void validateInput(ReportInput i){JdbcReportDao.validate(i);}
    static Path choose(Component parent){JFileChooser c=new JFileChooser();c.setFileFilter(new FileNameExtensionFilter("PNG or JPEG image","png","jpg","jpeg"));return c.showOpenDialog(parent)==JFileChooser.APPROVE_OPTION?c.getSelectedFile().toPath():null;}
}
final class LostReportForm extends ReportForm {
    LostReportForm(ItemReport e){super(e,null);} @Override String type(){return "LOST";}
    @Override void validateInput(ReportInput i){super.validateInput(i);}
}
final class FoundReportForm extends ReportForm {
    FoundReportForm(ItemReport e,ItemReport hint){super(e,hint);} @Override String type(){return "FOUND";}
    @Override void validateInput(ReportInput i){super.validateInput(i);}
}
