import javax.swing.*;
import java.awt.*;

public class PollGraph extends JPanel{
    String[] names=new String[0];
    int[] votes=new int[0];

    public PollGraph(){
        setBackground(Color.WHITE);
    }

    // new data comes here, then redraw
    public void setData(String[] n,int[] v){
        names=n;
        votes=v;
        repaint();
    }

    // swing calls this itself when panel needs to be drawn
    protected void paintComponent(Graphics g){
        super.paintComponent(g);
        if(names.length==0){
            g.drawString("No poll results yet.",20,30);
            return;
        }
        int total=0;
        for(int i=0;i<votes.length;i++){
            total+=votes[i];
        }
        int y=20;
        for(int i=0;i<names.length;i++){
            int per=0;
            if(total>0){
                per=votes[i]*100/total;
            }
            int w=per*(getWidth()-200)/100;
            g.drawString(names[i],10,y+15);
            g.fillRect(100,y,w,20);
            g.drawString(per+"% ("+votes[i]+")",110+w,y+15);
            y+=35;
        }
    }
}
