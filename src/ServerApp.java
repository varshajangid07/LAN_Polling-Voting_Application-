import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;
import java.util.*;

public class ServerApp extends JFrame implements ActionListener{

    JTextField portF=new JTextField("5050",6);
    JTextField qF=new JTextField(20);
    JTextArea optA=new JTextArea(6,20);
    JTextField timeF=new JTextField("30",5);
    JButton startS=new JButton("Start Server");
    JButton stopS=new JButton("Stop");
    JButton histB=new JButton("History");
    JButton startP=new JButton("Start Poll");
    JButton endP=new JButton("End Poll");
    JLabel status=new JLabel("Offline | Clients: 0");
    JLabel timeL=new JLabel("Time left: 0 sec");
    PollGraph graph=new PollGraph();

    ServerSocket ss;
    Vector<Handler> clients=new Vector<Handler>();
    ArrayList<String> history=new ArrayList<String>();

    String question;
    String[] options;
    int[] votes;
    boolean active=false;
    int timeLeft;
    javax.swing.Timer countdown;
    String log="";

    public ServerApp(){
        setTitle("Voting Portal - Server");
        setSize(800,520);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());

        // top bar
        JPanel top=new JPanel();
        String ip="unknown";
        try{
            ip=InetAddress.getLocalHost().getHostAddress();
        }catch(UnknownHostException e){
            // nothing, ip stays unknown
        }
        top.add(new JLabel("IP: "+ip));
        top.add(new JLabel("Port:"));
        top.add(portF);
        top.add(startS);
        top.add(stopS);
        top.add(histB);
        top.add(status);
        add(top,BorderLayout.NORTH);

        // left side, create poll
        JPanel left=new JPanel(new BorderLayout());
        left.setBorder(BorderFactory.createTitledBorder("Create Poll"));
        JPanel q=new JPanel(new BorderLayout());
        q.add(new JLabel("Question:"),BorderLayout.NORTH);
        q.add(qF,BorderLayout.CENTER);
        left.add(q,BorderLayout.NORTH);

        JPanel o=new JPanel(new BorderLayout());
        o.add(new JLabel("Options (one per line):"),BorderLayout.NORTH);
        o.add(new JScrollPane(optA),BorderLayout.CENTER);
        left.add(o,BorderLayout.CENTER);

        JPanel b=new JPanel();
        b.add(new JLabel("Timer (sec):"));
        b.add(timeF);
        b.add(startP);
        b.add(endP);
        left.add(b,BorderLayout.SOUTH);
        add(left,BorderLayout.WEST);

        // right side, graph
        JPanel right=new JPanel(new BorderLayout());
        right.setBorder(BorderFactory.createTitledBorder("Live Poll Graph"));
        right.add(timeL,BorderLayout.NORTH);
        right.add(graph,BorderLayout.CENTER);
        add(right,BorderLayout.CENTER);

        startS.addActionListener(this);
        stopS.addActionListener(this);
        histB.addActionListener(this);
        startP.addActionListener(this);
        endP.addActionListener(this);

        // this timer calls actionPerformed every 1 sec
        countdown=new javax.swing.Timer(1000,this);

        setVisible(true);
    }

    public void actionPerformed(ActionEvent e){
        Object s=e.getSource();
        if(s==startS){
            startServer();
        }else if(s==stopS){
            stopServer();
        }else if(s==startP){
            startPoll();
        }else if(s==endP){
            endPoll();
        }else if(s==histB){
            showHistory();
        }else if(s==countdown){
            timeLeft--;
            timeL.setText("Time left: "+timeLeft+" sec");
            if(timeLeft<=0){
                endPoll();
            }
        }
    }

    void startServer(){
        if(ss!=null){
            return;
        }
        try{
            int port=Integer.parseInt(portF.getText().trim());
            ss=new ServerSocket(port);
        }catch(NumberFormatException ex){
            JOptionPane.showMessageDialog(this,"Port must be a number.");
            return;
        }catch(IOException ex){
            JOptionPane.showMessageDialog(this,"Cannot start server: "+ex.getMessage());
            return;
        }
        updateStatus();

        // new thread to wait for clients, otherwise window will hang
        Thread t=new Thread(){
            public void run(){
                try{
                    while(true){
                        Socket s=ss.accept();
                        Handler h=new Handler(s);
                        clients.add(h);
                        h.start();
                    }
                }catch(IOException ex){
                    // comes here when we press Stop
                }
            }
        };
        t.start();
    }

    void stopServer(){
        endPoll();
        try{
            for(int i=0;i<clients.size();i++){
                clients.get(i).socket.close();
            }
            if(ss!=null){
                ss.close();
            }
        }catch(IOException ex){
        }
        clients.clear();
        ss=null;
        updateStatus();
    }

    void updateStatus(){
        SwingUtilities.invokeLater(new Runnable(){
            public void run(){
                String st="Offline";
                if(ss!=null){
                    st="Online";
                }
                status.setText(st+" | Clients: "+clients.size());
            }
        });
    }

    void startPoll(){
        if(ss==null){
            JOptionPane.showMessageDialog(this,"Start the server first.");
            return;
        }
        if(active){
            JOptionPane.showMessageDialog(this,"A poll is already running.");
            return;
        }

        String[] lines=optA.getText().split("\n");
        ArrayList<String> list=new ArrayList<String>();
        for(int i=0;i<lines.length;i++){
            if(!lines[i].trim().equals("")){
                list.add(lines[i].trim());
            }
        }

        int sec;
        try{
            sec=Integer.parseInt(timeF.getText().trim());
        }catch(NumberFormatException ex){
            JOptionPane.showMessageDialog(this,"Timer must be a number.");
            return;
        }

        if(qF.getText().trim().equals("")||list.size()<2||sec<=0){
            JOptionPane.showMessageDialog(this,"Enter question, at least 2 options and timer.");
            return;
        }

        question=qF.getText().trim();
        options=list.toArray(new String[0]);
        votes=new int[options.length];
        log="";
        timeLeft=sec;
        active=true;

        // everyone can vote again
        for(int i=0;i<clients.size();i++){
            clients.get(i).voted=false;
        }

        graph.setData(options,votes);
        timeL.setText("Time left: "+timeLeft+" sec");
        countdown.start();
        broadcast(pollMsg());
    }

    void endPoll(){
        if(!active){
            return;
        }
        active=false;
        countdown.stop();
        timeL.setText("Poll ended");
        broadcast("END|"+counts());

        // save in history
        String t="Question: "+question+"\n";
        for(int i=0;i<options.length;i++){
            t+="   "+options[i]+" = "+votes[i]+"\n";
        }
        t+="Votes:\n"+log+"\n";
        history.add(t);
    }

    void showHistory(){
        String all="";
        for(int i=0;i<history.size();i++){
            all+="Poll "+(i+1)+"\n"+history.get(i)+"\n";
        }
        if(all.equals("")){
            all="No polls yet.";
        }
        JTextArea a=new JTextArea(all,15,30);
        a.setEditable(false);
        JOptionPane.showMessageDialog(this,new JScrollPane(a),"Voting History",JOptionPane.PLAIN_MESSAGE);
    }

    // message looks like  POLL|question|opt1;opt2;opt3|seconds
    String pollMsg(){
        String o="";
        for(int i=0;i<options.length;i++){
            o+=options[i];
            if(i<options.length-1){
                o+=";";
            }
        }
        return "POLL|"+question+"|"+o+"|"+timeLeft;
    }

    // votes as text like 3,2,1
    String counts(){
        String s="";
        for(int i=0;i<votes.length;i++){
            s+=votes[i];
            if(i<votes.length-1){
                s+=",";
            }
        }
        return s;
    }

    void broadcast(String msg){
        synchronized(clients){
            for(int i=0;i<clients.size();i++){
                clients.get(i).send(msg);
            }
        }
    }

    // synchronized so 2 clients cant change votes at same time
    synchronized void handleVote(Handler h,int index){
        if(!active){
            h.send("MSG|No active poll.");
            return;
        }
        if(h.voted){
            h.send("MSG|You have already voted!");
            return;
        }
        if(index<0||index>=votes.length){
            return;
        }
        votes[index]++;
        h.voted=true;
        log+="   "+h.name+" -> "+options[index]+"\n";
        h.send("MSG|Your vote was recorded.");
        graph.setData(options,votes);
        broadcast("RESULT|"+counts());
    }

    // one Handler = one connected client
    class Handler extends Thread{
        Socket socket;
        PrintWriter out;
        BufferedReader in;
        String name="Unknown";
        boolean voted=false;

        Handler(Socket s){
            socket=s;
        }

        void send(String msg){
            if(out!=null){
                out.println(msg);
            }
        }

        public void run(){
            try{
                in=new BufferedReader(new InputStreamReader(socket.getInputStream()));
                out=new PrintWriter(socket.getOutputStream(),true);
                updateStatus();

                // if poll is running, send it to the new client also
                if(active){
                    send(pollMsg());
                    send("RESULT|"+counts());
                }

                String line;
                while((line=in.readLine())!=null){
                    String[] p=line.split("\\|");
                    if(p[0].equals("NAME")&&p.length>1){
                        name=p[1];
                    }else if(p[0].equals("VOTE")&&p.length>1){
                        handleVote(this,Integer.parseInt(p[1]));
                    }
                }
            }catch(IOException ex){
                // client left
            }catch(NumberFormatException ex){
                // wrong message, ignore
            }finally{
                clients.remove(this);
                updateStatus();
            }
        }
    }
}
