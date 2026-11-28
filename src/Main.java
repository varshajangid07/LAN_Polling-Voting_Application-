import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class Main extends JFrame implements ActionListener{
    JButton sb=new JButton("Open Server");
    JButton cb=new JButton("Open Client");

    public Main(){
        setTitle("Voting Portal");
        setSize(350,150);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new GridLayout(2,1));

        JLabel t=new JLabel("Voting Portal",JLabel.CENTER);
        t.setFont(new Font("Arial",Font.BOLD,18));
        add(t);

        JPanel p=new JPanel();
        p.add(sb);
        p.add(cb);
        add(p);

        sb.addActionListener(this);
        cb.addActionListener(this);
        setLocationRelativeTo(null);
        setVisible(true);
    }

    public void actionPerformed(ActionEvent e){
        if(e.getSource()==sb){
            new ServerApp();
        }else{
            new ClientApp();
        }
    }

    public static void main(String[] args){
        new Main();
    }
}
