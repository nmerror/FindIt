package edu.bubt.findit;
import javax.swing.*;
import java.io.Console;
import java.util.Arrays;

public final class Main {
    public static void main(String[] args)throws Exception{
        if(args.length>0&&args[0].equals("--create-admin")){
            if(args.length!=3){System.err.println("Usage: --create-admin EMAIL NAME");System.exit(2);}
            Console console=System.console();char[] password;
            if(console!=null)password=console.readPassword("New administrator password: ");else {System.out.print("New administrator password (input may be visible): ");password=new java.util.Scanner(System.in).nextLine().toCharArray();}
            try{JdbcAuthDao.create(args[2],args[1],password,"ADMIN");System.out.println("Administrator created.");}finally{Arrays.fill(password,'\0');}return;
        }
        SwingUtilities.invokeLater(()->{Theme.install();new FindItFrame().setVisible(true);});
    }
}
