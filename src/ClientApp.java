import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;
import java.util.*;

public class ClientApp extends JFrame implements ActionListener{

    JTextField ipF=new JTextField("127.0.0.1",9);
    JTextField portF=new JTextField("5050",5);
    JTextField nameF=new JTextField("Student",8);
    JButton conB=new JButton("Connect");
    JButton disB=new JButton("Disconnect");
    JButton histB=new JButton("History");
    JButton voteB=new JButton("Submit Vote");
    JLabel qL=new JLabel("Waiting for poll...");
    JLabel timeL=new JLabel("Time left: 0 sec");
    JLabel status=new JLabel("Not connected.");
    JPanel optP=new JPanel();
    PollGraph graph=new PollGraph();

    Socket socket;
    PrintWriter out;
    BufferedReader in;
    ArrayList<JRadioButton> radios=new ArrayList<JRadioButton>();
    ArrayList<String> history=new ArrayList<String>();
    String[] options=new String[0];
    int[] votes=new int[0];
    String question="";
    int timeLeft;
    javax.swing.Timer countdown;

    public ClientApp(){
        setTitle("Voting Portal - Client");
        setSize(800,520);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());

        // top bar
        JPanel top=new JPanel();
        top.add(new JLabel("IP:"));
        top.add(ipF);
        top.add(new JLabel("Port:"));
        top.add(portF);
        top.add(new JLabel("Name:"));
        top.add(nameF);
        top.add(conB);
        top.add(disB);
        top.add(histB);
        add(top,BorderLayout.NORTH);

        // left side ballot
        JPanel left=new JPanel(new BorderLayout());
        left.setBorder(BorderFactory.createTitledBorder("Poll Ballot"));
        left.setPreferredSize(new Dimension(250,100));
        JPanel head=new JPanel(new GridLayout(2,1));
        head.add(qL);
        head.add(timeL);
        left.add(head,BorderLayout.NORTH);
        optP.setLayout(new BoxLayout(optP,BoxLayout.Y_AXIS));
        left.add(optP,BorderLayout.CENTER);
        left.add(voteB,BorderLayout.SOUTH);
        add(left,BorderLayout.WEST);

        // graph
        JPanel right=new JPanel(new BorderLayout());
        right.setBorder(BorderFactory.createTitledBorder("Live Poll Graph"));
        right.add(graph,BorderLayout.CENTER);
        add(right,BorderLayout.CENTER);

        add(status,BorderLayout.SOUTH);

        conB.addActionListener(this);
        disB.addActionListener(this);
        histB.addActionListener(this);
        voteB.addActionListener(this);
        voteB.setEnabled(false);

        countdown=new javax.swing.Timer(1000,this);

        setVisible(true);
    }

    public void actionPerformed(ActionEvent e){
        Object s=e.getSource();
        if(s==conB){
            connect();
        }else if(s==disB){
            disconnect();
        }else if(s==voteB){
            vote();
        }else if(s==histB){
            showHistory();
        }else if(s==countdown){
            if(timeLeft>0){
                timeLeft--;
            }
            timeL.setText("Time left: "+timeLeft+" sec");
        }
    }

    void connect(){
        if(socket!=null){
            return;
        }
        try{
            String ip=ipF.getText().trim();
            int port=Integer.parseInt(portF.getText().trim());
            socket=new Socket(ip,port);
            in=new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out=new PrintWriter(socket.getOutputStream(),true);
            out.println("NAME|"+nameF.getText().trim());
            status.setText("Connected to "+ip+":"+port);
        }catch(NumberFormatException ex){
            JOptionPane.showMessageDialog(this,"Port must be a number.");
            socket=null;
            return;
        }catch(IOException ex){
            JOptionPane.showMessageDialog(this,"Cannot connect: "+ex.getMessage());
            socket=null;
            return;
        }

        // thread keeps reading what server sends
        Thread t=new Thread(){
            public void run(){
                try{
                    String line;
                    while((line=in.readLine())!=null){
                        final String msg=line;
                        // screen should be changed from swing thread only
                        SwingUtilities.invokeLater(new Runnable(){
                            public void run(){
                                handleMessage(msg);
                            }
                        });
                    }
                }catch(IOException ex){
                    // connection closed
                }
                SwingUtilities.invokeLater(new Runnable(){
                    public void run(){
                        status.setText("Not connected.");
                        voteB.setEnabled(false);
                        countdown.stop();
                        socket=null;
                    }
                });
            }
        };
        t.start();
    }

    void disconnect(){
        try{
            if(socket!=null){
                socket.close();
            }
        }catch(IOException ex){
        }
        socket=null;
        status.setText("Not connected.");
        voteB.setEnabled(false);
    }

    void handleMessage(String msg){
        String[] p=msg.split("\\|");

        if(p[0].equals("POLL")){
            question=p[1];
            options=p[2].split(";");
            votes=new int[options.length];
            timeLeft=Integer.parseInt(p[3]);
            showBallot();
            graph.setData(options,votes);
            countdown.start();
        }else if(p[0].equals("RESULT")){
            votes=readCounts(p[1]);
            graph.setData(options,votes);
        }else if(p[0].equals("END")){
            votes=readCounts(p[1]);
            graph.setData(options,votes);
            voteB.setEnabled(false);
            countdown.stop();
            qL.setText("Poll ended: "+question);
            timeL.setText("Time left: 0 sec");

            String t="Question: "+question+"\n";
            for(int i=0;i<options.length;i++){
                t+="   "+options[i]+" = "+votes[i]+"\n";
            }
            history.add(t);
        }else if(p[0].equals("MSG")){
            status.setText(p[1]);
            if(p[1].startsWith("Your vote")){
                voteB.setEnabled(false);
            }
        }
    }

    // "3,2,1" to {3,2,1}
    int[] readCounts(String text){
        String[] parts=text.split(",");
        int[] r=new int[parts.length];
        for(int i=0;i<parts.length;i++){
            r[i]=Integer.parseInt(parts[i]);
        }
        return r;
    }

    void showBallot(){
        qL.setText(question);
        optP.removeAll();
        radios.clear();
        ButtonGroup g=new ButtonGroup();
        for(int i=0;i<options.length;i++){
            JRadioButton r=new JRadioButton(options[i]);
            g.add(r);
            radios.add(r);
            optP.add(r);
        }
        optP.revalidate();
        optP.repaint();
        voteB.setEnabled(true);
        status.setText("New poll received. Choose an option and vote.");
    }

    void vote(){
        for(int i=0;i<radios.size();i++){
            if(radios.get(i).isSelected()){
                out.println("VOTE|"+i);
                return;
            }
        }
        JOptionPane.showMessageDialog(this,"Please select an option first.");
    }

    void showHistory(){
        String all="";
        for(int i=0;i<history.size();i++){
            all+="Poll "+(i+1)+"\n"+history.get(i)+"\n";
        }
        if(all.equals("")){
            all="No polls yet.";
        }
        JTextArea a=new JTextArea(all,12,30);
        a.setEditable(false);
        JOptionPane.showMessageDialog(this,new JScrollPane(a),"Voting History",JOptionPane.PLAIN_MESSAGE);
    }
}
